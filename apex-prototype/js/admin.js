function admin() {
  page(
    `<div class="eyebrow">APEX / OPERATIONS</div>
    <h1>管理后台</h1>${notice}<div class="admin"><aside class="side">${['库存','订单','预约','品牌分类'].map(t=>`<button class="${adminTab===t?'':'secondary'}" onclick="adminTab='${t}';admin()">${t}</button>`).join('')}</aside>
    <div class="panel tablewrap">${adminTab==='库存'?`<table><tr><th>车型</th><th>演示价格（万）</th><th>库存</th><th>状态</th></tr>${cars.map(c=>`<tr><td>${c.brand} ${c.name}</td><td><input class="qty" type="number" min="1" value="${c.price}" onchange="editCar(${c.id},'price',this.value)"></td><td><input class="qty" type="number" min="0" value="${c.stock}" onchange="editCar(${c.id},'stock',this.value)"></td><td><button class="secondary" onclick="editCar(${c.id},'active',${!c.active})">${c.active?'上架':'下架'}</button></td></tr>`).join('')}</table>`:adminTab==='订单'?orders.map(o=>`<p>${o.id} · ${o.status} · ${money(o.total)} ${o.status==='已支付'?`<button onclick="orderStatus(${o.id},'处理中')">处理</button>`:o.status==='处理中'?`<button onclick="orderStatus(${o.id},'已完成')">完成</button>`:''}</p>`).join('')||'暂无订单':adminTab==='预约'?appointments.map(a=>`<p>${esc(a.name)} · ${esc(a.date)} · ${a.status} ${a.status==='待审核'?`<button onclick="appointmentStatus(${a.id},'已确认')">确认</button> <button class="secondary" onclick="appointmentStatus(${a.id},'已拒绝')">拒绝</button>`:''}</p>`).join('')||'暂无预约':`<h3>六大品牌</h3>
    <p>${brands.join(' / ')}</p><h3>分类目录（只读演示）</h3>${Object.entries(categories).map(([k,v])=>`<p>${k}：${v.join(' / ')}</p>`).join('')}`}</div></div>`);
}

function editCar(id, k, v) {
  let c = get(id);
  if (k==='active') c[k]=v; else {
    let n = +v;
    if (!Number.isFinite(n)||n<(k==='price'?1:0)||k==='stock'&&!Number.isInteger(n)) return notify('数值无效');
    c[k]=n;
  }
  persist();
  admin();
}
