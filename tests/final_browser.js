const fs = require("node:fs");
const assert = require("node:assert/strict");
require("./edge")(async ({base, call, evaluate, sleep, errors}) => {
  await call("Network.enable");
  await call("Runtime.enable");
  const links = new Set();
  const routes = ["/", "/cars", "/cars/22", "/brands", "/login", "/register"];
  for (const [width, height] of [[1440, 960], [768, 1024], [390, 844]]) {
    await call("Emulation.setDeviceMetricsOverride", {width, height, deviceScaleFactor:1, mobile:false});
    for (const route of routes) {
      await call("Page.navigate", {url:base + route});
      for (let i = 0; i < 100; ++i) {
        await sleep(80);
        if (await evaluate("location.pathname === " + JSON.stringify(route) + " && document.readyState === 'complete'")) break;
      }
      const result = await evaluate(`({
        path:location.pathname, width: document.documentElement.scrollWidth,
        broken:[...document.images].filter(i=>!i.naturalWidth).map(i=>i.src),
        links:[...document.links].filter(a=>!a.getAttribute('href') || a.getAttribute('href')==='#').length
      })`);
      assert.equal(result.path, route);
      assert.deepEqual(result.broken, []);
      assert.equal(result.links, 0);
      if (width === 1440) {
        const targets = await evaluate("[...document.links].filter(a=>a.origin===location.origin).map(a=>a.href)");
        for (const url of targets) links.add(url);
      }
      assert.ok(result.width <= width, JSON.stringify(result));
      if (route === "/" || route === "/cars/22" || route === "/cars") {
        const image = await call("Page.captureScreenshot", {captureBeyondViewport:true});
        fs.writeFileSync("docs/screenshots/phase8-" + width + "-" + (route.slice(1).replace("/", "-") || "home") + ".png",
          Buffer.from(image.data, "base64"));
      }
    }
  }
  for (const url of links) {
    const response = await fetch(url, {signal:AbortSignal.timeout(10000)});
    assert.ok(response.ok, url + " " + response.status);
    await response.arrayBuffer();
  }
  console.log("PASS: " + links.size + " unique local links from public pages");
  await call("Page.navigate", {url:base + "/admin/login"});
  await sleep(550);
  await evaluate(`document.querySelector('[name=username]').value='manager';
    document.querySelector('[name=password]').value=${JSON.stringify(process.env.APEX_ACCOUNT_PASSWORD)};
    document.querySelector('main button').click()`);
  for (let i = 0; i < 100; ++i) {
    await sleep(100);
    if (await evaluate("location.pathname === '/admin' && document.readyState === 'complete'")) break;
  }
  assert.equal(await evaluate("location.pathname"), "/admin");
  const settled = await evaluate("document.querySelector('a[href*=SETTLED]').href");
  assert.ok(await evaluate("document.documentElement.scrollWidth <= innerWidth"));
  const image = await call("Page.captureScreenshot", {captureBeyondViewport:true});
  fs.writeFileSync("docs/screenshots/phase8-390-admin.png", Buffer.from(image.data, "base64"));
  await call("Page.navigate", {url:settled});
  await sleep(500);
  assert.ok(await evaluate("document.body.innerText.includes('finalbuyer')"));
  assert.ok(await evaluate("document.documentElement.scrollWidth <= innerWidth"));
  assert.deepEqual(errors, []);
  console.log("PASS: Edge 6 pages x 3 sizes, images, links, console and HTTP errors");
});
