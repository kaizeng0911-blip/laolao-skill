// 需要基础库 2.16.1 及以上（canvas 2d + wx.createOffscreenCanvas）
// 小程序版只演示动效：点搜索会展开输入区并显示光标，要真的输入，可以在输入区上再盖一个 <input>
// 例子：文件 App 的液态底栏。左边是搜索珠，右边三个标签；点标签时选中块的前沿先冲过去、后沿被拖着走；
// 点搜索，搜索珠像液体一样漫过去把标签吞掉，右端凝成一颗关闭钮；再点关闭，液体弹回去。弹簧和几何照搬参考实现
const TABS = [
  { title: '文档', hint: '128 份文档', accent: [0.45, 0.52, 1.00], icon: 'doc' },
  { title: '相册', hint: '2,406 张照片和视频', accent: [1.00, 0.46, 0.58], icon: 'photo' },
  { title: '链接', hint: '57 个收藏链接', accent: [0.32, 0.90, 0.74], icon: 'link' },
];
const BAR_H = 52, GAP = 12, INSET = 5, DEMO_TEXT = '液态底栏';
const FONT = '"SF Pro Rounded","PingFang SC","Noto Sans SC",system-ui,sans-serif';
const c01 = v => Math.min(Math.max(v, 0), 1), mix = (a, b, t) => a + (b - a) * t;
const rgba = (c, a) => `rgba(${Math.round(c[0] * 255)},${Math.round(c[1] * 255)},${Math.round(c[2] * 255)},${c01(a).toFixed(4)})`;
const barMetrics = W => {
  const w = Math.max(280, Math.min(W - 44, 356)), tabW = (w - BAR_H - GAP - INSET * 2) / TABS.length;
  return { W: w, H: BAR_H, tabW, tabsX: BAR_H + GAP + INSET, tabCenter: i => BAR_H + GAP + INSET + (i + 0.5) * tabW, fieldX: 46, fieldW: w - BAR_H - GAP - 46 - 14 };
};

function makeLiquid({ autoplay = true, onTap } = {}) {
  const clock = () => Date.now() / 1000;
  const chan = v => ({ v, vel: 0, mode: 'still', to: v, start: 0 });
  // SwiftUI spring(response, dampingFraction)
  const spring = (c, to, r, z) => Object.assign(c, { mode: 'spring', to, k: (2 * Math.PI / r) ** 2, d: 4 * Math.PI * z / r, start: clock() });
  const tween = (c, to, dur, delay = 0, ease = t => 1 - (1 - c01(t)) ** 2) => Object.assign(c, { mode: 'tween', to, dur, ease, start: clock() + delay, from: null });
  const S = {
    expanded: false, selected: 0, query: '', focused: false, lastTouch: -100, last: clock(),
    sR: chan(0), tL: chan(0), iL: chan(0), iR: chan(0),
    field: chan(0), glow: [chan(TABS[0].accent[0]), chan(TABS[0].accent[1]), chan(TABS[0].accent[2])], glowY: chan(0.5),
    page: { from: 0, to: 0, t: chan(1) }, cap: { from: TABS[0].hint, to: TABS[0].hint, t: chan(1) },
    ghost: chan(0), ghostX: 0, ghostY: 0, ghostScale: chan(0.45),
  };
  const all = () => [S.sR, S.tL, S.iL, S.iR, S.field, ...S.glow, S.glowY, S.page.t, S.cap.t, S.ghost, S.ghostScale];
  const step1 = (c, dt, now) => {
    if (c.mode === 'still' || now < c.start) return;
    if (c.mode === 'tween') { if (c.from === null) c.from = c.v; const u = (now - c.start) / c.dur; c.v = mix(c.from, c.to, c.ease(u)); if (u >= 1) { c.v = c.to; c.mode = 'still'; } return; }
    const h = dt / 4;
    for (let i = 0; i < 4; i++) { c.vel += (-c.k * (c.v - c.to) - c.d * c.vel) * h; c.v += c.vel * h; }
    if (Math.abs(c.v - c.to) < 1e-4 && Math.abs(c.vel) < 1e-3) { c.v = c.to; c.vel = 0; c.mode = 'still'; }
  };
  const caption = () => S.expanded ? `在「${TABS[S.selected].title}」里搜索` : TABS[S.selected].hint;
  const setCaption = () => { const t = caption(); if (t !== S.cap.to) { S.cap.from = S.cap.to; S.cap.to = t; S.cap.t.v = 0; S.cap.t.mode = 'still'; tween(S.cap.t, 1, 0.32, 0, u => { u = c01(u); return u < 0.5 ? 2 * u * u : 1 - (-2 * u + 2) ** 2 / 2; }); } };
  const ease7 = u => { u = c01(u); return u < 0.5 ? 2 * u * u : 1 - (-2 * u + 2) ** 2 / 2; };
  S.select = i => {
    if (i === S.selected || S.expanded) return false;
    const right = i > S.selected;
    // 前沿冲向目标，后沿被拖着走
    const lead = [0.34, 0.80], trail = [0.58, 0.66];
    spring(S.iR, i, ...(right ? lead : trail)); spring(S.iL, i, ...(right ? trail : lead));
    S.selected = i;
    TABS[i].accent.forEach((v, k) => tween(S.glow[k], v, 0.7, 0, ease7));
    S.page.from = S.page.to; S.page.to = i; S.page.t.v = 0; S.page.t.mode = 'still'; tween(S.page.t, 1, 0.32, 0, ease7);
    setCaption();
    return true;
  };
  S.setExpanded = (on, focus = false) => {
    if (on === S.expanded) return false;
    if (on) { spring(S.sR, 1, 0.46, 0.70); spring(S.tL, 1, 0.68, 0.74); tween(S.field, 1, 0.34, 0.16); }   // 搜索珠先漫过去吞掉标签，标签左沿再松开、凝成关闭钮
    else { spring(S.tL, 0, 0.44, 0.72); spring(S.sR, 0, 0.66, 0.72); tween(S.field, 0, 0.14); }          // 关闭珠先弹回左边，输入框被拖在后面
    tween(S.glowY, on ? 0.62 : 0.5, 0.7, 0, ease7);
    S.expanded = on; S.focused = on && focus;
    if (!on) setTimeout(() => { if (!S.expanded) S.query = ''; }, 200);
    setCaption();
    return true;
  };
  S.touch = () => { S.lastTouch = clock(); };
  // 用户点了哪里（bar 坐标）
  S.tapBar = (x, y, M) => {
    S.touch();
    if (S.expanded) {
      if (Math.hypot(x - (M.W - M.H / 2), y - M.H / 2) < M.H / 2 + 4) { S.setExpanded(false); onTap && onTap(); return 'close'; }
      if (x > M.fieldX - 8 && x < M.fieldX + M.fieldW) { S.focused = true; return 'field'; }
      return null;
    }
    if (Math.hypot(x - M.H / 2, y - M.H / 2) < M.H / 2 + 4) { S.setExpanded(true, true); onTap && onTap(); return 'search'; }
    for (let i = 0; i < TABS.length; i++) if (Math.abs(x - M.tabCenter(i)) < M.tabW / 2 && y > -6 && y < M.H + 6) { if (S.select(i) && onTap) onTap(); return 'tab'; }
    return null;
  };
  // —— 自动演示：依次点 相册 → 链接 → 文档 → 搜索（打几个字）→ 关闭；用户碰过要等 3.2 秒 ——
  let M = barMetrics(390), gen = null, wakeAt = clock() + 0.8;
  const idle = () => clock() - S.lastTouch >= 3.2;
  function* demoTap(x, y, action) {
    while (!idle()) yield 0.2;
    S.ghostX = x; S.ghostY = y; tween(S.ghost, 1, 0.16); tween(S.ghostScale, 1, 0.16);
    yield 0.2;
    action();
    tween(S.ghost, 0, 0.42); tween(S.ghostScale, 0.45, 0.42);
  }
  function* demo() {
    for (;;) {
      if (S.expanded) { yield* demoTap(M.W - M.H / 2, M.H / 2, () => S.setExpanded(false)); yield 1.0; }
      for (const i of [1, 2, 0]) { yield* demoTap(M.tabCenter(i), M.H / 2, () => { if (!S.expanded) S.select(i); }); yield 0.85; }
      yield* demoTap(M.H / 2, M.H / 2, () => S.setExpanded(true)); yield 0.95;
      for (const ch of DEMO_TEXT) { while (!idle()) yield 0.2; if (!S.expanded || S.focused) break; S.query += ch; yield 0.16; }
      yield 0.9;
      yield* demoTap(M.W - M.H / 2, M.H / 2, () => S.setExpanded(false)); yield 1.25;
    }
  }
  if (autoplay) gen = demo();
  S.step = W => {
    M = barMetrics(W);
    const now = clock(), dt = Math.min(0.05, Math.max(0, now - S.last)); S.last = now;
    all().forEach(c => step1(c, dt, now));
    while (gen && now >= wakeAt) { const r = gen.next(); if (r.done) break; wakeAt = now + (r.value || 0); }
  };
  return S;
}

// —— 液体：几块圆角矩形的有符号距离场，平滑并集（k≈13，相当于 6.5 的模糊再取 0.5 阈值）——
function sdRound(px, py, x, y, w, h) {
  if (w <= 1 || h <= 1) return 1e9;
  const r = Math.min(w, h) / 2, cx = x + w / 2, cy = y + h / 2;
  const qx = Math.abs(px - cx) - w / 2 + r, qy = Math.abs(py - cy) - h / 2 + r;
  return Math.hypot(Math.max(qx, 0), Math.max(qy, 0)) + Math.min(Math.max(qx, qy), 0) - r;
}
function smin(a, b, k) { const h = Math.max(k - Math.abs(a - b), 0) / k; return Math.min(a, b) - h * h * k * 0.25; }
// 这一帧的几何（bar 坐标）
function liquidGeo(S, M) {
  const W = M.W, H = M.H, sR = S.sR.v, tL = S.tL.v;
  const searchRight = mix(H, W - H - GAP, sR), tabsLeft = Math.min(mix(H + GAP, W - H, tL), W - H * 0.72);
  const pull = Math.min(Math.abs(sR - tL), 1), transit = Math.sin(Math.PI * c01((sR + tL) / 2)), thin = 3.2 * pull + 1.2 * transit;   // 两条边不同步 = 液体被拉得越紧越细
  const beadR = 11 * transit, beadX = (searchRight + tabsLeft) / 2;
  const bodies = [[0, thin / 2, Math.max(searchRight, H * 0.8), H - thin], [tabsLeft, thin / 2, W - tabsLeft, H - thin], [beadX - beadR, H / 2 - beadR, beadR * 2, beadR * 2]];
  const stretch = Math.min(Math.abs(S.iR.v - S.iL.v), 1.4), indInset = INSET + 3.6 * stretch, lo = Math.min(S.iL.v, S.iR.v), hi = Math.max(S.iL.v, S.iR.v);
  const indL = Math.max(M.tabsX + lo * M.tabW, tabsLeft + INSET), indR = Math.min(M.tabsX + (hi + 1) * M.tabW, W - INSET);
  return { bodies, tabsRect: [tabsLeft, thin / 2, W - tabsLeft, H - thin], transit, ind: [indL, indInset, Math.max(indR - indL, 0), H - indInset * 2], indCenter: (S.iL.v + S.iR.v) / 2 };
}
// 把液体逐像素画进一张 ImageData（只在形状变了时重算）
// mk(w, h) 返回一块离屏画布（网页用 document.createElement('canvas')，小程序用 wx.createOffscreenCanvas）
function makeGoo(mk) {
  let key = '', cv = null, cw = 0, ch = 0;
  const PAD = 18;
  return (M, geo, dpr) => {
    const w = Math.ceil((M.W + PAD * 2) * dpr), h = Math.ceil((M.H + PAD * 2) * dpr);
    const k = geo.bodies.map(b => b.map(v => v.toFixed(2)).join(',')).join('|') + '@' + dpr;
    if (k !== key || !cv || w !== cw || h !== ch) {
      if (!cv || w !== cw || h !== ch) cv = mk(w, h);
      key = k; cw = w; ch = h;
      const g = cv.getContext('2d'), img = g.createImageData(w, h), d = img.data;
      const top = [0.165, 0.165, 0.195], bot = [0.105, 0.105, 0.125], K = 13;
      for (let j = 0; j < h; j++) {
        const py = j / dpr - PAD, t = c01(py / M.H);
        const R = mix(top[0], bot[0], t) * 255, G = mix(top[1], bot[1], t) * 255, B = mix(top[2], bot[2], t) * 255;
        const rim = py < M.H / 2 ? 0.16 * (1 - c01(py / (M.H / 2))) : 0;
        for (let i = 0; i < w; i++) {
          const px = i / dpr - PAD;
          let s = sdRound(px, py, ...geo.bodies[0]);
          s = smin(s, sdRound(px, py, ...geo.bodies[1]), K);
          if (geo.bodies[2][2] > 1) s = smin(s, sdRound(px, py, ...geo.bodies[2]), K);
          const a = c01(0.5 - s * dpr);
          if (a <= 0) continue;
          const lift = rim * (s > -1.4 ? 1 : 0);   // 上缘 1pt 的亮边
          const o = (j * w + i) * 4;
          d[o] = Math.min(255, R + lift * 255); d[o + 1] = Math.min(255, G + lift * 255); d[o + 2] = Math.min(255, B + lift * 255); d[o + 3] = a * 255;
        }
      }
      g.putImageData(img, 0, 0);
    }
    return { cv, PAD, w, h };
  };
}

function rr(c, x, y, w, h, r) { r = Math.max(0, Math.min(r, w / 2, h / 2)); c.beginPath(); c.moveTo(x + r, y); c.arcTo(x + w, y, x + w, y + h, r); c.arcTo(x + w, y + h, x, y + h, r); c.arcTo(x, y + h, x, y, r); c.arcTo(x, y, x + w, y, r); c.closePath(); }
function line(c, pts, col, w) { c.beginPath(); c.moveTo(pts[0][0], pts[0][1]); for (let i = 1; i < pts.length; i++) c.lineTo(pts[i][0], pts[i][1]); c.strokeStyle = col; c.lineWidth = w; c.lineCap = 'round'; c.lineJoin = 'round'; c.stroke(); }
function icon(c, kind, x, y, col) {
  c.save(); c.translate(x, y); c.strokeStyle = col; c.fillStyle = col; c.lineWidth = 1.6; c.lineCap = 'round'; c.lineJoin = 'round';
  if (kind === 'doc') { rr(c, -5, -6.5, 10, 13, 2); c.stroke(); line(c, [[-2.5, -2], [2.5, -2]], col, 1.4); line(c, [[-2.5, 1], [2.5, 1]], col, 1.4); line(c, [[-2.5, 4], [1, 4]], col, 1.4); }
  else if (kind === 'photo') { rr(c, -6.5, -5, 13, 10, 2); c.stroke(); line(c, [[-4.5, 3], [-1, -0.5], [1.5, 2], [3, 0.5], [4.5, 3]], col, 1.4); c.beginPath(); c.arc(2.5, -2, 1.2, 0, 7); c.fill(); }
  else { c.rotate(-Math.PI / 4); rr(c, -7, -2.8, 8, 5.6, 2.8); c.stroke(); rr(c, -1, -2.8, 8, 5.6, 2.8); c.stroke(); }
  c.restore();
}
function text(c, s, x, y, size, weight, col, align = 'left') { c.font = `${weight} ${size}px ${FONT}`; c.fillStyle = col; c.textAlign = align; c.textBaseline = 'middle'; c.fillText(s, x, y); }

// 画一整帧（W、H 是设计尺寸：手机屏）
function drawLiquid(c, S, W, H, goo, dpr, now) {
  const M = barMetrics(W), bx = (W - M.W) / 2, by = H - 34 - M.H, accent = S.glow.map(g => g.v);
  c.fillStyle = 'rgb(8,8,11)'; c.fillRect(0, 0, W, H);
  // 背后的彩色光晕（跟着选中的标签变色）+ 暗角
  c.save(); c.translate(W / 2, by - 30); c.scale(1.25, S.glowY.v);
  const g = c.createRadialGradient(0, 0, 0, 0, 0, 300); g.addColorStop(0, rgba(accent, 0.20)); g.addColorStop(1, rgba(accent, 0));
  c.fillStyle = g; c.fillRect(-300, -300, 600, 600); c.restore();
  const v = c.createRadialGradient(W / 2, H / 2, 160, W / 2, H / 2, 560); v.addColorStop(0, 'rgba(0,0,0,0)'); v.addColorStop(1, 'rgba(0,0,0,0.55)'); c.fillStyle = v; c.fillRect(0, 0, W, H);
  // 页面内容：标签切换时淡入淡出
  const page = (i, a, dy) => {
    if (a <= 0.01) return;
    c.save(); c.globalAlpha = a; c.translate(0, dy);
    text(c, TABS[i].title, 24, 74, 30, 700, '#fff');
    const ac = TABS[i].accent;
    for (let k = 0; k < 4; k++) {
      const y = 112 + k * 74; rr(c, 20, y, W - 40, 62, 18); c.fillStyle = 'rgba(255,255,255,0.05)'; c.fill();
      rr(c, 32, y + 12, 38, 38, 11); c.fillStyle = rgba(ac, 0.22); c.fill(); icon(c, TABS[i].icon, 51, y + 31, rgba(ac, 0.95));
      rr(c, 84, y + 17, (W - 140) * (0.75 - k * 0.1), 10, 5); c.fillStyle = 'rgba(255,255,255,0.22)'; c.fill();
      rr(c, 84, y + 35, (W - 140) * (0.45 + (k % 2) * 0.12), 8, 4); c.fillStyle = 'rgba(255,255,255,0.10)'; c.fill();
    }
    c.restore();
  };
  const pt = c01(S.page.t.v);
  page(S.page.from, 1 - pt, -6 * pt); page(S.page.to, pt, 6 * (1 - pt));
  // 底栏上方的一行说明
  const ct = c01(S.cap.t.v);
  if (S.cap.from !== S.cap.to && ct < 1) { c.save(); c.globalAlpha = 1 - ct; text(c, S.cap.from, W / 2, by - 26 - 6 * ct, 13, 500, 'rgba(255,255,255,0.34)', 'center'); c.restore(); }
  c.save(); c.globalAlpha = ct; text(c, S.cap.to, W / 2, by - 26 + 6 * (1 - ct), 13, 500, 'rgba(255,255,255,0.34)', 'center'); c.restore();

  // —— 底栏 ——
  const geo = liquidGeo(S, M), tL = S.tL.v, sR = S.sR.v;
  c.save(); c.translate(bx, by);
  // 液体：逐像素算好的一张图，贴上去时带一层软阴影
  const G = goo(M, geo, dpr);
  c.save(); c.shadowColor = 'rgba(0,0,0,0.55)'; c.shadowBlur = 32 * dpr; c.shadowOffsetY = 10 * dpr;
  c.drawImage(G.cv, -G.PAD, -G.PAD, G.w / dpr, G.h / dpr); c.restore();
  // 选中块：自己一小摊液体，前沿冲、后沿拖
  const indA = 1 - c01(tL * 1.7), [ix, iy, iw, ih] = geo.ind;
  if (indA > 0.01 && iw > 1) {
    c.save(); c.globalAlpha = indA;
    const ig = c.createLinearGradient(0, iy, 0, iy + ih); ig.addColorStop(0, 'rgba(255,255,255,0.17)'); ig.addColorStop(1, 'rgba(255,255,255,0.10)');
    rr(c, ix, iy, iw, ih, ih / 2); c.fillStyle = ig; c.fill();
    c.save(); c.clip(); const rg = c.createLinearGradient(0, iy, 0, iy + ih / 2); rg.addColorStop(0, 'rgba(255,255,255,0.12)'); rg.addColorStop(1, 'rgba(255,255,255,0)'); rr(c, ix, iy, iw, ih, ih / 2); c.strokeStyle = rg; c.lineWidth = 2; c.stroke(); c.restore();
    c.restore();
  }
  // 标签文字：被标签那块液体吞掉
  const la = 1 - c01(tL * 2.1);
  if (la > 0.01) {
    c.save(); rr(c, geo.tabsRect[0] + 2, geo.tabsRect[1], geo.tabsRect[2] - 4, geo.tabsRect[3], M.H / 2); c.clip();
    if ('filter' in c && c01(tL) > 0.02) c.filter = `blur(${(c01(tL) * 5).toFixed(2)}px)`;
    TABS.forEach((tb, i) => {
      const near = 1 - Math.min(Math.abs(i - geo.indCenter), 1), col = `rgba(255,255,255,${(mix(0.40, 0.96, near) * la).toFixed(3)})`, sc = mix(0.97, 1, near);
      c.save(); c.translate(M.tabCenter(i) + c01(tL) * 26, M.H / 2); c.scale(sc, sc);
      c.font = `600 14.5px ${FONT}`; const tw = c.measureText(tb.title).width, w = tw + 19;
      icon(c, tb.icon, -w / 2 + 6.5, 0, col); text(c, tb.title, -w / 2 + 19, 0.5, 14.5, 600, col);
      c.restore();
    });
    c.restore();
  }
  // 放大镜：原地不动，液体动的时候呼吸一下
  c.save(); c.translate(M.H / 2 - c01(sR), M.H / 2); const ms = 1 - 0.14 * geo.transit; c.scale(ms, ms);
  c.beginPath(); c.arc(-1.5, -1.5, 6, 0, Math.PI * 2); c.strokeStyle = 'rgba(255,255,255,0.92)'; c.lineWidth = 2.2; c.stroke(); line(c, [[3, 3], [7, 7]], 'rgba(255,255,255,0.92)', 2.4); c.restore();
  // 关闭钮：从液珠里凝出来
  const closeT = c01((tL - 0.45) / 0.55);
  if (closeT > 0.01) {
    c.save(); c.globalAlpha = closeT; c.translate(M.W - M.H / 2, M.H / 2); c.rotate((1 - tL) * -120 * Math.PI / 180); const s = mix(0.4, 1, closeT); c.scale(s, s);
    line(c, [[-5.5, -5.5], [5.5, 5.5]], 'rgba(255,255,255,0.92)', 2.4); line(c, [[5.5, -5.5], [-5.5, 5.5]], 'rgba(255,255,255,0.92)', 2.4); c.restore();
  }
  // 输入框：展开后滑进来、去模糊
  const fa = c01(S.field.v);
  if (fa > 0.01) {
    c.save(); c.globalAlpha = fa; c.translate(M.fieldX - 14 * (1 - fa), 0);
    c.beginPath(); c.rect(0, 0, M.fieldW, M.H); c.clip();
    if ('filter' in c && fa < 0.99) c.filter = `blur(${(5 * (1 - fa)).toFixed(2)}px)`;
    const blink = 0.5 + 0.5 * Math.cos(now * Math.PI * 2 / 1.05), caretA = blink > 0.45 ? 1 : blink / 0.45;
    const caret = x => { rr(c, x, M.H / 2 - 9.5, 2, 19, 1); c.fillStyle = rgba(accent, caretA); c.fill(); };
    c.font = `400 16px ${FONT}`;
    if (!S.query) { caret(0); text(c, '搜索', 3.5, M.H / 2, 16, 400, 'rgba(255,255,255,0.36)'); }
    else { const tw = c.measureText(S.query).width, off = Math.min(0, M.fieldW - 8 - tw); text(c, S.query, off, M.H / 2, 16, 400, '#fff'); caret(off + tw + 1.5); }
    c.restore();
  }
  // 演示用的手指
  const ga = c01(S.ghost.v);
  if (ga > 0.01) {
    c.save(); c.globalAlpha = ga; c.translate(S.ghostX, S.ghostY); const s = S.ghostScale.v; c.scale(s, s);
    c.beginPath(); c.arc(0, 0, 17, 0, Math.PI * 2); c.fillStyle = 'rgba(255,255,255,0.20)'; c.fill(); c.beginPath(); c.arc(0, 0, 16.5, 0, Math.PI * 2); c.strokeStyle = 'rgba(255,255,255,0.35)'; c.lineWidth = 1; c.stroke(); c.restore();
  }
  c.restore();
  return { bx, by, M };
}
// 放进容器：按一块 640 高的手机屏设计，放不下就整体缩小；屏宽 = min(容器宽, 430)
function liquidFit(W, H) { const s = Math.min(1, (H - 12) / 640), dw = Math.min(W * 0.94 / s, 430); return { s, dw, dh: 640, ox: (W - dw * s) / 2, oy: (H - 640 * s) / 2 }; }

// —— 小程序接线 ——
Component({
  properties: { height: { type: Number, value: 560 }, autoplay: { type: Boolean, value: true } },
  data: { h: 560, scr: '' },
  lifetimes: {
    ready() {
      this.S = makeLiquid({ autoplay: this.data.autoplay, onTap: () => wx.vibrateShort({ type: 'light' }) });
      this.goo = makeGoo((w, h) => wx.createOffscreenCanvas({ type: '2d', width: w, height: h }));
      this.createSelectorQuery().select('.c-lq').boundingClientRect(r => {
        const H = this.data.height, F = liquidFit(r.width, H);
        this.F = F;
        this.setData({ h: H, scr: `width: ${F.dw}px; height: ${F.dh}px; transform: translate(${F.ox}px, ${F.oy}px) scale(${F.s})` }, () => {
          this.measureRect();
          this.createSelectorQuery().select('#lq-cv').fields({ node: true }).exec(res => {
            const canvas = res[0] && res[0].node; if (!canvas) return;
            const info = wx.getWindowInfo ? wx.getWindowInfo() : wx.getSystemInfoSync();
            this.dpr = Math.max(0.5, Math.min(2, info.pixelRatio || 2) * F.s);
            canvas.width = Math.round(F.dw * this.dpr); canvas.height = Math.round(F.dh * this.dpr);
            this.canvas = canvas; this.ctx = canvas.getContext('2d');
            this.loop();
          });
        });
      }).exec();
    },
    detached() { this.dead = true; }
  },
  methods: {
    loop() {
      if (this.dead) return;
      const F = this.F;
      this.S.step(F.dw);
      this.ctx.setTransform(this.dpr, 0, 0, this.dpr, 0, 0);
      this.last = drawLiquid(this.ctx, this.S, F.dw, F.dh, this.goo, this.dpr, Date.now() / 1000);
      this.canvas.requestAnimationFrame(() => this.loop());
    },
    measureRect() { this.createSelectorQuery().select('.lq-scr').boundingClientRect(r => { if (r) this.rect = r; }).exec(); },
    onTap(e) {
      if (!this.last) return;
      const t = e.touches[0], r = this.rect || { left: 0, top: 0 }, F = this.F;
      this.S.tapBar((t.clientX - r.left) / F.s - this.last.bx, (t.clientY - r.top) / F.s - this.last.by, this.last.M);
      this.measureRect();
    }
  }
})
