package com.cateringbox.service;
import com.cateringbox.model.QuantityChange;
import java.util.Map;

import com.cateringbox.dto.CreateOrderRequest;
import com.cateringbox.exception.ApiException;
import com.cateringbox.model.MealOrder;
import com.cateringbox.model.MenuItem;
import com.cateringbox.model.OrderStatus;
import com.cateringbox.repository.MealOrderRepository;
import com.cateringbox.repository.MenuItemRepository;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import jakarta.persistence.*;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Isolation;
import static com.cateringbox.model.OrderStatus.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

@Service
public class MealOrderService {
  @PersistenceContext private EntityManager db;
  public static final int MIN_ORDER_QUANTITY = 5;

  private final MealOrderRepository mealOrderRepository;
  private final MenuItemRepository menuItemRepository;
  private final String configuredToday;

  public MealOrderService(
      MealOrderRepository mealOrderRepository,
      MenuItemRepository menuItemRepository,
      @Value("${cateringbox.today}") String configuredToday) {
    this.mealOrderRepository = mealOrderRepository;
    this.menuItemRepository = menuItemRepository;
    this.configuredToday = configuredToday;
  }

  public LocalDate getToday() {
    return LocalDate.parse(configuredToday);
  }

  public LocalDate parseStrictDate(String rawDate, String fieldName) {
    if (rawDate == null || !rawDate.matches("^\\d{4}-\\d{2}-\\d{2}$")) {
      throw new ApiException(HttpStatus.BAD_REQUEST, fieldName + " must be a valid YYYY-MM-DD date");
    }
    try {
      return LocalDate.parse(rawDate);
    } catch (DateTimeParseException ex) {
      throw new ApiException(HttpStatus.BAD_REQUEST, fieldName + " is not a valid calendar date");
    }
  }

  public List<MenuItem> listMenuItems() {
    return menuItemRepository.findAllByOrderByIdAsc();
  }

  public List<MealOrder> listOrders(String statusFilter, String dateFilter) {
    OrderStatus status = null;
    if (statusFilter != null && !statusFilter.isEmpty()) {
      try {
        status = OrderStatus.valueOf(statusFilter);
      } catch (IllegalArgumentException ex) {
        throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid status filter");
      }
    }

    List<MealOrder> orders = mealOrderRepository.findAllByOrderByIdAsc();
    if (status != null) {
      final OrderStatus targetStatus = status;
      orders = orders.stream().filter(o -> o.getStatus() == targetStatus).toList();
    }
    if (dateFilter != null) {
      LocalDate date = parseStrictDate(dateFilter, "date");
      orders = orders.stream().filter(o -> date.equals(o.getDeliveryDate())).toList();
    }
    return orders;
  }

  private void require(boolean condition, String message) {
    if (!condition) throw new ApiException(HttpStatus.CONFLICT, message);
  }

  private MealOrder find(Long id, boolean lock) {
    MealOrder order = db.find(MealOrder.class, id, lock ? LockModeType.PESSIMISTIC_WRITE : LockModeType.NONE);
    if (order == null) throw new ApiException(HttpStatus.NOT_FOUND, "Không tìm thấy đơn");
    return order;
  }

  @Transactional
  public MealOrder confirm(Long id) {
    MealOrder order = find(id, true);
    require(order.getStatus() == PENDING, "Đơn không ở trạng thái chờ xác nhận");
    require(!order.getDeliveryDate().isBefore(getToday()), "Đã qua ngày giao");
    order.setStatus(CONFIRMED);
    return order;
  }

  private void checkCapacity(MenuItem item, LocalDate date, int extra) {
    db.lock(item, LockModeType.PESSIMISTIC_WRITE);
    long used = db.createQuery("""
        select coalesce(sum(o.quantity),0) from MealOrder o
        where o.menuItem = :item and o.deliveryDate = :date and o.status in :states
        """, Long.class).setParameter("item", item).setParameter("date", date)
        .setParameter("states", List.of(PENDING, CONFIRMED, DELIVERED)).getSingleResult();
    long remaining = Math.max(0, item.getDailyLimit() - used);
    require(extra <= remaining, "Chỉ còn " + remaining + " suất cho món này trong ngày giao");
  }

  @Transactional(isolation = Isolation.READ_COMMITTED)
  public MealOrder createOrder(CreateOrderRequest request) {
    if (request == null || request.getCompanyName() == null || request.getCompanyName().isBlank()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "companyName is required");
    }
    if (request.getCompanyName().trim().length() > 100) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "companyName exceeds 100 characters");
    }
    if (request.getMenuItemId() == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "menuItemId is required");
    }
    MenuItem menuItem = menuItemRepository.findById(request.getMenuItemId())
        .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Menu item not found"));
    LocalDate deliveryDate = parseStrictDate(request.getDeliveryDate(), "deliveryDate");
    if (!deliveryDate.isAfter(getToday())) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "deliveryDate must be after today");
    }
    Integer quantity = request.getQuantity();
    if (quantity == null || quantity < MIN_ORDER_QUANTITY) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "quantity must be a whole number >= 5");
    }

    checkCapacity(menuItem, deliveryDate, quantity);
    MealOrder order = new MealOrder();
    order.setMenuItem(menuItem);
    order.setCompanyName(request.getCompanyName().trim());
    order.setDeliveryDate(deliveryDate);
    order.setQuantity(quantity);
    order.setUnitPrice(menuItem.getUnitPrice());
    order.setBaseAmount(quantity * menuItem.getUnitPrice());
    order.setStatus(OrderStatus.PENDING);
    return mealOrderRepository.save(order);
  }

  private List<QuantityChange> history(Long id) {
    return db.createQuery("from QuantityChange c where c.orderId = :id order by c.id", QuantityChange.class)
        .setParameter("id", id).getResultList();
  }

  @Transactional(readOnly = true)
  public Map<String,Object> detail(Long id) {
    return Map.of("order", find(id, false), "history", history(id));
  }

  @Transactional(isolation = Isolation.READ_COMMITTED)
  public Map<String,Object> increase(Long id, int quantity) {
    MealOrder order = find(id, true);
    require(order.getStatus() == PENDING || order.getStatus() == CONFIRMED, "Không thể tăng đơn đã giao hoặc huỷ");
    int old = order.getQuantity();
    if (quantity <= old || quantity - old > 30)
      throw new ApiException(HttpStatus.BAD_REQUEST, "Mỗi lần chỉ thêm từ 1 đến 30 suất");
    require(order.getDeliveryDate().isAfter(getToday().plusDays(1)), "Đã chốt bếp cho ngày giao này");
    require(order.getModifyCount() < 2, "Đã tăng đủ hai lần");
    int extra = quantity - old;
    checkCapacity(order.getMenuItem(), order.getDeliveryDate(), extra);
    int price = order.getUnitPrice();
    int fee = Math.toIntExact(Math.min(extra, 10) * (long) price
        + (Math.max(0, extra - 10) * 9L * price + 5) / 10);
    order.setQuantity(quantity);
    order.setModifyCount(order.getModifyCount() + 1);
    order.setAddedAmount(Math.addExact(order.getAddedAmount(), fee));
    QuantityChange change = new QuantityChange();
    change.orderId = id;
    change.oldQuantity = old;
    change.newQuantity = quantity;
    change.addedQuantity = extra;
    change.fee = fee;
    change.createdAt = getToday();
    db.persist(change);
    return Map.of("order", order, "fee", fee, "history", history(id));
  }

  @Transactional
  public MealOrder deliver(Long id, int minutes) {
    MealOrder order = find(id, true);
    if (minutes < 0) throw new ApiException(HttpStatus.BAD_REQUEST, "Số phút trễ không được âm");
    require(order.getStatus() == CONFIRMED, "Chỉ giao đơn đã xác nhận");
    require(getToday().equals(order.getDeliveryDate()), "Chỉ được giao đúng ngày");
    long subtotal = (long) order.getBaseAmount() + order.getAddedAmount();
    // Round in thousands using integer ratios to avoid floating point error.
    int fee = minutes >= 30 ? 0 : (int) Math.min(150000, (subtotal + 19999) / 20000 * 1000);
    int vat = Math.toIntExact(((subtotal + fee) * 8 + 50000) / 100000 * 1000);
    order.setLateMinutes(minutes);
    order.setServiceFee(fee);
    order.setVatAmount(vat);
    order.setTotalAmount(Math.toIntExact(subtotal + fee + vat));
    order.setDeliveredDate(getToday());
    order.setStatus(DELIVERED);
    return order;
  }

  @Transactional(readOnly = true)
  public Map<String,Object> report(String raw) {
    LocalDate date = parseStrictDate(raw, "date");
    List<MealOrder> delivered = listOrders(DELIVERED.name(), raw);
    long capacity = listMenuItems().stream().mapToLong(MenuItem::getDailyLimit).sum();
    long quantity = delivered.stream().mapToLong(MealOrder::getQuantity).sum();
    long revenue = delivered.stream().mapToLong(MealOrder::getTotalAmount).sum();
    long rate = capacity == 0 ? 0 : (quantity * 100 + capacity / 2) / capacity;
    return Map.of("date", date, "orderCount", delivered.size(), "quantity", quantity,
        "capacity", capacity, "fillRate", rate, "revenue", revenue);
  }
}
