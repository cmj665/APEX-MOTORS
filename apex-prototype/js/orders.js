function add(id) {
  let c = get(id);
  if (!c.active||c.stock<1) return notify('车型不可购买');
  if (!cart[id]&&Object.keys(cart).length>=5) return notify('购车清单最多五款车型');
  if ((cart[id]||0)>=Math.min(3,c.stock)) return notify('已达到数量上限');
  cart[id]=(cart[id]||0)+1;
  persist();
  notify('已加入购车清单');
  render();
}

function cartPage(check=false) {
  let items = Object.entries(cart).map(([id,q])=>[get(id),q]).filter(([c])=>c),
    total = items.reduce((s,[c,q])=>s+c.price*q,0);
  page(
    `<div class="eyebrow">${check?'CHECKOUT':'PURCHASE LIST'}</div>
    <h1>${check?'模拟结算':'购车清单'}</h1>${notice}${items.length?`<div class="panel tablewrap"><table><tr><th>车型</th><th>参考单价</th><th>数量</th><th>小计</th><th></th></tr>${items.map(([c,q])=>`<tr><td>${art(c)}${c.name}</td><td>${money(c.price)}</td><td>${check?q:`<input class="qty" type="number" min="1" max="3" value="${q}" onchange="quantity(${c.id},this.value)">`}</td><td>${money(c.price*q)}</td><td>${check?'':`<button class="link" onclick="delete cart[${c.id}];persist();cartPage()">移除</button>`}</td></tr>`).join('')}</table></div>
    <div class="summary"><h2>合计 ${money(total)}</h2>${check?'':'<button onclick="location.hash=\'checkout\'">前往结算 →</button>'}</div>${check?`<form class="panel" onsubmit="submitOrder(event)">${field('联系人','<input name="name" required placeholder="演示姓名">')}${field('联系电话','<input name="phone" required placeholder="演示联系方式">')}<button>提交模拟订单</button></form>`:''}`:'<div class="empty">清单为空 · <a href="#catalog">探索车型 →</a></div>'}`);
}

function quantity(id, v) {
  let n = +v,
    c = get(id);
  if (!Number.isInteger(n)||n<1||n>Math.min(3,c.stock)) {
    notify('数量无效');
    return cartPage();
  }
  cart[id]=n;
  persist();
  cartPage();
}

function submitOrder(e) {
  e.preventDefault();
  let items = Object.entries(cart).map(([id,q])=>({id:+id,q,name:get(id).name,price:get(id).price}));
  if (!items.length||items.some(i=>!get(i.id).active||get(i.id).stock<i.q)) return notify('库存不足或车型下架，整单未提交');
  let o = {id:Date.now(),items,total:items.reduce((s,i)=>s+i.q*i.price,0),status:'待支付'};
  items.forEach(i=>get(i.id).stock-=i.q);
  orders.unshift(o);
  cart={};
  persist();
  location.hash='order/'+o.id;
}

function orderPage(id) {
  let o = orders.find(o=>o.id===+id);
  if (!o) return page('订单不存在');
  page(
    `<h1>订单详情</h1>${notice}<div class="panel"><h3>订单 ${o.id}</h3>
    <p>状态：${o.status}</p>${o.items.map(i=>`<p>${i.name} × ${i.q} · ${money(i.price*i.q)}</p>`).join('')}<h2>${money(o.total)}</h2>${o.status==='待支付'?`<button onclick="orderStatus(${o.id},'已支付')">模拟支付</button> <button class="secondary" onclick="orderStatus(${o.id},'已取消')">取消订单</button>`:''}</div>`);
}

function orderStatus(id, status) {
  let o = orders.find(o=>o.id===id);
  if (!o) return;
  if (o.status==='待支付'&&status==='已取消') o.items.forEach(i=>get(i.id).stock+=i.q); else if (!({'待支付':['已支付'],'已支付':['处理中'],'处理中':['已完成']}[o.status]||[]).includes(status)) return notify('状态不可变更');
  o.status=status;
  persist();
  render();
}
