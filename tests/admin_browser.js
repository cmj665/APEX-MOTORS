const fs = require("node:fs");
const path = require("node:path");
const assert = require("node:assert/strict");
require("./edge")(async ({base, call, evaluate, sleep, acceptConfirmations}) => {
  await acceptConfirmations();
  async function wait(url, text) {
    for (let i = 0; i < 100; i++) {
      await sleep(100);
      if (await evaluate("document.readyState === 'complete' && location.pathname.startsWith(" +
          JSON.stringify(url) + ") && document.body.innerText.includes(" + JSON.stringify(text) + ")")) return;
    }
    throw Error("Expected " + url + " " + text + " got " + await evaluate("location.href + ' ' + document.body.innerText.slice(0,300)"));
  }

  async function go(url, text) {
    await call("Page.navigate", {url: base + url});
    await wait(url.split("?")[0], text);
  }

  async function click(selector, url, text) {
    assert.ok(await evaluate("!!document.querySelector(" + JSON.stringify(selector) + ")"), selector);
    await evaluate("document.querySelector(" + JSON.stringify(selector) + ").click()");
    await wait(url, text);
  }

  async function fill(selector, fields) {
    for (const [key, value] of Object.entries(fields)) {
      const input = selector + ' [name="' + key + '"]';
      assert.ok(await evaluate("!!document.querySelector(" + JSON.stringify(input) + ")"), input);
      await evaluate("document.querySelector(" + JSON.stringify(input) + ").value=" + JSON.stringify(value));
    }
  }

  async function capture(name) {
    const image = await call("Page.captureScreenshot", {captureBeyondViewport: true});
    fs.writeFileSync("docs/screenshots/phase7-" + name + ".png", Buffer.from(image.data, "base64"));
  }

  async function upload() {
    const {root} = await call("DOM.getDocument");
    const {nodeId} = await call("DOM.querySelector", {nodeId: root.nodeId, selector: "input[type=file]"});
    await call("DOM.setFileInputFiles", {nodeId, files: [path.resolve("src/main/resources/static/images/cars/ferrari/sf90-stradale/cover.jpg")]});
    assert.ok(await evaluate("document.querySelector('input[type=file]').files.length === 1"));
  }

  await go("/admin/login", "管理登录");
  await fill("main", {username:"manager", password:process.env.APEX_ACCOUNT_PASSWORD});
  await click("main button", "/admin", "近期订单");
  await capture("dashboard");
  await evaluate("document.querySelector('#toggle').click()");
  assert.ok(await evaluate("document.body.classList.contains('collapsed')"));
  await evaluate("document.querySelector('#toggle').click()");
  await click("nav a[href='/admin/brands']", "/admin/brands", "新增品牌");
  await capture("brands");
  await click("a[href='/admin/brands/new']", "/admin/brands/new", "保存品牌");
  await fill("main", {code:"demo_brand",name:"演示品牌",country:"中国",nameEn:"Demo",description:"教学资料"});
  await upload();
  await click("main button", "/admin/brands", "操作成功");
  await click("nav a[href='/admin/categories']", "/admin/categories", "新增分类");
  await fill("main form", {code:"TEST_CATEGORY",name:"演示分类",parentId:"1"});
  await click("main form button", "/admin/categories", "操作成功");
  await evaluate("document.querySelectorAll('main details').forEach(item => item.open=true)");
  await capture("categories");
  const categoryId = await evaluate("document.querySelector('input[value=演示分类]').form.action.split('/').pop()");
  const move = "form[action$='/" + categoryId + "/move']";
  await fill(move, {parentId:"2"});
  await click(move + " button", "/admin/categories", "操作成功");
  await go("/cars?categoryId=" + categoryId, "演示分类");
  await go("/admin/cars", "新增车型");
  await capture("cars");
  await click("a[href='/admin/cars/new']", "/admin/cars/new", "创建草稿");
  await fill("main", {sku:"TEST-007", name:"测试车型",brandId:"1",categoryId,price:"123456.78",summary:"演示车",maxPowerPs:"450"});
  await evaluate("document.querySelector('[name=recommended]').click()");
  await click("main form button", "/admin/cars/", "DRAFT");
  const carPath = await evaluate("location.pathname");
  const carId = carPath.split("/").pop();
  await fill("#images form", {altText:"演示封面",sourceType:"OFFICIAL_WEBSITE",sourceUrl:"https://www.ferrari.com/",license:"教学使用"});
  await upload();
  await click("#images form button", carPath, "演示封面");
  await evaluate("document.querySelector('#images details:nth-of-type(2)').open=true");
  const editImage = "#images details:nth-of-type(2) form.editor";
  await fill(editImage, {sortOrder:"2",author:"教学素材"});
  await click(editImage + " button", carPath, "2 · 演示封面");
  await capture("vehicle");
  await evaluate("document.querySelector('#specs details').open=true");
  await fill("#specs form", {groupName:"动力系统",specKey:"ENGINE",specLabel:"发动机",specValue:"V8"});
  await click("#specs form button", carPath, "发动机 · V8");
  await fill("main form.editor", {name:"演示车型",price:"200000.00"});
  await click("main form.editor button", carPath, "演示车型");
  await click("form[action$='/sale'] button", carPath, "ON_SALE");
  await go("/cars/" + carId, "演示车型");
  assert.ok(await evaluate("document.body.innerText.includes('200,000.00') && document.body.innerText.includes('V8') && mainPhoto.naturalWidth > 0"));
  await go("/", "演示车型");
  await go("/admin/inventory?q=TEST-007", "演示车型");
  await capture("inventory");
  await fill("tbody form", {change:"3",reason:"演示补货"});
  await click("tbody button", "/admin/inventory/logs", "演示补货");
  await capture("ledger");
  await go("/admin/inventory?q=TEST-007", "演示车型");
  await fill("tbody form", {change:"-1",reason:"演示调整"});
  await click("tbody button", "/admin/inventory/logs", "演示调整");
  await go("/cars/" + carId, "库存 2 辆");
  if (process.env.APEX_FINAL === "1") {
    const password = process.env.APEX_ACCOUNT_PASSWORD;
    await click("form[action='/logout'] button", "/", "探索车型");
    await go("/register", "用户注册");
    await fill("main", {username:"finalbuyer", password, confirmation:password});
    await click("main button", "/login", "注册成功");
    await fill("main", {password});
    await click("main button", "/garage", "我的车库");
    await go("/cars", "探索车型");
    await fill("main", {q:"TEST-007", brandId:"1"});
    await click(".filters button", "/cars", "演示车型");
    await click("a.card", "/cars/" + carId, "库存 2 辆");
    await click("form[action^='/garage/favorites/'] button", "/cars/" + carId, "取消收藏");
    await click("form[action^='/compare/add/'] button", "/compare", "演示车型");
    await go("/cars/" + carId, "加入购车清单");
    await click("form[action^='/cart/add/'] button", "/cart", "前往结算");
    await click("button[form='checkout-selection']", "/checkout", "确认订单");
    await fill("main", {contactName:"李明", contactPhone:"13800000000"});
    await evaluate("document.querySelector('[name=contactPhone]').dispatchEvent(new Event('input'))");
    await click("main button", "/account/orders/SO", "待支付");
    await click("main a[href^='/payment/']", "/payment/", "模拟支付");
    await click("form[action$='/success'] button", "/account/orders/SO", "已支付");
    await capture("buyer-paid");
    await click("form[action='/logout'] button", "/", "探索车型");
    await go("/admin/login", "管理登录");
    await fill("main", {username:"manager", password});
    await click("main button", "/admin", "近期订单");
    await go("/admin/orders?q=finalbuyer", "演示车型");
    await click("tbody a", "/admin/orders/", "开始处理");
    await click("main form button", "/admin/orders/", "完成交付");
    await click("main form button", "/admin/orders/", "已完成");
    await capture("buyer-delivered");
    await go("/cars/" + carId, "库存 1 辆");
    console.log("PASS: admin-listed vehicle purchased, paid and delivered in Edge");
  }
  await go(carPath, "ON_SALE");
  await click("form[action$='/sale'] button", carPath, "OFF_SALE");
  await go("/cars/" + carId, "车型不存在或已下架");
  await go(carPath, "OFF_SALE");
  await evaluate("document.querySelector('#images details:nth-of-type(2)').open=true");
  await click("#images form[action$='/delete'] button", carPath, "操作成功");
  assert.ok(await evaluate("!document.querySelector('#images form[action$=\\\"/delete\\\"]')"));
  await go("/admin/orders?q=buyer&status=PAID", "SF90 Stradale");
  await capture("orders");
  await click("tbody a", "/admin/orders/", "开始处理");
  await capture("order");
  await click("main form button", "/admin/orders/", "完成交付");
  await click("main form button", "/admin/orders/", "已完成");
  await go("/admin/appointments?status=PENDING_REVIEW", "待审核");
  await click("tbody a", "/admin/appointments/", "确认预约");
  await fill("main form", {remark:"已安排试驾"});
  await click("main button[value=CONFIRMED]", "/admin/appointments/", "已确认");
  await capture("appointment");
  await go("/admin/users?q=buyer", "buyer");
  await capture("users");
  await click("tbody a", "/admin/users/", "禁用账号");
  await click("main button", "/admin/users/", "启用账号");
  await click("main button", "/admin/users/", "禁用账号");
  console.log("PASS: Edge admin navigation, brand, category move, car, image, spec, inventory, order, appointment, user");
});
