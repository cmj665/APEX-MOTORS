const $ = s=>document.querySelector(s);

const app = $('#app');

const money = n=>'¥ '+Number(n).toLocaleString('zh-CN')+' 万';

const esc = s=>String(s??'').replace(/[&<>"']/g,c=>({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c]));

function art(c, index = 0, lazy = false) {
  const media = vehicleMedia[c.id];
  const photo = media?.photos[index];
  const name = esc(c.brand + ' ' + c.name);
  if (!photo) return '<span class="art unavailable">暂无车型照片</span>';
  const src = '../src/main/resources/static/' + media.folder + photo.file;
  return `<img class="art" src="${src}" alt="${name} · ${photo.label}"
    loading="${lazy ? 'lazy' : 'eager'}" onerror="photoFailed(this)">`;
}

function photoFailed(image) {
  const placeholder = document.createElement('span');
  placeholder.className = 'art unavailable';
  placeholder.textContent = '车型照片暂不可用';
  image.replaceWith(placeholder);
}

function notify(s) {
  $('#toast').textContent=s;
  $('#toast').style.display='block';
  clearTimeout(window.tt);
  window.tt=setTimeout(()=>$('#toast').style.display='none',2400);
}

function counts() {
  $('#compareCount').textContent=cmp.length||'';
  $('#cartCount').textContent=Object.values(cart).reduce((a,b)=>a+b,0)||'';
}

function card(c) {
  return `<article class="card"><a href="#car/${c.id}">${art(c, 0, true)}</a>
    <div class="body"><span class="eyebrow">${c.brand} / ${c.power}</span><h3><a href="#car/${c.id}">${c.name}</a></h3>
    <p class="price">${money(c.price)} <small>演示参考价</small></p>
    <div class="actions"><button onclick="location.hash='car/${c.id}'">查看详情</button>
    <button class="secondary" onclick="toggle(${c.id},'fav')">${fav.includes(c.id)?'♥':'♡'} 收藏</button>
    <button class="secondary" onclick="toggle(${c.id},'cmp')">${cmp.includes(c.id)?'✓':'+'} 对比</button></div></div></article>`;
}

const notice = '<div class="notice">演示原型 · 价格、库存和订单均为模拟数据；图片仅供课程展示，来源与许可见车型详情。</div>';

function page(s, d=false) {
  app.innerHTML=`<div class="${d?'dark':''}"><div class="wrap">${s}</div></div>`;
}

function opts(arr, val) {
  return '<option value="">全部</option>'+arr.map(x=>`<option ${x===val?'selected':''}>${esc(x)}</option>`).join('');
}

function field(label, html) {
  return `<div class="field"><label>${label}</label>${html}</div>`;
}
