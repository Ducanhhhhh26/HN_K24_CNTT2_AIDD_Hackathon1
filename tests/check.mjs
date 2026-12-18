// Run once against a disposable local database freshly seeded from init.sql.
import assert from "node:assert/strict";
const port = Number(process.env.CATERINGBOX_TEST_PORT);
assert.ok(Number.isInteger(port) && port > 0 && port <= 65535 && port !== 8080, "Use a separate test server with CATERINGBOX_TEST_PORT");
const base = `http://127.0.0.1:${port}/api/orders`;
async function check(path, status, body, expected={}) {
  const response = await fetch(base+path,body===undefined ? {} : {
    method:"POST",headers:{"Content-Type":"application/json"},body:JSON.stringify(body)
  });
  const data=await response.json();
  const value=data.order ?? data;
  const output=data.orders ? data.orders.map(o=>o.id) : data.error ?? {
    ...Object.fromEntries(Object.keys(expected).map(k=>[k,value[k]])),
    fee:data.fee,history:data.history
  };
  console.log(body===undefined?"GET":"POST",path||"/",JSON.stringify(body??""),response.status,JSON.stringify(output));
  assert.equal(response.status,status);
  if(status>=400) assert.ok(data.error);
  if(data.orders) assert.deepEqual(output,expected);
  else for(const [k,v] of Object.entries(expected)) assert.equal(value[k],v);
  return data;
}
console.log("4.1");
const create=(quantity,status)=>check("",status,{companyName:"Test",menuItemId:4,deliveryDate:"2026-12-19",quantity},status===201?{quantity}:{});
await create(5.9,400); await create(6,409); await create(10,409); await create(4,400); await create(5,201);
await check("?date=2026-12-18",200,undefined,[5,6,7,8]);
await check("?date=2026-12-18&status=PENDING",200,undefined,[5,7]);
await check("?date=2026-13-01",400);
await check("/2/confirm",200,{},{status:"CONFIRMED"});
await check("/2/confirm",409,{});
await check("/9999/confirm",404,{});
console.log("4.2");
const add=(id,newQuantity,status,fee)=>check("/"+id+"/quantity",status,{newQuantity},fee?{quantity:newQuantity}:{}).then(r=>{
  if(fee) assert.equal(r.fee,fee);
});
await add(5,46,409);
await check("/5",200,undefined,{quantity:40,modifyCount:0});
await add(5,45,200,225000);
await add(10,31,200,599500);
await add(10,40,200,495000);
await add(10,41,409);
await check("/10",200,undefined,{quantity:40,modifyCount:2,addedAmount:1094500});
for(const n of [undefined,20,19,21.5,51]) await add(7,n,400);
for(const id of [1,8,11]) await add(id,({1:31,8:13,11:26})[id],409);
await add(9999,20,404);
console.log("4.3");
await add(3,26,409);
await check("/report?date=2026-12-15",200,undefined,{orderCount:4,quantity:100,capacity:250,fillRate:40,revenue:5338000});
await check("/report",400);
await check("/report?date=2026-02-30",400);
const deliver=(id,lateMinutes,status,expected)=>check("/"+id+"/deliver",status,{lateMinutes},expected);
for (const n of [-1,1.2,"abc"]) await deliver(1,n,400);
await deliver(4,0,409); await deliver(6,0,409); await deliver(9999,0,404);
await deliver(1,undefined,200,{lateMinutes:0,serviceFee:68000,vatAmount:113000,totalAmount:1531000,status:"DELIVERED"});
await deliver(2,29,200,{serviceFee:50000,vatAmount:84000,totalAmount:1134000});
await deliver(20,30,200,{serviceFee:0,vatAmount:88000,totalAmount:1188000});
await add(1,31,409);await check("/1/confirm",409,{});
