const fs = require("node:fs");
const assert = require("node:assert/strict");
require("./edge")(async ({base, call, evaluate, sleep}) => {
  for (const [path, name] of [["/cars", "catalog"], ["/cars/1", "detail"], ["/cars/21", "missing"]]) {
    await call("Page.navigate", {url: base + path});
    for (let i = 0; i < 80; i++) {
      await sleep(100);
      if (await evaluate("location.pathname === '" + path + "' && document.readyState === 'complete'")) break;
    }
    assert.equal(await evaluate("location.pathname"), path);
    if (name === "missing") {
      assert.equal(await evaluate("mainPhoto.alt"), "图片暂不可用");
    } else {
      assert.deepEqual(await evaluate("Array.from(document.images).filter(i => !i.naturalWidth).map(i => i.src)"), []);
    }
    const screenshot = await call("Page.captureScreenshot", {captureBeyondViewport: true});
    fs.writeFileSync("docs/screenshots/" + name + ".png", Buffer.from(screenshot.data, "base64"));
    if (name === "detail") {
      assert.ok(await evaluate("document.querySelectorAll('.thumbs button')[1].click(); mainPhoto.src === document.querySelectorAll('.thumbs img')[1].src"));
    }
  }
  console.log("PASS: Edge gallery, missing image, 3 screenshots");
});
