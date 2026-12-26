const fs = require("node:fs");
const assert = require("node:assert/strict");
require("./edge")(async ({base, call, evaluate, sleep}) => {
  async function wait(path, text) {
    for (let i = 0; i < 100; i++) {
      await sleep(100);
      if (await evaluate("document.readyState === 'complete' && location.pathname === " +
          JSON.stringify(path) + " && document.body.innerText.includes(" + JSON.stringify(text) + ")")) return;
    }
    throw Error("Expected " + path + " " + text);
  }
  async function click(selector, path, text) {
    assert.ok(await evaluate("Boolean(document.querySelector(" + JSON.stringify(selector) + "))"), selector);
    await evaluate("document.querySelector(" + JSON.stringify(selector) + ").click()");
    await wait(path, text);
  }
  async function capture(name) {
    assert.ok(await evaluate("Array.from(document.images).every(i => i.naturalWidth > 0)"));
    const image = await call("Page.captureScreenshot", {captureBeyondViewport: true});
    fs.writeFileSync("docs/screenshots/phase5-" + name + ".png", Buffer.from(image.data, "base64"));
  }
  const history = "/account/appointments";
  await call("Page.navigate", {url: base + "/"});
  await wait("/", "预约试驾");
  await click("header a[href='/test-drive']", "/login", "登录后继续预约试驾");
  await evaluate("document.querySelector('[name=username]').value='driver';" +
    "document.querySelector('[name=password]').value=" + JSON.stringify(process.env.APEX_ACCOUNT_PASSWORD));
  await click("main button", "/test-drive", "选择车型");
  await capture("choice");
  await evaluate("document.querySelector('select[name=carId]').value='1'");
  await click("main button", "/test-drive", "提交预约");
  await click("header a[href='/garage']", "/garage", "我的车库");
  await click("main a[href='/account/appointments']", history, "暂无预约");
  await click("main a[href='/cars']", "/cars", "探索车型");
  await capture("catalog");
  await click("main a[href='/test-drive?carId=1']", "/test-drive", "提交预约");
  assert.ok(await evaluate("document.querySelector('#phoneHint').innerText.includes('至少 7 位数字')"));
  await evaluate(`document.querySelector('[name=contactName]').value='李明';
    document.querySelector('[name=appointmentTime]').value='2035-06-20T14:30';
    document.querySelector('[name=storeName]').value='上海旗舰展厅'`);
  for (const value of ["123456", "1234567x", "123-456"]) {
    assert.ok(await evaluate(`(() => {
      const phone = document.querySelector('[name=contactPhone]');
      phone.value = '${value}';
      phone.dispatchEvent(new Event('input'));
      return phone.form.querySelector('button').disabled && !phone.form.checkValidity()
        && document.querySelector('#phoneHint').classList.contains('danger');
    })()`));
  }
  await capture("invalid-phone");
  await evaluate(`document.querySelector('[name=contactPhone]').value='13800000000';
    document.querySelector('[name=contactPhone]').dispatchEvent(new Event('input'))`);
  assert.ok(await evaluate("!document.querySelector('main button').disabled"));
  await capture("form");
  await click("main button", history, "待审核");
  await capture("pending");
  await click("header a[href='/garage']", "/garage", "我的预约");
  await click("main a[href='/account/appointments']", history, "上海旗舰展厅");
  await click("main button", history, "已取消");
  assert.equal(await evaluate("document.querySelector('main button') === null"), true);
  await capture("cancelled");
  console.log("PASS: Edge home and catalog booking, login return, live phone validation, history, cancellation");
});
