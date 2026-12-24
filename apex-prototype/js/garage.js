function toggle(id, type) {
  let a = type==='fav'?fav:cmp;
  if (a.includes(id)) a.splice(a.indexOf(id),1); else {
    if (type==='cmp'&&a.length>=3) return notify('最多对比三辆车型');
    a.push(id);
  }
  persist();
  render();
  notify('已更新');
}

function garage() {
  page(
    `<div class="eyebrow">MY GARAGE</div>
    <h1>我的车库</h1>
    <div class="tabs">${['收藏','预约','订单'].map(t=>`<button class="${garageTab===t?'':'secondary'}" onclick="garageTab='${t}';garage()">${t}</button>`).join('')}</div>${garageTab==='收藏'?`<div class="grid">${fav.map(get).filter(Boolean).map(card).join('')}</div>${fav.length?'':'<div class="empty">尚未收藏车型</div>'}`:garageTab==='预约'?`<div class="panel">${appointments.map(a=>`<p>${esc(a.name)} · ${esc(a.date)} · ${esc(a.status)} ${a.status==='待审核'?`<button class="link" onclick="appointmentStatus(${a.id},'已取消')">取消</button>`:''}</p>`).join('')||'暂无预约'}</div>`:`<div class="panel">${orders.map(o=>`<p>订单 ${o.id} · ${money(o.total)} · ${o.status} <a href="#order/${o.id}">查看 →</a></p>`).join('')||'暂无订单'}</div>`}${notice}`);
}

function drive(id) {
  let c = get(id);
  page(
    `<h1>预约试驾</h1>
    <p>${c.brand} ${c.name}</p>${notice}<form class="panel" onsubmit="submitDrive(event,${id})">${field('姓名','<input required name="name">')}${field('联系电话','<input required name="phone">')}${field('预约日期','<input required type="date" name="date">')}${field('门店','<input required name="store" placeholder="演示门店">')}<button>提交预约</button></form>`);
}

function submitDrive(e, id) {
  e.preventDefault();
  let f = new FormData(e.target);
  appointments.unshift({id:Date.now(),name:get(id).name,date:f.get('date'),status:'待审核'});
  persist();
  garageTab='预约';
  location.hash='garage';
}

function appointmentStatus(id, status) {
  let a = appointments.find(a=>a.id===id);
  if (a&&a.status==='待审核') {
    a.status=status;
    persist();
    render();
  }
}
