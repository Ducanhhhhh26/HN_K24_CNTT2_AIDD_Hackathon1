package com.cateringbox.controller;
import com.fasterxml.jackson.databind.JsonNode;
import com.cateringbox.exception.ApiException;

import com.cateringbox.dto.CreateOrderRequest;
import com.cateringbox.model.MealOrder;
import com.cateringbox.service.MealOrderService;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/orders")
public class MealOrderController {
  private final MealOrderService mealOrderService;

  public MealOrderController(MealOrderService mealOrderService) {
    this.mealOrderService = mealOrderService;
  }

  @GetMapping
  public Map<String, List<MealOrder>> listOrders(@RequestParam(required = false) String status, @RequestParam(required = false) String date) {
    return Map.of("orders", mealOrderService.listOrders(status, date));
  }

  @PostMapping("/{id}/confirm")
  public Map<String, MealOrder> confirm(@PathVariable Long id) {
    return Map.of("order", mealOrderService.confirm(id));
  }

  @PostMapping
  public ResponseEntity<Map<String, MealOrder>> createOrder(@RequestBody CreateOrderRequest request) {
    MealOrder created = mealOrderService.createOrder(request);
    return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("order", created));
  }

  @GetMapping("/{id}")
  public Map<String,Object> detail(@PathVariable Long id) {
    return mealOrderService.detail(id);
  }

  private int integer(JsonNode body, String field) {
    JsonNode value = body == null ? null : body.get(field);
    if (value == null || !value.isIntegralNumber() || !value.canConvertToInt())
      throw new ApiException(HttpStatus.BAD_REQUEST, field + " phải là số nguyên");
    return value.intValue();
  }

  @PostMapping("/{id}/quantity")
  public Map<String,Object> increase(@PathVariable Long id, @RequestBody JsonNode body) {
    return mealOrderService.increase(id, integer(body, "newQuantity"));
  }

  @PostMapping("/{id}/deliver")
  public Map<String,MealOrder> deliver(@PathVariable Long id, @RequestBody(required=false) JsonNode body) {
    if (body != null && !body.isObject())
      throw new ApiException(HttpStatus.BAD_REQUEST, "Cần gửi đối tượng JSON");
    int minutes = body != null && body.has("lateMinutes") ? integer(body, "lateMinutes") : 0;
    return Map.of("order", mealOrderService.deliver(id, minutes));
  }

  @GetMapping("/report")
  public Map<String,Object> report(@RequestParam(required=false) String date) {
    return mealOrderService.report(date);
  }
}
