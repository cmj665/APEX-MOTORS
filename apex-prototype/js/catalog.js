function home() {
  page(
    `<section class="hero">${art(get(5))}<div><div class="eyebrow">LAMBORGHINI REVUELTO</div>
    <h1>突破极限<br>驾驭非凡</h1>
    <p>探索世界顶级性能座驾。</p>
    <button onclick="location.hash='catalog'">探索车型　→</button></div></section>
    <div class="brandbar">${brands.map(b=>`<a href="#brand/${b}">${b.toUpperCase()}</a>`).join('')}</div>
    <div class="sectionhead"><div><div class="eyebrow">CURATED COLLECTION</div><h2>探索你的梦想座驾</h2></div>
    <a href="#catalog">全部车型 →</a></div>
    <div class="grid">${[1,5,8,11,15,19].map(id=>card(get(id))).join('')}</div>${notice}`,true);
}

function catalog() {
  let list = cars.filter(c=>c.active&&(!filters.q||(c.name+' '+c.brand).toLowerCase().includes(filters.q.toLowerCase()))&&(!filters.brand||c.brand===filters.brand)&&(!filters.cat||categories[filters.cat].includes(c.sub))&&(!filters.sub||c.sub===filters.sub)&&(!filters.power||c.power===filters.power)&&(!filters.max||c.price<=+filters.max));
  if (filters.sort) list.sort((a,b)=>(a.price-b.price)*(filters.sort==='asc'?1:-1));
  page(
    `<div class="eyebrow">THE COLLECTION</div>
    <h1>探索车型</h1>${notice}<div class="layout"><aside class="panel"><h3>筛选车型</h3>${field('搜索',`<input id="q" value="${esc(filters.q)}" placeholder="车型或品牌" onchange="filter('q',this.value)">`)}${field('一级分类',`<select onchange="filter('cat',this.value)">${opts(Object.keys(categories),filters.cat)}</select>`)}${field('二级分类',`<select onchange="filter('sub',this.value)">${opts(filters.cat?categories[filters.cat]:Object.values(categories).flat(),filters.sub)}</select>`)}${field('品牌',`<select onchange="filter('brand',this.value)">${opts(brands,filters.brand)}</select>`)}${field('动力',`<select onchange="filter('power',this.value)">${opts(['燃油','混动','纯电'],filters.power)}</select>`)}${field('最高价格（万元）',`<input type="number" min="0" value="${esc(filters.max)}" onchange="filter('max',this.value)">`)}<button class="secondary" onclick="resetFilters()">重置筛选</button></aside>
    <section><div class="summary"><strong>${list.length} 款车型</strong><select style="width:auto" onchange="filter('sort',this.value)"><option value="">推荐排序</option><option value="asc" ${filters.sort==='asc'?'selected':''}>价格从低到高</option><option value="desc" ${filters.sort==='desc'?'selected':''}>价格从高到低</option></select></div>
    <div class="grid">${list.map(card).join('')}</div>${list.length?'':'<div class="empty">暂无匹配车型</div>'}</section></div>`);
}

function filter(k, v) {
  filters[k]=v;
  if (k==='cat') filters.sub='';
  catalog();
}

function resetFilters() {
  Object.keys(filters).forEach(k=>filters[k]='');
  catalog();
}

function brandPage(b) {
  if (b) {
    page(
      `<div class="eyebrow">MARQUE / BRAND SHOWROOM</div>
      <h1>${esc(b)}</h1>
      <p class="muted">探索该品牌的演示车型系列。</p>
      <div class="grid">${cars.filter(c=>c.brand===b&&c.active).map(card).join('')}</div>${notice}`,true);
  } else page(
    `<div class="eyebrow">SIX ICONIC MARQUES</div>
    <h1>品牌展厅</h1>
    <div class="grid">${brands.map(b=>`<a class="brandtile" href="#brand/${b}">${art(cars.find(c=>c.brand===b))}<div><h2>${b}</h2>探索品牌 →</div></a>`).join('')}</div>${notice}`,true);
}

function gallery(c, media) {
  const photo = media.photos[view];
  const license = photo.credit.match(/^CC BY-SA (2.0|4.0)/);
  const credit = license
    ? `<a href="https://creativecommons.org/licenses/by-sa/${license[1]}/" target="_blank" rel="noopener">${license[0]}</a>${photo.credit.slice(license[0].length)}`
    : photo.credit;
  const thumbnails = media.photos.length > 1 ? `
    <div class="thumbs" aria-label="车型照片">
      ${media.photos.map((item, i) => `
        <button aria-pressed="${i === view}" aria-label="${item.label}"
          onclick="selectPhoto(${c.id}, ${i})">${art(c, i)}</button>`).join('')}
    </div>` : '';
  return `<div class="gallery">
    <button class="main-photo" aria-label="查看大图" onclick="openPhoto()">
      ${art(c, view)}<span>查看大图</span>
    </button>
    ${thumbnails}
    <p class="credit"><a href="${photo.source}" target="_blank" rel="noopener">图片来源 · ${photo.label}</a>
      ${credit} ${photo.credit.startsWith('CC') ? '· 页面按比例缩放或裁切' : ''}</p>
    <dialog class="lightbox" aria-label="车型大图" onclick="if(event.target === this) this.close()">
      <button aria-label="关闭大图" onclick="this.closest('dialog').close()">关闭 ×</button>
      ${art(c, view)}
    </dialog>
  </div>`;
}

function selectPhoto(id, index) {
  view = index;
  $('.gallery').outerHTML = gallery(get(id), vehicleMedia[id]);
  $('.thumbs [aria-pressed="true"]').focus({preventScroll: true});
}

function openPhoto() {
  if ($('.main-photo img')) $('.lightbox').showModal();
}

function detail(id) {
  const c = get(id);
  const media = vehicleMedia[id];
  if (!c || !media) return page('车型不存在');
  const acceleration = media.acceleration ? esc(media.acceleration) + ' s' : '暂无数据';
  const speed = media.speed ? esc(media.speed) + (media.speed.endsWith('mph') ? '' : ' km/h') : '暂无数据';
  page(`
    <a href="#catalog">← 返回车型列表</a>
    <div class="detail">
      ${gallery(c, media)}
      <div>
        <div class="eyebrow">${c.brand} / ${c.sub}</div>
        <h1>${c.name}</h1>
        <p class="price">${money(c.price)} <small>演示参考价</small></p>
        <p class="intro">${media.intro}</p>
        <p>动力类型：${c.power} · 演示库存：${c.stock}</p>
        <div class="actions">
          <button onclick="add(${id})">加入购车清单</button>
          <button class="secondary" onclick="location.hash='drive/${id}'">预约试驾</button>
          <button class="secondary" onclick="toggle(${id},'fav')">${fav.includes(id)?'取消收藏':'收藏'}</button>
          <button class="secondary" onclick="toggle(${id},'cmp')">${cmp.includes(id)?'移出对比':'加入对比'}</button>
        </div>
      </div>
    </div>
    <h2>性能与规格</h2>
    <div class="stats">
      <div><strong>${media.power}</strong>综合功率</div>
      <div><strong>${acceleration}</strong>0–100 km/h</div>
      <div><strong>${speed}</strong>最高车速</div>
    </div>
    ${notice}`);
}

function compare() {
  let cs = cmp.map(get).filter(Boolean);
  page(
    `<div class="eyebrow">SIDE BY SIDE</div>
    <h1>车型对比</h1>
    <p>最多选择三款车型。</p>${cs.length?`<div class="tablewrap panel"><table><tr><th>车型</th>${cs.map(c=>`<td>${art(c)}<strong>${c.name}</strong><br><button class="link" onclick="toggle(${c.id},'cmp')">移除</button></td>`).join('')}</tr>${[['品牌','brand'],['动力','power'],['分类','sub'],['演示价格','price'],['库存','stock']].map(([l,k])=>`<tr><th>${l}</th>${cs.map(c=>`<td>${k==='price'?money(c[k]):c[k]}</td>`).join('')}</tr>`).join('')}<tr><th>综合功率</th>${cs.map(()=>'<td>${vehicleMedia[c.id].power}</td>').join('')}</tr></table></div>`:'<div class="empty">还没有选择车型</div>'}<p><a href="#catalog">＋ 添加车型</a></p>${notice}`);
}
