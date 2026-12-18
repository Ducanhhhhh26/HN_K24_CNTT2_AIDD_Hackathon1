import { useEffect, useState } from "react";
import { orderRequest, createOrder, fetchHealth, fetchMenuItems, fetchOrders } from "./api/ordersApi";

const INITIAL_FORM = {
  menuItemId: "",
  companyName: "",
  deliveryDate: "",
  quantity: "10",
};

const STATUS_LABELS = {
  PENDING: "Chờ xác nhận",
  CONFIRMED: "Đã xác nhận",
  DELIVERED: "Đã giao",
  CANCELLED: "Đã huỷ",
};

const money = (value) => `${Number(value || 0).toLocaleString("vi-VN")} VND`;

export default function App() {
  const [today, setToday] = useState("...");
  const [menuItems, setMenuItems] = useState([]);
  const [orders, setOrders] = useState([]);
  const [form, setForm] = useState(INITIAL_FORM);
  const [filters, setFilters] = useState({ status: "", date: "" });
  const [banner, setBanner] = useState(null);

  const [report, setReport] = useState(null);
  const [day, setDay] = useState("");
  const [panel, setPanel] = useState(null);
  const [busy, setBusy] = useState(false);

  async function execute(task) {
    setBusy(true);
    setBanner(null);
    try { await task(); }
    catch (error) { setBanner({type:"err", text:error.message}); }
    finally { setBusy(false); }
  }

  function action(order, type, payload) {
    execute(async () => {
      const result = await orderRequest(order.id + "/" + type, payload);
      setPanel(null);
      setReport(null);
      setBanner({type:"ok", text:"Đã cập nhật đơn #" + order.id +
        (result.fee ? " · Phí tăng " + money(result.fee) : "")});
      await refreshList();
    });
  }

  async function refreshList(nextFilters = filters) {
    try {
      const [healthData, ordersData] = await Promise.all([fetchHealth(), fetchOrders(nextFilters)]);
      setToday(healthData.today);
      setDay(current => current || healthData.today);
      setOrders(ordersData.orders);
    } catch (err) {
      setBanner({ type: "err", text: err.message });
    }
  }

  useEffect(() => {
    refreshList();
    fetchMenuItems()
      .then((data) => setMenuItems(data.menuItems))
      .catch((err) => setBanner({ type: "err", text: err.message }));
  }, []);

  async function handleCreate(event) {
    event.preventDefault();
    try {
      const data = await createOrder({ ...form, menuItemId: Number(form.menuItemId), quantity: Number(form.quantity) });
      setBanner({ type: "ok", text: `Đã tạo đơn #${data.order.id}` });
      setForm(INITIAL_FORM);
      await refreshList();
    } catch (err) {
      setBanner({ type: "err", text: err.message });
    }
  }

  function changeFilter(field, value) {
    const next = { ...filters, [field]: value };
    setFilters(next);
    refreshList(next);
  }

  return (
    <div>
      <h1>CateringBox</h1>
      <div className="meta">Đặt suất ăn cho công ty · Ngày hệ thống: {today}</div>

      {banner && <div className={`banner ${banner.type}`}>{banner.text}</div>}

      <div className="card">
        <h3>Tạo đơn suất ăn</h3>
        <form className="form-grid" onSubmit={handleCreate}>
          <select name="menuItemId" required value={form.menuItemId} onChange={(e) => setForm({ ...form, menuItemId: e.target.value })}>
            <option value="" disabled>Chọn món ăn</option>
            {menuItems.map((item) => (
              <option key={item.id} value={item.id}>
                {item.name} ({money(item.unitPrice)}/suất, {item.dailyLimit} suất/ngày)
              </option>
            ))}
          </select>
          <input name="companyName"
            required maxLength="100" placeholder="Tên công ty"
            value={form.companyName}
            onChange={(e) => setForm({ ...form, companyName: e.target.value })}
          />
          <span />
          <label>
            Ngày giao <input name="deliveryDate" type="date" required value={form.deliveryDate} onChange={(e) => setForm({ ...form, deliveryDate: e.target.value })} />
          </label>
          <label>
            Số suất <input name="quantity" type="number" min="5" value={form.quantity} onChange={(e) => setForm({ ...form, quantity: e.target.value })} />
          </label>
          <button type="submit">Tạo đơn</button>
        </form>
      </div>

      <div className="card">
        <h3>Báo cáo giao hàng</h3>
        <div className="filter-row">
          <input name="reportDate" aria-label="Ngày báo cáo" type="date" value={day} onChange={e=>{setDay(e.target.value);setReport(null)}} />
          <button disabled={busy || !day} onClick={()=>execute(async()=>setReport(await orderRequest("report?date="+day)))}>Xem báo cáo</button>
        </div>
        {report && <div className="metrics">
          <span>Đơn đã giao<b>{report.orderCount}</b></span>
          <span>Suất đã giao<b>{report.quantity} / {report.capacity}</b></span>
          <span>Lấp đầy<b>{report.fillRate}%</b></span>
          <span>Doanh thu<b>{money(report.revenue)}</b></span>
        </div>}
      </div>
      <div className="card">
        <h3>Danh sách đơn · {orders.length}</h3>
        <div className="filter-row">
          <label>Ngày giao <input name="filterDate" aria-label="Lọc ngày" type="date" value={filters.date} onChange={e=>changeFilter("date",e.target.value)}/></label>
          <select name="status" value={filters.status} onChange={(e) => changeFilter("status", e.target.value)}>
            <option value="">Tất cả trạng thái</option>
            {Object.entries(STATUS_LABELS).map(([value, label]) => (
              <option key={value} value={value}>{label}</option>
            ))}
          </select>
        </div>
        <div className="scroll"><table>
          <thead>
            <tr>
              <th>ID</th><th>Món</th><th>Công ty</th><th>Ngày giao</th><th>Số suất</th><th>Tiền suất + tăng suất</th><th>Trạng thái</th><th>Thao tác</th>
            </tr>
          </thead>
          <tbody>
            {orders.map((order) => (
              <tr key={order.id}>
                <td>{order.id}</td>
                <td>{order.menuItem?.name}</td>
                <td>{order.companyName}</td>
                <td>{order.deliveryDate}</td>
                <td>{order.quantity}</td>
                <td>{money(order.baseAmount + order.addedAmount)}</td>
                <td>{STATUS_LABELS[order.status] || order.status}</td>
                <td><div className="actions">
                  {order.status==="PENDING" && order.deliveryDate>=today &&
                    <button disabled={busy} onClick={()=>action(order,"confirm",{})}>Xác nhận</button>}
                  {["PENDING","CONFIRMED"].includes(order.status) &&
                    <button disabled={busy} onClick={()=>setPanel({order,type:"quantity"})}>Tăng suất</button>}
                  {order.status==="CONFIRMED" && order.deliveryDate===today &&
                    <button disabled={busy} onClick={()=>setPanel({order,type:"deliver"})}>Giao đơn</button>}
                  <button className="secondary" disabled={busy} onClick={()=>execute(async()=>setPanel(await orderRequest(order.id)))}>Chi tiết & lịch sử</button>
                </div></td>
              </tr>
            ))}
          </tbody>
        </table></div>
        {!orders.length && <p>Không có đơn phù hợp.</p>}
      </div>
      {panel && <OrderPanel key={panel.order.id} {...panel} busy={busy} close={()=>setPanel(null)} submit={action}/>}
    </div>
  );
}

function OrderPanel({order, history, type, busy, close, submit}) {
  const increase = type === "quantity";
  return <div className="overlay">
    <section className="card panel" role="dialog" aria-modal="true">
      <button style={{float:"right"}} className="secondary" onClick={close}>Đóng</button>
      <h3>Đơn #{order.id} · {order.companyName}</h3>
      <p>{order.menuItem.name} · {order.quantity} suất · {order.deliveryDate}</p>
      <p>Tiền suất {money(order.baseAmount)} · Tăng {order.modifyCount}/2 lần (+{money(order.addedAmount)})</p>
      {order.status === "DELIVERED" && <>
        <p>Trễ {order.lateMinutes} phút · Dịch vụ {money(order.serviceFee)} · VAT {money(order.vatAmount)}</p>
        <strong>Tổng tiền {money(order.totalAmount)}</strong>
      </>}
      {history ? <>
        <h4>Lịch sử tăng suất</h4>
        {!history.length && <p>Chưa có bản ghi lịch sử.</p>}
        {history.map(h=><p key={h.id}>{h.createdAt} · {h.oldQuantity} → {h.newQuantity} (+{h.addedQuantity}) · {money(h.fee)}</p>)}
      </> : <form onSubmit={e=>{
        e.preventDefault();
        const n = Number(e.currentTarget.elements.amount.value);
        submit(order,type,increase ? {newQuantity:n} : {lateMinutes:n});
      }}>
        <label>{increase ? "Tổng số suất mới" : "Số phút trễ"} <input autoFocus name="amount" type="number"
          min={increase ? order.quantity+1 : 0} max={increase ? order.quantity+30 : undefined}
          required={increase} defaultValue={increase ? order.quantity+1 : 0}/></label>
        <button disabled={busy}>{increase ? "Lưu tăng suất" : "Xác nhận giao"}</button>
      </form>}
    </section>
  </div>;
}
