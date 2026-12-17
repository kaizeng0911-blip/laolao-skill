// 需要基础库 2.16.1 及以上（canvas 2d + wx.createOffscreenCanvas）
// 例子：照片转涂鸦 App 的引导页。一张「照片」（黄昏草地上牵着气球的小孩，全部用代码画）带弹性地 3D 翻面，
// 背面是同一构图的蜡笔涂鸦：一笔一笔画出来，线条还会「沸腾」抖动；再翻回照片，同向转满 360°。5.3 秒一轮。
// 左右拖卡片 = 手动搓（松手吸到最近一面）；点卡片或底部按钮 = 翻一次；停手 2.4 秒从当前这一面接着自动播。参数照搬参考实现
const SW = 393, SH = 852, LOOP = 5.3, FLIP_A = 0.70, FLIP_B = 3.35;
const CW = Math.min(SW * 0.52, 215), CH = CW * 4 / 3, CX = SW / 2, CY = SH * 0.468, RAD = CW * 0.105, DIST = Math.max(CW, CH) / 0.6;
const FONT = '"SF Pro Rounded","PingFang SC","Noto Sans SC",system-ui,sans-serif';
const clamp01 = x => Math.min(1, Math.max(0, x)), smooth = x => { const c = clamp01(x); return c * c * (3 - 2 * c); }, seg = (d, a, b) => smooth((d - a) / (b - a));
const springStep = u => { if (u <= 0) return 0; const z = 0.62, w = 7.5, wd = w * Math.sqrt(1 - z * z); return 1 - Math.exp(-z * w * u) * (Math.cos(wd * u) + (z * w / wd) * Math.sin(wd * u)); };
const liftBump = u => { if (u <= 0 || u >= 0.95) return 0; const s = Math.sin(Math.PI * u / 0.95); return s * s; };
const backOut = x => { const c = clamp01(x) - 1; return 1 + 2.4 * c * c * c + 1.4 * c * c; };
const C = (r, g, b, a = 1) => `rgba(${Math.round(r * 255)},${Math.round(g * 255)},${Math.round(b * 255)},${Math.max(0, Math.min(1, a)).toFixed(4)})`;
const rnd = (a, b) => { const x = Math.sin(a * 127.1 + b * 311.7 + 1.3) * 43758.5453; return (x - Math.floor(x)) * 2 - 1; };

// —— 卡片模型：自动脚本 / 手动弹簧 ——
function makeFlip({ onFace } = {}) {
  const M = { origin: null, autoOrigin: 0.72, manual: false, angle: 0, vel: 0, target: 0, dragging: false, dragBase: 0, dragX: 0, dragY: 0, lastTouch: -100, now: 0, doodle: false, changedAt: -100, lift: 0, tiltX: 0 };
  M.step = abs => {
    if (M.origin === null) M.origin = abs;
    const t = abs - M.origin, dt = Math.min(Math.max(t - M.now, 0), 0.05); M.now = t;
    if (M.manual) {
      if (M.dragging) { const na = M.dragBase + M.dragX * 0.75; if (dt > 0) M.vel = M.vel * 0.6 + ((na - M.angle) / dt) * 0.4; M.angle = na; }
      else { const h = dt / 4; for (let i = 0; i < 4; i++) { const acc = -130 * (M.angle - M.target) - 13.5 * M.vel; M.vel += acc * h; M.angle += M.vel * h; } }
      const busy = M.dragging || Math.abs(M.target - M.angle) > 4;
      M.lift += ((busy ? 1 : 0) - M.lift) * Math.min(1, dt * 9);
      const tx = M.dragging ? Math.max(-14, Math.min(14, -M.dragY * 0.09)) : 0;
      M.tiltX += (tx - M.tiltX) * Math.min(1, dt * 10);
      if (!M.dragging && t - M.lastTouch > 2.4 && Math.abs(M.angle - M.target) < 0.3 && Math.abs(M.vel) < 2) {
        M.manual = false; M.autoOrigin = t - (Math.cos(M.target * Math.PI / 180) < 0 ? 2.75 : 0);
      }
    }
    if (!M.manual) {
      let tau = (t - M.autoOrigin) % LOOP; if (tau < 0) tau += LOOP;
      M.angle = 180 * (springStep(tau - FLIP_A) + springStep(tau - FLIP_B)); M.lift = liftBump(tau - FLIP_A) + liftBump(tau - FLIP_B);
      M.tiltX += (0 - M.tiltX) * Math.min(1, dt * 10); M.vel = 0;
    }
    const isD = Math.cos(M.angle * Math.PI / 180) < 0;
    if (isD !== M.doodle) { M.doodle = isD; M.changedAt = t; if (M.manual) onFace && onFace(); }   // 手动翻到另一面时轻震（原版没有震动）
    let a = M.angle % 360; if (a < 0) a += 360;
    let pop = isD ? backOut((t - M.changedAt - 0.22) / 0.5) * (t - M.changedAt > 0.22 ? 1 : 0) : 1 - clamp01((t - M.changedAt) / 0.16);
    if (M.changedAt < -50) pop = 0;
    return { t, angle: a, doodle: M.doodle, draw: M.doodle ? clamp01((t - M.changedAt - 0.04) / 1.25) : 0, pop, lift: M.lift, tiltX: M.tiltX };
  };
  const enter = () => { if (!M.manual) { M.manual = true; M.target = Math.round(M.angle / 180) * 180; M.vel = 0; } M.lastTouch = M.now; };
  M.dragChanged = (dx, dy) => { enter(); if (!M.dragging) { M.dragging = true; M.dragBase = M.angle; } M.dragX = dx; M.dragY = dy; };
  M.flip = () => { enter(); M.target = (Math.round(M.angle / 180) + 1) * 180; M.vel += 240; M.lastTouch = M.now; };
  M.dragEnded = (dx, dy) => {
    enter(); M.dragging = false;
    if (Math.abs(dx) < 8 && Math.abs(dy) < 8) M.flip();
    else { const v = Math.max(-900, Math.min(900, M.vel)); M.target = Math.round((M.angle + v * 0.16) / 180) * 180; }
    M.lastTouch = M.now;
  };
  return M;
}

// —— 手绘线：都先展平成点列，方便按长度「一笔一笔」画出来 ——
const P = (x, y) => [x, y], mid = (a, b) => [(a[0] + b[0]) / 2, (a[1] + b[1]) / 2];
function quadTo(out, a, c, b, n = 6) { for (let i = 1; i <= n; i++) { const u = i / n, v = 1 - u; out.push([v * v * a[0] + 2 * v * u * c[0] + u * u * b[0], v * v * a[1] + 2 * v * u * c[1] + u * u * b[1]]); } }
function smoothPts(p, closed) {
  const n = p.length, out = []; if (n < 2) return out;
  if (closed) { let cur = mid(p[n - 1], p[0]); out.push(cur); for (let i = 0; i < n; i++) { const to = mid(p[i], p[(i + 1) % n]); quadTo(out, cur, p[i], to); cur = to; } return out; }
  out.push(p[0]); if (n === 2) { out.push(p[1]); return out; }
  let cur = p[0];
  for (let i = 1; i < n - 1; i++) { const to = i === n - 2 ? p[n - 1] : mid(p[i], p[i + 1]); quadTo(out, cur, p[i], to); cur = to; }
  return out;
}
// 把折线细分并抖动成手绘线
function wobble(pts, seed, amp, closed = false, step = 9) {
  const out = [], n = pts.length, segs = closed ? n : n - 1; let k = 0;
  for (let i = 0; i < segs; i++) {
    const a = pts[i], b = pts[(i + 1) % n], m = Math.max(1, Math.ceil(Math.hypot(b[0] - a[0], b[1] - a[1]) / step));
    for (let j = 0; j < m; j++) { const u = j / m; out.push([a[0] + (b[0] - a[0]) * u + rnd(seed, k) * amp, a[1] + (b[1] - a[1]) * u + rnd(seed + 57, k) * amp]); k++; }
  }
  if (!closed) { const l = pts[n - 1]; out.push([l[0] + rnd(seed, k) * amp, l[1] + rnd(seed + 57, k) * amp]); }
  return smoothPts(out, closed);
}
function wobCircle(c, rx, ry, seed, amp, n = 13, over = 0.12) {
  const out = [], total = Math.floor(n * (1 + over)), a0 = rnd(seed, 99) * 3;
  for (let i = 0; i <= total; i++) { const a = a0 + i / n * 2 * Math.PI, j = 1 + rnd(seed, i) * amp / Math.max(rx, 1) + i * 0.004; out.push([c[0] + Math.cos(a) * rx * j, c[1] + Math.sin(a) * ry * j]); }
  return smoothPts(out, false);
}
// 锯齿状蜡笔填充：rows 行，每行左右边界由 span(u) 给出
function zigzag(rows, seed, y0, y1, amp, span) {
  const out = [];
  for (let k = 0; k <= rows; k++) { const u = k / rows, y = y0 + (y1 - y0) * u, s = span(u); out.push([(k % 2 === 0 ? s[0] : s[1]) + rnd(seed, k) * amp, y + rnd(seed + 9, k) * amp * 0.6]); }
  return out;
}
const circleSpan = (c, r, u) => { const y = (u * 2 - 1) * r, w = Math.sqrt(Math.max(0, r * r - y * y)) * 0.9; return [c[0] - w, c[0] + w]; };
// 按长度比例 k 画出点列的前一段
function strokeTrim(c, pts, color, w, k) {
  if (k <= 0.001 || pts.length < 2) return;
  let total = 0; const L = [0]; for (let i = 1; i < pts.length; i++) { total += Math.hypot(pts[i][0] - pts[i - 1][0], pts[i][1] - pts[i - 1][1]); L.push(total); }
  const end = total * Math.min(1, k);
  c.beginPath(); c.moveTo(pts[0][0], pts[0][1]);
  for (let i = 1; i < pts.length; i++) {
    if (L[i] <= end) c.lineTo(pts[i][0], pts[i][1]);
    else { const u = (end - L[i - 1]) / Math.max(1e-6, L[i] - L[i - 1]); c.lineTo(pts[i - 1][0] + (pts[i][0] - pts[i - 1][0]) * u, pts[i - 1][1] + (pts[i][1] - pts[i - 1][1]) * u); break; }
  }
  c.strokeStyle = color; c.lineWidth = w; c.lineCap = 'round'; c.lineJoin = 'round'; c.stroke();
}
// 三只气球随时间轻轻飘，手的位置固定
function pose(t) {
  const w = 2 * Math.PI / LOOP, base = [[108, 100], [158, 76], [207, 106]];
  return { b: base.map(([x, y], i) => [x + 5.5 * Math.sin(w * t + i * 1.3) + 2 * Math.sin(w * 3 * t + i * 2), y + 3 * Math.sin(w * 2 * t + i * 2.1)]), hand: [151, 199] };
}
const BR = 25;

// —— 模糊：只在生成静态贴图时用一次（三次方框模糊 ≈ 高斯；先预乘 alpha，边缘不发黑）——
function blurCanvas(cv, r) {
  const g = cv.getContext('2d'), W = cv.width, H = cv.height, img = g.getImageData(0, 0, W, H), d = img.data, n = W * H;
  const ch = [new Float32Array(n), new Float32Array(n), new Float32Array(n), new Float32Array(n)], tmp = new Float32Array(Math.max(W, H));
  for (let i = 0; i < n; i++) { const a = d[i * 4 + 3] / 255; ch[0][i] = d[i * 4] * a; ch[1][i] = d[i * 4 + 1] * a; ch[2][i] = d[i * 4 + 2] * a; ch[3][i] = d[i * 4 + 3]; }
  const rad = Math.max(1, Math.round(r * 0.58));
  const pass = (arr, len, cnt, stride, step) => {
    for (let s = 0; s < cnt; s++) {
      const o = s * stride; let acc = 0;
      for (let i = -rad; i <= rad; i++) acc += arr[o + Math.min(len - 1, Math.max(0, i)) * step];
      for (let i = 0; i < len; i++) { tmp[i] = acc / (2 * rad + 1); acc += arr[o + Math.min(len - 1, i + rad + 1) * step] - arr[o + Math.max(0, i - rad) * step]; }
      for (let i = 0; i < len; i++) arr[o + i * step] = tmp[i];
    }
  };
  for (const arr of ch) for (let k = 0; k < 3; k++) { pass(arr, W, H, W, 1); pass(arr, H, W, 1, W); }
  for (let i = 0; i < n; i++) { const a = ch[3][i]; d[i * 4 + 3] = a; const ia = a > 0.5 ? 255 / a : 0; d[i * 4] = ch[0][i] * ia; d[i * 4 + 1] = ch[1][i] * ia; d[i * 4 + 2] = ch[2][i] * ia; }
  g.putImageData(img, 0, 0);
}
// 新建一张按 q 像素 / 单位 的贴图，ctx 已经换算成「单位」坐标
function layer(mk, q, w, h, ox = 0, oy = 0) { const cv = mk(Math.max(1, Math.ceil(w * q)), Math.max(1, Math.ceil(h * q))), g = cv.getContext('2d'); g.setTransform(q, 0, 0, q, -ox * q, -oy * q); return { cv, g, x: ox, y: oy, w, h }; }
function lin(g, x0, y0, x1, y1, stops) { const gr = g.createLinearGradient(x0, y0, x1, y1); stops.forEach(([p, col]) => gr.addColorStop(p, col)); return gr; }
function rad(g, x, y, r0, r1, stops) { const gr = g.createRadialGradient(x, y, r0, x, y, r1); stops.forEach(([p, col]) => gr.addColorStop(p, col)); return gr; }
function rrPath(g, x, y, w, h, r) { r = Math.min(r, w / 2, h / 2); g.beginPath(); g.moveTo(x + r, y); g.arcTo(x + w, y, x + w, y + h, r); g.arcTo(x + w, y + h, x, y + h, r); g.arcTo(x, y + h, x, y, r); g.arcTo(x, y, x + w, y, r); g.closePath(); }
function ell(g, cx, cy, rx, ry) { g.beginPath(); g.ellipse(cx, cy, Math.max(0.01, rx), Math.max(0.01, ry), 0, 0, Math.PI * 2); }

// —— 照片面：不动的部分先画成贴图（远景、小路、影子、小孩、气球），动的部分每帧画 ——
const SUN = [222, 232];
const BALLOONS = [[[1.0, 0.52, 0.42], [0.86, 0.16, 0.14], [0.33, 0.03, 0.08]], [[1.0, 0.93, 0.55], [0.96, 0.70, 0.10], [0.48, 0.25, 0.02]], [[0.55, 0.72, 1.0], [0.16, 0.33, 0.86], [0.03, 0.07, 0.34]]];
function buildPhoto(mk, q) {
  const S = {};
  // 落日光晕 + 远山 + 树线 + 草地 + 暖光 + 小路
  let A = layer(mk, q, 300, 400), g = A.g;
  g.fillStyle = rad(g, SUN[0], SUN[1], 0, 150, [[0, C(1, 0.86, 0.6, 0.95)], [0.5, C(1, 0.6, 0.3, 0.45)], [1, C(1, 0.5, 0.3, 0)]]); g.fillRect(0, 0, 300, 400);
  g.fillStyle = C(1, 0.96, 0.84); ell(g, SUN[0], SUN[1], 15, 15); g.fill();
  g.beginPath(); g.moveTo(0, 400); for (let x = 0; x <= 300; x += 4) g.lineTo(x, 222 - 16 * Math.sin(x * 0.017 + 0.6) - 7 * Math.sin(x * 0.045 + 2)); g.lineTo(300, 400); g.closePath(); g.fillStyle = C(0.25, 0.20, 0.32); g.fill();
  g.beginPath(); g.moveTo(0, 400);
  for (let x = 0; x <= 300; x += 1.5) {
    const u = x / 11, tri = Math.abs(u - Math.floor(u) - 0.5) * 2, big = 12 + 9 * Math.sin(x * 0.031 + 1) + 6 * Math.sin(x * 0.011), gap = 1 - 0.75 * Math.exp(-Math.pow((x - 222) / 34, 2));
    g.lineTo(x, 236 - ((1 - tri) * (9 + 5 * rnd(8, Math.floor(u))) + big) * gap);
  }
  g.lineTo(300, 400); g.closePath(); g.fillStyle = C(0.045, 0.085, 0.10); g.fill();
  g.fillStyle = lin(g, 0, 234, 0, 400, [[0, C(0.20, 0.25, 0.13)], [0.5, C(0.07, 0.15, 0.09)], [1, C(0.02, 0.06, 0.05)]]); g.fillRect(0, 234, 300, 166);
  g.fillStyle = rad(g, SUN[0], 236, 0, 130, [[0, C(1, 0.62, 0.28, 0.5)], [1, C(1, 0.6, 0.3, 0)]]); g.fillRect(0, 234, 300, 166);
  const path = layer(mk, q, 300, 400), pg = path.g;
  pg.beginPath(); pg.moveTo(196, 236); pg.quadraticCurveTo(150, 290, 40, 400); pg.lineTo(215, 400); pg.quadraticCurveTo(196, 300, 204, 236); pg.closePath();
  pg.fillStyle = lin(pg, 0, 236, 0, 400, [[0, C(0.95, 0.66, 0.40, 0.75)], [0.5, C(0.42, 0.34, 0.26, 0.5)], [1, C(0.16, 0.15, 0.13, 0.4)]]); pg.fill();
  blurCanvas(path.cv, 3 * q); g.save(); g.setTransform(1, 0, 0, 1, 0, 0); g.drawImage(path.cv, 0, 0); g.restore();
  S.back = A;
  // 小孩的影子
  const sh = layer(mk, q, 130, 70, 15, 275); sh.g.beginPath(); sh.g.moveTo(108, 292); sh.g.lineTo(130, 292); sh.g.lineTo(70, 330); sh.g.lineTo(34, 326); sh.g.closePath(); sh.g.fillStyle = C(0, 0.02, 0.03, 0.55); sh.g.fill();
  blurCanvas(sh.cv, 4 * q); S.shadow = sh;
  // 小孩（背影，逆光）
  const kid = layer(mk, q, 90, 130, 80, 170); g = kid.g; const skin = C(0.80, 0.56, 0.44);
  const rrf = (x, y, w, h, r, col) => { rrPath(g, x, y, w, h, r); g.fillStyle = col; g.fill(); };
  rrf(106.5, 262, 8.5, 29, 4, skin); rrf(121, 262, 8.5, 29, 4, skin); rrf(104.5, 287, 12, 7, 3.5, C(0.9, 0.88, 0.86)); rrf(119.5, 287, 12, 7, 3.5, C(0.9, 0.88, 0.86));
  g.strokeStyle = skin; g.lineWidth = 6; g.lineCap = 'round';
  g.beginPath(); g.moveTo(104, 219); g.lineTo(98.5, 241); g.stroke(); g.beginPath(); g.moveTo(132, 218); g.lineTo(151, 199); g.stroke();
  rrf(102, 244, 32, 22, 5, C(0.16, 0.22, 0.42));
  g.beginPath(); g.moveTo(100, 219); g.quadraticCurveTo(101, 211, 111, 210); g.lineTo(125, 210); g.quadraticCurveTo(135, 211, 136, 219); g.lineTo(135.5, 250); g.quadraticCurveTo(118, 254, 100.5, 250); g.closePath(); g.fillStyle = C(0.95, 0.93, 0.90); g.fill();
  g.fillStyle = skin; g.fillRect(114, 204, 8, 8); ell(g, 106, 196.5, 2.5, 3.5); g.fill(); ell(g, 130, 196.5, 2.5, 3.5); g.fill();
  g.fillStyle = rad(g, 124, 190, 0, 20, [[0, C(0.30, 0.19, 0.13)], [1, C(0.12, 0.07, 0.06)]]); ell(g, 118, 195.5, 13, 13.5); g.fill();
  g.globalCompositeOperation = 'source-atop';   // 逆光：左侧冷暗、右侧暖色轮廓光
  g.fillStyle = lin(g, 98, 0, 137, 0, [[0, C(0.03, 0.06, 0.16, 0.62)], [0.62, C(0.05, 0.08, 0.18, 0.42)], [0.88, C(1, 0.62, 0.30, 0.55)], [1, C(1, 0.80, 0.50, 0.85)]]); g.fillRect(80, 170, 90, 130);
  g.globalCompositeOperation = 'source-over'; S.kid = kid;
  // 气球（以气球中心为原点）
  S.balloons = BALLOONS.map(cols => {
    const r = BR, L = layer(mk, q, 2 * r + 12, 2 * r + 18, -r - 6, -r - 6), g = L.g;
    g.beginPath(); g.moveTo(0, r + 0.5); g.lineTo(-3, r + 5.5); g.lineTo(3, r + 5.5); g.closePath(); g.fillStyle = C(...cols[2]); g.fill();
    g.fillStyle = rad(g, r * 0.42, -r * 0.05, 0, r * 1.75, [[0, C(...cols[0])], [0.45, C(...cols[1])], [1, C(...cols[2])]]); ell(g, 0, 0.04 * r, 0.9 * r, 1.04 * r); g.fill();
    const hl = layer(mk, q, 2 * r + 12, 2 * r + 18, -r - 6, -r - 6), h = hl.g;   // 落日的暖色边光 + 天空的冷高光（模糊后只留在气球里）
    h.strokeStyle = lin(h, -r * 0.2, -r, r, r, [[0, C(1, 0.85, 0.6, 0)], [1, C(1, 0.85, 0.6, 0.85)]]); h.lineWidth = 3; ell(h, 0, 0.04 * r, 0.9 * r - 1.5, 1.04 * r - 1.5); h.stroke();
    h.fillStyle = C(0.85, 0.92, 1, 0.5); ell(h, -r * 0.34, -r * 0.41, r * 0.21, r * 0.31); h.fill();
    blurCanvas(hl.cv, 2.5 * q);
    const tmp = layer(mk, q, 2 * r + 12, 2 * r + 18, -r - 6, -r - 6); tmp.g.fillStyle = '#000'; ell(tmp.g, 0, 0.04 * r, 0.9 * r, 1.04 * r); tmp.g.fill();
    tmp.g.globalCompositeOperation = 'source-in'; tmp.g.setTransform(1, 0, 0, 1, 0, 0); tmp.g.drawImage(hl.cv, 0, 0);
    g.save(); g.setTransform(1, 0, 0, 1, 0, 0); g.drawImage(tmp.cv, 0, 0); g.restore();
    return L;
  });
  return S;
}
const put = (c, L) => c.drawImage(L.cv, L.x, L.y, L.w, L.h);
function drawPhoto(c, f, S) {
  const t = f.t, w = 2 * Math.PI / LOOP, ps = pose(t);
  c.fillStyle = lin(c, 0, 0, 0, 400, [[0, C(0.03, 0.05, 0.15)], [0.30, C(0.08, 0.16, 0.33)], [0.47, C(0.36, 0.30, 0.44)], [0.565, C(0.93, 0.52, 0.32)], [0.60, C(0.99, 0.74, 0.42)]]); c.fillRect(0, 0, 300, 400);
  for (let i = 0; i < 26; i++) {   // 星
    const x = (rnd(3, i) * 0.5 + 0.5) * 300, y = (rnd(4, i) * 0.5 + 0.5) * 150, tw = 0.45 + 0.4 * Math.sin(w * 2 * t + i * 1.7), s = 0.7 + (rnd(5, i) * 0.5 + 0.5) * 0.9;
    c.fillStyle = C(1, 0.96, 0.9, tw * (1 - y / 190)); ell(c, x + s / 2, y + s / 2, s / 2, s / 2); c.fill();
  }
  put(c, S.back);
  for (let i = 0; i < 110; i++) {   // 草叶
    const gx = (rnd(11, i) * 0.5 + 0.5) * 300, depth = rnd(12, i) * 0.5 + 0.5, gy = 240 + depth * depth * 165, h = 5 + depth * 20, sway = Math.sin(w * 2 * t + gx * 0.05 + depth * 3) * (1.5 + depth * 4);
    const warm = Math.exp(-Math.pow((gx - SUN[0]) / 80, 2)) * (1 - depth);
    c.beginPath(); c.moveTo(gx, gy); c.quadraticCurveTo(gx + rnd(14, i) * 2, gy - h * 0.6, gx + sway + rnd(13, i) * 4, gy - h);
    c.strokeStyle = C(0.10 + 0.55 * warm, 0.24 + 0.22 * warm - depth * 0.08, 0.10, 0.85); c.lineWidth = 0.8 + depth * 1.2; c.lineCap = 'round'; c.stroke();
  }
  put(c, S.shadow);
  for (let i = 0; i < 3; i++) {   // 气球线
    const bot = [ps.b[i][0], ps.b[i][1] + BR + 5];
    c.beginPath(); c.moveTo(ps.hand[0], ps.hand[1]); c.quadraticCurveTo((ps.hand[0] + bot[0]) / 2 + (i - 1) * 5, (ps.hand[1] + bot[1]) / 2 + 6, bot[0], bot[1]);
    c.strokeStyle = C(1, 0.9, 0.8, 0.55); c.lineWidth = 0.7; c.stroke();
  }
  put(c, S.kid);
  S.balloons.forEach((L, i) => c.drawImage(L.cv, ps.b[i][0] + L.x, ps.b[i][1] + L.y, L.w, L.h));
  c.save(); c.globalCompositeOperation = 'lighter';   // 萤火 / 散景
  for (let i = 0; i < 16; i++) {
    const bx = (rnd(21, i) * 0.5 + 0.5) * 300 + 9 * Math.sin(w * t + i * 1.9), by = 215 + (rnd(22, i) * 0.5 + 0.5) * 170 + 7 * Math.sin(w * 2 * t + i * 0.7);
    const fl = 0.5 + 0.5 * Math.sin(w * 3 * t + i * 2.3), r = 1.2 + (rnd(23, i) * 0.5 + 0.5) * 5.5;
    c.fillStyle = rad(c, bx, by, 0, r * 2.2, [[0, C(1, 0.85, 0.45, 0.20 * fl)], [1, C(1, 0.7, 0.3, 0)]]); ell(c, bx, by, r * 2.2, r * 2.2); c.fill();
    c.fillStyle = C(1, 0.93, 0.6, 0.75 * fl); ell(c, bx, by, 0.9, 0.9); c.fill();
  }
  c.restore();
  c.fillStyle = rad(c, 160, 205, 110, 285, [[0, C(0, 0, 0, 0)], [0.5, C(0, 0, 0.03, 0.12)], [1, C(0, 0, 0.04, 0.62)]]); c.fillRect(0, 0, 300, 400);   // 暗角
  const gs = Math.floor(t * 30) % 64;   // 胶片颗粒
  for (const bright of [true, false]) {
    c.beginPath();
    for (let i = bright ? 0 : 1; i < 360; i += 2) c.rect((rnd(31 + gs, i) * 0.5 + 0.5) * 300, (rnd(131 + gs, i) * 0.5 + 0.5) * 400, 1.1, 1.1);
    c.fillStyle = bright ? C(1, 1, 1, 0.07) : C(0, 0, 0, 0.10); c.fill();
  }
}

// —— 涂鸦面 ——
const INK = [0.13, 0.12, 0.16], RED = [0.93, 0.25, 0.22], YEL = [0.99, 0.75, 0.12], BLU = [0.18, 0.36, 0.88], GRN = [0.22, 0.62, 0.36], ORG = [0.98, 0.52, 0.18], CRAYONS = [RED, YEL, BLU];
function buildPaper(mk, q) {
  const L = layer(mk, q, 300, 400), g = L.g;
  g.fillStyle = lin(g, 0, 0, 300, 400, [[0, C(1, 0.995, 0.985)], [1, C(0.985, 0.975, 0.955)]]); g.fillRect(0, 0, 300, 400);
  g.fillStyle = C(0.5, 0.42, 0.3, 0.07);
  for (let i = 0; i < 150; i++) { ell(g, (rnd(41, i) * 0.5 + 0.5) * 300 + 0.7, (rnd(42, i) * 0.5 + 0.5) * 400 + 0.7, 0.7, 0.7); g.fill(); }
  return L;
}
function drawDoodle(c, f, paper) {
  const t = f.t, d = f.draw, boil = Math.floor(t * 7) % 4, ps = pose(t);   // 线条沸腾：每 1/7 秒换一套抖动
  put(c, paper);
  const st = (pts, col, w, a, b) => strokeTrim(c, pts, C(...col), w, seg(d, a, b));
  st(wobble([P(34, 296), P(150, 293), P(268, 297)], 100 + boil, 1.3), [...INK, 0.85], 1.6, 0, 0.22);   // 地平线
  const sunC = [226, 262];   // 小太阳（和照片里的落日同位）
  st(zigzag(9, 110 + boil, sunC[1] - 11, sunC[1] + 11, 1.2, u => circleSpan(sunC, 12, u)), [...ORG, 0.9], 3.6, 0.62, 0.86);
  st(wobCircle(sunC, 13, 13, 114 + boil, 0.9), INK, 1.5, 0.55, 0.72);
  for (let k = 0; k < 7; k++) { const a = -Math.PI + k / 6 * Math.PI, s0 = 0.70 + k * 0.025; st(wobble([P(sunC[0] + Math.cos(a) * 18, sunC[1] + Math.sin(a) * 18), P(sunC[0] + Math.cos(a) * 25, sunC[1] + Math.sin(a) * 25)], 120 + k + boil * 7, 0.7), ORG, 2.0, s0, s0 + 0.08); }
  [[52, 300], [84, 322], [176, 306], [206, 330], [246, 304], [140, 334], [66, 346]].forEach(([gx, gy], i) => {   // 草
    const s0 = 0.18 + i * 0.04, sw = Math.sin(2 * Math.PI / LOOP * 2 * t + i) * 1.5;
    st(wobble([P(gx - 7, gy - 7), P(gx - 3, gy), P(gx + sw, gy - 12), P(gx + 3, gy), P(gx + 8 + sw, gy - 8)], 130 + i * 3 + boil, 0.7, false, 30), GRN, 2.0, s0, s0 + 0.16);
  });
  // 小孩：先填色，再勾轮廓
  st(zigzag(11, 150 + boil, 214, 248, 1.2, () => [103, 133]), [0.97, 0.90, 0.72, 0.95], 4.2, 0.30, 0.50);
  st(zigzag(6, 154 + boil, 252, 264, 1.0, () => [104, 132]), [...BLU, 0.85], 3.8, 0.34, 0.50);
  const headC = [118, 196];
  st(zigzag(9, 158 + boil, 184, 203, 1.0, u => circleSpan(headC, 13, 0.04 + u * 0.72)), [0.36, 0.22, 0.14], 3.4, 0.22, 0.40);
  st(wobCircle(headC, 13, 13.5, 160 + boil, 0.8), INK, 1.9, 0.05, 0.20);
  st(wobble([P(104, 212), P(132, 211), P(136, 250), P(100, 251)], 164 + boil, 0.9, true), INK, 1.9, 0.12, 0.30);
  st(wobble([P(102, 251), P(102, 266), P(117, 267), P(118, 258), P(119, 267), P(134, 266), P(134, 251)], 168 + boil, 0.7), INK, 1.9, 0.20, 0.34);
  st(wobble([P(110, 267), P(109, 291), P(102, 293)], 172 + boil, 0.7), INK, 1.9, 0.26, 0.36);
  st(wobble([P(126, 267), P(127, 291), P(135, 293)], 176 + boil, 0.7), INK, 1.9, 0.29, 0.39);
  st(wobble([P(104, 217), P(97, 232), P(98, 242)], 180 + boil, 0.7), INK, 1.9, 0.24, 0.33);
  st(wobble([P(132, 217), P(142, 209), ps.hand], 184 + boil, 0.7), INK, 1.9, 0.27, 0.37);
  for (let i = 0; i < 3; i++) {   // 气球线
    const bot = [ps.b[i][0], ps.b[i][1] + BR + 5], s0 = 0.34 + i * 0.05;
    st(smoothPts([ps.hand, [(ps.hand[0] + bot[0]) / 2 + (i - 1) * 5 + rnd(190 + i, boil) * 1.2, (ps.hand[1] + bot[1]) / 2 + 6], bot], false), [...INK, 0.9], 1.3, s0, s0 + 0.16);
  }
  for (let i = 0; i < 3; i++) {   // 气球：旋转的蜡笔涂色 + 轮廓 + 结 + 高光小弧
    const cc = ps.b[i], r = BR, s0 = 0.46 + i * 0.09, k = seg(d, s0 + 0.06, s0 + 0.36);
    if (k > 0.001) {
      c.save(); c.translate(cc[0], cc[1]); c.rotate(-0.5 + i * 0.45);
      strokeTrim(c, zigzag(13, 200 + i * 5 + boil, -r * 0.95, r * 0.95, 1.6, u => { const s = circleSpan([0, 0], r * 0.98, u); return [s[0] * 0.92, s[1] * 0.92]; }), C(...CRAYONS[i], 0.88), 4.6, k);
      strokeTrim(c, zigzag(9, 260 + i * 5 + boil, -r * 0.8, r * 0.8, 2.2, u => { const s = circleSpan([0, 0], r * 0.9, u); return [s[0] * 0.85, s[1] * 0.85]; }), C(...CRAYONS[i], 0.45), 3, k);
      c.restore();
    }
    st(wobCircle(cc, r * 0.9, r * 1.02, 220 + i * 5 + boil, 1.0), INK, 1.9, s0, s0 + 0.16);
    st(wobble([P(cc[0], cc[1] + r + 1), P(cc[0] - 3, cc[1] + r + 6), P(cc[0] + 3, cc[1] + r + 6)], 240 + i + boil, 0.4, true, 30), INK, 1.5, s0 + 0.12, s0 + 0.2);
    const arc = []; for (let j = 0; j <= 8; j++) { const a = (200 + 50 * j / 8) * Math.PI / 180; arc.push([cc[0] + Math.cos(a) * r * 0.58, cc[1] + Math.sin(a) * r * 0.58]); }
    st(arc, [1, 1, 1, 0.95], 2.6, s0 + 0.3, s0 + 0.4);
  }
  const sig = []; for (let sx = 126; sx <= 172; sx += 1.6) { const u = (sx - 126) / 46; sig.push([sx + Math.cos(u * 17) * 3, 366 + Math.sin(u * 17) * 5.5 * (1 - u * 0.5) - u * 3]); }   // 签名
  st(smoothPts(sig, false), [...INK, 0.7], 1.1, 0.82, 0.97);
  st(wobble([P(122, 376), P(180, 371)], 300, 0.6), [...INK, 0.7], 1.0, 0.94, 1.0);
}

// —— 卡片外面弹出来的小涂鸦 ——
const MARKS = [[-152, -128, 0, YEL, 0.2, 1.0], [156, -150, 1, BLU, -0.3, 1.0], [-162, 28, 2, BLU, 0, 0.9], [160, -12, 0, RED, 0.6, 0.8], [150, 122, 3, YEL, 0.1, 1.0], [-146, 138, 1, RED, 0.5, 0.9], [-150, -52, 3, RED, -0.4, 0.8], [158, 58, 2, GRN, 0, 0.75]];
function drawMarks(c, f) {
  const boil = Math.floor(f.t * 7) % 4, unit = CW / 236;
  MARKS.forEach(([dx, dy, kind, col, rot, s], i) => {
    const delay = i * 0.035, p = f.doodle ? Math.max(0, Math.min(1.15, f.pop - delay * 2.2 * (1 - clamp01(f.pop)))) : f.pop;
    if (p <= 0.01) return;
    const k = 0.55 + 0.45 * p, sd = 400 + i * 11 + boil, cs = C(...col);
    c.save(); c.translate(CX + dx * k * unit, CY + dy * k * unit); c.rotate(rot + (1 - p) * 0.9); c.scale(p * s, p * s); c.globalAlpha = clamp01(p * 1.4);
    if (kind === 0) for (let qq = 0; qq < 4; qq++) { const a = qq / 4 * Math.PI, r = qq % 2 === 0 ? 10 : 6.5; strokeTrim(c, wobble([P(-Math.cos(a) * r, -Math.sin(a) * r), P(Math.cos(a) * r, Math.sin(a) * r)], sd + qq, 0.6), cs, 2.6, 1); }   // 星芒
    else if (kind === 1) { const pts = []; for (let qq = 0; qq < 7; qq++) pts.push(P(qq * 5 - 15, qq % 2 === 0 ? -4 : 4)); strokeTrim(c, wobble(pts, sd, 0.6, false, 30), cs, 2.6, 1); }   // 波浪
    else if (kind === 2) strokeTrim(c, wobCircle([0, 0], 7, 7, sd, 0.7, 9), cs, 2.6, 1);   // 圈
    else for (let qq = 0; qq < 3; qq++) { const x = (qq - 1) * 7; strokeTrim(c, wobble([P(x - 2, 6), P(x + 2, -6 - (qq % 2) * 3)], sd + qq, 0.5), cs, 2.6, 1); }   // 三道小撇
    c.restore();
  });
}

// —— 整个场景：背景 + 小涂鸦 + 3D 卡片 + 文案 + 按钮 ——
const BTN_Y = SH - 96, BTN_H = 44;
function makeFlipScene(mk) {
  let q = 0, face = null, fg = null, PH = null, paper = null;
  const ensure = dpr => {
    const nq = Math.min(3, Math.max(0.5, CW / 300 * dpr * 1.25));
    if (face && Math.abs(nq - q) < 0.02) return;
    q = nq; face = mk(Math.round(300 * q), Math.round(400 * q)); fg = face.getContext('2d'); PH = buildPhoto(mk, q); paper = buildPaper(mk, q);
  };
  let btnW = 160;
  const scene = {
    hitCard: (x, y) => Math.abs(x - CX) < CW / 2 + 12 && Math.abs(y - CY) < CH / 2 + 12,
    hitBtn: (x, y) => Math.abs(x - SW / 2) < btnW / 2 + 6 && Math.abs(y - BTN_Y) < BTN_H / 2 + 6,
    draw(c, f, dpr) {
      ensure(dpr);
      const ar = f.angle * Math.PI / 180, eff = f.doodle ? f.angle - 180 : (f.angle < 90 ? f.angle : f.angle - 360);
      const wob = 1.1 * Math.sin(2 * Math.PI / LOOP * 2 * f.t), rz = (-0.6 - 3.6 * Math.cos(ar) + wob) * Math.PI / 180, edge = Math.abs(Math.sin(ar));
      const warm = f.doodle ? clamp01(f.pop) : 0, scale = 1 + 0.085 * f.lift;
      c.setTransform(dpr, 0, 0, dpr, 0, 0);
      c.fillStyle = C(0.936 + 0.030 * warm, 0.936 + 0.020 * warm, 0.946 - 0.016 * warm); c.fillRect(0, 0, SW, SH);
      drawMarks(c, f);
      // 卡面：画在离屏画布上（300 × 400 单位），再贴到 3D 投影后的卡片上
      const FW = face.width, FH = face.height;
      fg.setTransform(1, 0, 0, 1, 0, 0); fg.clearRect(0, 0, FW, FH); fg.setTransform(q, 0, 0, q, 0, 0);
      fg.save(); rrPath(fg, 0, 0, 300, 400, RAD * 300 / CW); fg.clip();
      if (f.doodle) drawDoodle(fg, f, paper); else drawPhoto(fg, f, PH);
      const so = Math.min(1, edge * 1.6) * (f.doodle ? 0.5 : 0.8);   // 扫过卡面的高光
      if (so > 0.005) {
        fg.save(); fg.translate(150 - Math.sin(eff * Math.PI / 180) * 450, 200); fg.scale(1, 1.4); fg.rotate(14 * Math.PI / 180); fg.globalAlpha = so;
        fg.fillStyle = lin(fg, -120, 0, 120, 0, [[0, 'rgba(255,255,255,0)'], [0.5, 'rgba(255,255,255,0.55)'], [1, 'rgba(255,255,255,0)']]); fg.fillRect(-120, -200, 240, 400); fg.restore();
      }
      if (edge > 0.01) { fg.fillStyle = `rgba(0,0,0,${(0.30 * edge * edge).toFixed(4)})`; fg.fillRect(0, 0, 300, 400); }   // 转到侧面时变暗
      fg.restore();
      rrPath(fg, 0.5 * 300 / CW, 0.5 * 300 / CW, 300 - 300 / CW, 400 - 300 / CW, RAD * 300 / CW); fg.strokeStyle = f.doodle ? 'rgba(0,0,0,0.05)' : 'rgba(255,255,255,0.14)'; fg.lineWidth = 300 / CW; fg.stroke();
      // 3D：先绕 y 轴翻（带透视），再绕 x 轴倾斜（带透视），再绕 z 轴小转、放大
      const cE = Math.cos(eff * Math.PI / 180), sE = Math.sin(eff * Math.PI / 180), tl = (f.tiltX + 5 * Math.sin(ar)) * Math.PI / 180, cT = Math.cos(tl), sT = Math.sin(tl), cR = Math.cos(rz), sR = Math.sin(rz);
      const proj = (x, y) => {
        let z = -x * sE, s = DIST / (DIST - z), X = x * cE * s, Y = y * s;
        z = Y * sT; s = DIST / (DIST - z); X *= s; Y = Y * cT * s;
        return [CX + scale * (X * cR - Y * sR), CY + scale * (X * sR + Y * cR)];
      };
      const k = CW / 300, toCard = (u, v) => proj((u - 150) * k, (v - 200) * k);
      // 卡片投影：两层阴影
      const outline = [], rr = RAD / k, cs = [[300 - rr, rr, -90], [300 - rr, 400 - rr, 0], [rr, 400 - rr, 90], [rr, rr, 180]];
      for (const [ox, oy, a0] of cs) for (let j = 0; j <= 6; j++) { const a = (a0 + 15 * j) * Math.PI / 180; outline.push(toCard(ox + Math.cos(a) * rr, oy + Math.sin(a) * rr)); }
      const shadow = (col, blur, oy) => { c.save(); c.shadowColor = col; c.shadowBlur = blur * dpr; c.shadowOffsetY = oy * dpr; c.beginPath(); outline.forEach((p, i) => i ? c.lineTo(p[0], p[1]) : c.moveTo(p[0], p[1])); c.closePath(); c.fillStyle = '#e9e9ec'; c.fill(); c.restore(); };
      shadow('rgba(0,0,0,0.10)', 3, 2); shadow(`rgba(0,0,0,${(0.16 - 0.04 * f.lift).toFixed(3)})`, 16 + 18 * f.lift, 12 + 20 * f.lift);
      // 卡面贴图：竖着切成 24 条，每条拆成两个三角形，各自用仿射变换贴上
      const N = 24, tri = (s0, s1, s2, d0, d1, d2) => {
        const ux = s1[0] - s0[0], uy = s1[1] - s0[1], vx = s2[0] - s0[0], vy = s2[1] - s0[1], det = ux * vy - vx * uy; if (Math.abs(det) < 1e-9) return;
        const Ux = d1[0] - d0[0], Uy = d1[1] - d0[1], Vx = d2[0] - d0[0], Vy = d2[1] - d0[1];
        const a = (Ux * vy - Vx * uy) / det, b = (Uy * vy - Vy * uy) / det, cc = (Vx * ux - Ux * vx) / det, dd = (Vy * ux - Uy * vx) / det;
        const e = d0[0] - a * s0[0] - cc * s0[1], ff = d0[1] - b * s0[0] - dd * s0[1];
        // 裁剪用的三角形每条边向外推 0.8 个像素，相邻两块互相盖住，接缝处不会漏出底色（尖角伸出去的部分落在贴图外面，画不出东西）
        const pts = [d0, d1, d2], area = (d1[0] - d0[0]) * (d2[1] - d0[1]) - (d2[0] - d0[0]) * (d1[1] - d0[1]), sg = area > 0 ? 1 : -1, g = 0.8 / dpr, L2 = [];
        for (let j = 0; j < 3; j++) { const p = pts[j], q2 = pts[(j + 1) % 3], ex = q2[0] - p[0], ey = q2[1] - p[1], l = Math.hypot(ex, ey) || 1, nx = sg * ey / l * g, ny = -sg * ex / l * g; L2.push([p[0] + nx, p[1] + ny, ex, ey]); }
        const poly = [];
        for (let j = 0; j < 3; j++) {
          const A = L2[(j + 2) % 3], B = L2[j], den = A[2] * B[3] - A[3] * B[2];
          if (Math.abs(den) < 1e-9) { poly.push(pts[j]); continue; }
          const tt = ((B[0] - A[0]) * B[3] - (B[1] - A[1]) * B[2]) / den; poly.push([A[0] + A[2] * tt, A[1] + A[3] * tt]);
        }
        c.save(); c.setTransform(dpr, 0, 0, dpr, 0, 0); c.beginPath(); c.moveTo(poly[0][0], poly[0][1]); c.lineTo(poly[1][0], poly[1][1]); c.lineTo(poly[2][0], poly[2][1]); c.closePath(); c.clip();
        c.setTransform(a * dpr, b * dpr, cc * dpr, dd * dpr, e * dpr, ff * dpr); c.drawImage(face, 0, 0); c.restore();
      };
      let top0 = toCard(0, 0), bot0 = toCard(0, 400);
      for (let i = 0; i < N; i++) {
        const u1 = (i + 1) / N * 300, top1 = toCard(u1, 0), bot1 = toCard(u1, 400), s0 = i / N * FW, s1 = (i + 1) / N * FW;
        tri([s0, 0], [s1, 0], [s0, FH], top0, top1, bot0); tri([s1, 0], [s1, FH], [s0, FH], top1, bot1, bot0);
        top0 = top1; bot0 = bot1;
      }
      // 文案
      c.setTransform(dpr, 0, 0, dpr, 0, 0);
      const ty = CY + CH / 2 + 54, l1 = ty - 12, l2 = ty + 15, ink = 'rgb(18,18,23)';
      c.font = `700 19px ${FONT}`; const wa = c.measureText('把照片变成').width, wb = c.measureText('涂鸦').width, x0 = SW / 2 - (wa + wb) / 2;
      c.textBaseline = 'middle'; c.textAlign = 'left'; c.fillStyle = ink; c.fillText('把照片变成', x0, l1); c.fillText('涂鸦', x0 + wa, l1);
      const uk = f.doodle ? seg(f.draw, 0.55, 0.95) : f.pop;   // 「涂鸦」下面那道红色蜡笔线
      if (uk > 0.01) { const bx = x0 + wa, by = l1 + 8.5, boil = Math.floor(f.t * 7) % 4; strokeTrim(c, wobble([P(bx - 2, by + 5), P(bx + wb * 0.5, by + 3.4), P(bx + wb + 2, by + 5.5), P(bx + wb * 0.3, by + 8.5), P(bx + wb * 0.9, by + 8)], 500 + boil, 0.6, false, 14), C(...RED), 2.2, uk); }
      c.font = `500 13.5px ${FONT}`; c.textAlign = 'center'; c.fillStyle = 'rgba(18,18,23,0.48)'; c.fillText('挑一张喜欢的照片，剩下的交给我们画。', SW / 2, l2);
      // 按钮
      c.font = `600 15px ${FONT}`; const tw = c.measureText('选一张照片').width; btnW = 44 + 14 + 7 + tw;
      rrPath(c, SW / 2 - btnW / 2, BTN_Y - BTN_H / 2, btnW, BTN_H, BTN_H / 2); c.fillStyle = 'rgb(18,18,23)'; c.fill();
      const ix = SW / 2 - btnW / 2 + 22 + 7, iy = BTN_Y, star = (x, y, r) => { c.beginPath(); for (let j = 0; j < 8; j++) { const a = j * Math.PI / 4 - Math.PI / 2, rr2 = j % 2 ? r * 0.32 : r; c.lineTo(x + Math.cos(a) * rr2, y + Math.sin(a) * rr2); } c.closePath(); c.fill(); };
      c.fillStyle = '#fff'; star(ix - 1, iy + 1.5, 6.5); star(ix + 5, iy - 5, 3);
      c.textAlign = 'left'; c.fillText('选一张照片', SW / 2 - btnW / 2 + 22 + 14 + 7, BTN_Y + 0.5);
    }
  };
  return scene;
}
function flipFit(W, H) { const k = Math.min((H - 24) / SH, (W * 0.9) / SW, 1); return { k, ox: (W - SW * k) / 2, oy: (H - SH * k) / 2 }; }

// —— 小程序接线 ——
Component({
  properties: { height: { type: Number, value: 640 } },
  data: { h: 640, scr: '' },
  lifetimes: {
    ready() {
      this.M = makeFlip({ onFace: () => wx.vibrateShort({ type: 'light' }) });
      this.scene = makeFlipScene((w, h) => wx.createOffscreenCanvas({ type: '2d', width: w, height: h }));
      this.createSelectorQuery().select('.c-flp').boundingClientRect(r => {
        const H = this.data.height, F = flipFit(r.width, H);
        this.F = F;
        this.setData({ h: H, scr: `width: ${SW}px; height: ${SH}px; transform: translate(${F.ox}px, ${F.oy}px) scale(${F.k})` }, () => {
          this.measureRect();
          this.createSelectorQuery().select('#fl-cv').fields({ node: true }).exec(res => {
            const canvas = res[0] && res[0].node; if (!canvas) return;
            const info = wx.getWindowInfo ? wx.getWindowInfo() : wx.getSystemInfoSync();
            this.dpr = Math.max(0.5, Math.min(2, info.pixelRatio || 2) * F.k);
            canvas.width = Math.round(SW * this.dpr); canvas.height = Math.round(SH * this.dpr);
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
      this.scene.draw(this.ctx, this.M.step(Date.now() / 1000), this.dpr);
      this.canvas.requestAnimationFrame(() => this.loop());
    },
    measureRect() { this.createSelectorQuery().select('.fl-scr').boundingClientRect(r => { if (r) this.rect = r; }).exec(); },
    pt(t) { const r = this.rect || { left: 0, top: 0 }, k = this.F.k; return [(t.clientX - r.left) / k, (t.clientY - r.top) / k]; },
    onStart(e) {
      this.measureRect(); if (!this.ctx) return; const [x, y] = this.pt(e.touches[0]);
      this.mode = this.scene.hitBtn(x, y) ? 'btn' : this.scene.hitCard(x, y) ? 'card' : null; this.x0 = x; this.y0 = y;
      if (this.mode === 'card') this.M.dragChanged(0, 0);
    },
    onMove(e) { if (this.mode !== 'card') return; const [x, y] = this.pt(e.touches[0]); this.M.dragChanged(x - this.x0, y - this.y0); },
    onEnd(e) {
      if (!this.mode) return; const [x, y] = this.pt(e.changedTouches[0]);
      if (this.mode === 'card') this.M.dragEnded(x - this.x0, y - this.y0); else if (this.scene.hitBtn(x, y)) this.M.flip();
      this.mode = null;
    }
  }
})
