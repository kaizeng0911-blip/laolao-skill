// 需要基础库 2.9.0 及以上（canvas 2d）
// 例子：白噪音 App 的「睡眠定时」。午夜天空 + 云海，点右下角月亮按钮，面板从底部弹起、云海一起上浮；
// 上下拖滚轮选时长（像 iPhone 的圆柱滚轮），点「开始」后左上角出现倒计时。5.5 秒自动循环；颜色、弹簧、布局照搬参考实现
const SW = 390, SH = 844, LOOP = 5.5;
const L = { W: SW, H: SH, u: 1, top: 59 };
L.sheetH = L.H * 0.64; L.rowH = 37; L.fabSize = 56; L.fabX = L.W - 50; L.fabY = L.H - 92;
L.sheetTop = s => L.H - L.sheetH * s;
L.wheelCY = s => L.sheetTop(s) + L.sheetH * 0.435;
L.startRect = s => { const h = 48, w = L.W - 84; return { x: (L.W - w) / 2, y: L.sheetTop(s) + L.sheetH - 118 - h / 2, w, h }; };
const OPTS = [['1 分钟', 1], ['5 分钟', 5], ['10 分钟', 10], ['15 分钟', 15], ['20 分钟', 20], ['25 分钟', 25], ['30 分钟', 30], ['45 分钟', 45], ['50 分钟', 50], ['55 分钟', 55],
  ['1 小时', 60], ['1 小时 30 分', 90], ['2 小时', 120], ['2 小时 30 分', 150], ['3 小时', 180]];
const HI = OPTS.length - 1;
// 云海：5 层，每层几个正圆「穹顶」。cy / dy 按屏高比例，x / r 按屏宽比例
const CLOUDS = [
  [0.500, 0x4A2390, 0x321A78, 0x22145E, 0x8A5CE0, [[0.04, 0.21, 0.012, 0.3], [0.34, 0.27, -0.006, 1.7], [0.64, 0.22, 0.016, 3.1], [0.93, 0.26, 0, 4.4]]],
  [0.575, 0x3A2AB8, 0x271C96, 0x1B1478, 0x7B6CF2, [[-0.03, 0.24, 0, 2.2], [0.22, 0.20, 0.018, 0.9], [0.50, 0.29, -0.004, 5.0], [0.80, 0.22, 0.014, 3.6], [1.04, 0.21, 0, 1.2]]],
  [0.665, 0x3434DC, 0x2020B4, 0x16169A, 0x7F86FF, [[0.12, 0.28, 0, 4.0], [0.44, 0.22, 0.02, 2.6], [0.73, 0.31, -0.008, 0.4], [1.02, 0.22, 0.012, 5.5]]],
  [0.785, 0x3D48F8, 0x2228D8, 0x181CC0, 0x8E9BFF, [[-0.06, 0.30, 0.01, 1.0], [0.30, 0.34, -0.006, 3.3], [0.66, 0.26, 0.02, 5.2], [0.97, 0.33, 0, 2.0]]],
  [0.935, 0x4C60FF, 0x2A38F2, 0x1E28DC, 0xA4B4FF, [[0.08, 0.35, 0, 0], [0.50, 0.39, 0.012, 2.9], [0.93, 0.36, -0.004, 4.7]]]];
// 54 颗星（参考实现用固定种子的随机数生成，这里直接列出结果）：x, y, 半径, 闪烁倍频, 相位
const STARS = [[0.0033,0.1749,0.829,2,2.247],[0.5191,0.3553,0.612,2,2.791],[0.4571,0.0337,1.291,3,2.615],[0.4152,0.3677,0.619,3,0.235],[0.9487,0.4328,1.136,1,5.31],[0.8416,0.0352,0.597,2,4.28],[0.7603,0.1688,0.724,2,1.926],[0.8525,0.3019,0.858,2,0.481],[0.0847,0.0325,1.328,3,4.236],[0.2611,0.164,1.295,2,5.768],[0.0355,0.1455,0.86,1,2.311],[0.5111,0.3622,0.919,3,4.667],[0.8499,0.1327,1.319,3,5.607],[0.2432,0.0168,1.276,1,4.484],[0.1888,0.2713,1.576,2,3.395],[0.586,0.4141,0.598,3,5.962],[0.7987,0.1343,1.073,1,1.375],[0.1853,0.2827,0.62,2,2.785],[0.7151,0.0383,1.209,2,2.089],[0.1616,0.145,0.502,1,5.182],[0.0014,0.3238,0.552,3,3.065],[0.1637,0.4017,1.373,3,5.841],[0.3065,0.3561,0.968,2,1.689],[0.4843,0.2199,1.506,2,0.994],[0.7981,0.2579,0.732,3,0.425],[0.9911,0.4494,0.624,1,0.026],[0.8125,0.2507,1.466,3,3.338],[0.9137,0.2457,1.416,1,2.718],[0.3036,0.4117,0.904,2,2.458],[0.4068,0.3004,1.285,1,3.247],[0.1316,0.354,1.488,3,1.183],[0.3656,0.4371,0.951,1,0.658],[0.5214,0.3593,0.877,3,0.127],[0.1423,0.0615,1.01,2,6.025],[0.2397,0.0616,1.564,1,5.115],[0.1669,0.3823,1.522,1,1.569],[0.1375,0.01,1.284,2,0.685],[0.7774,0.417,1.556,1,4.535],[0.4164,0.3228,1.459,3,2.217],[0.2399,0.2288,1.245,1,4.701],[0.4511,0.3372,0.516,1,6.008],[0.8861,0.2239,0.61,2,0.812],[0.9729,0.1541,1.418,1,5.224],[0.9377,0.4148,1.075,1,2.159],[0.7959,0.0148,1.554,2,4.112],[0.4001,0.3849,1.282,3,5.662],[0.9912,0.2775,0.684,1,4.75],[0.4584,0.0325,1.512,2,0.002],[0.3587,0.239,0.554,3,4.469],[0.2122,0.1999,1.456,3,0.412],[0.2694,0.1907,0.848,1,5.636],[0.9129,0.3995,1.053,3,0.996],[0.7732,0.3062,0.674,3,4.375],[0.3275,0.3892,1.008,2,3.928]];
const FONT = '"PingFang SC","Noto Sans SC",system-ui,sans-serif', MONO = 'ui-monospace,"SF Mono",Menlo,Consolas,"PingFang SC","Noto Sans SC",monospace';
const clamp01 = x => Math.min(1, Math.max(0, x)), lerp = (a, b, t) => a + (b - a) * t;
const smooth = (a, b, x) => { const u = clamp01((x - a) / (b - a)); return u * u * (3 - 2 * u); };
// 欠阻尼弹簧的阶跃响应 0 → 1
const springStep = (u, damp, freq) => u <= 0 ? 0 : (u >= 1.6 ? 1 : 1 - Math.exp(-damp * u) * (Math.cos(freq * u) + damp / freq * Math.sin(freq * u)));
const bump = (x, a, b) => { const u = (x - a) / (b - a); return (u <= 0 || u >= 1) ? 0 : Math.sin(u * Math.PI); };
const rgb = (h, a = 1) => `rgba(${(h >> 16) & 255},${(h >> 8) & 255},${h & 255},${Math.max(0, Math.min(1, a)).toFixed(4)})`;

// —— 引擎：没人碰时按 5.5 秒脚本自动演示；一碰就切到手动（弹簧），4 秒没人碰再回到演示 ——
function makeSleep({ onTick, onTap } = {}) {
  const E = { t0: null, autoStart: 0, manual: false, lastTouch: 0, lastT: 0, s: 0, sVel: 0, sTarget: 0, w: 5, wVel: 0, wTarget: 5,
    touching: false, dragging: false, dragStartW: 5, lastDragW: 5, chipOn: false, chipEnd: 0, chipAlpha: 0, chipSecs: 60, fabPressT: -10, startPressT: -10, taps: [], lastIdx: 5,
    x0: 0, y0: 0, vy: 0, lastY: 0, lastMT: 0 };
  E.auto = p => {
    const o = { s: 0, w: 5, fabPress: 0, startPress: 0, chipAlpha: 0, chipSeconds: 60, ripples: [] };
    const rise = springStep((p - 0.40) / 0.62, 6.2, 5.0), fu = clamp01((p - 4.28) / 0.52), fall = fu < 0.5 ? 4 * fu * fu * fu : 1 - Math.pow(-2 * fu + 2, 3) / 2;
    o.s = rise * (1 - fall);
    const seg = (a, d, delta) => delta * springStep((p - a) / d, 6.6, 6.4);
    let w = 5 + seg(1.22, 0.62, 6) + seg(2.12, 0.42, -1) + seg(2.66, 0.62, -9) + seg(3.40, 0.40, -1);   // 25 分钟 → 1 小时 30 分 → 1 小时 → 5 分钟 → 1 分钟
    if (p > 4.9) w = 5;
    o.w = w; o.fabPress = bump(p, 0.16, 0.46); o.startPress = bump(p, 3.98, 4.30);
    o.chipAlpha = smooth(4.40, 4.66, p) * (1 - smooth(5.12, 5.42, p)); o.chipSeconds = p < 5.02 ? 60 : 59;
    if (p > 0.18 && p < 0.80) o.ripples.push([L.fabX, L.fabY, (p - 0.18) / 0.62]);
    if (p > 4.0 && p < 4.5) { const r = L.startRect(o.s); o.ripples.push([r.x + r.w / 2, r.y + r.h / 2, (p - 4.0) / 0.5]); }
    return o;
  };
  E.frame = t => {
    if (E.t0 === null) { E.t0 = t; E.autoStart = t; E.lastT = t; }
    const dt = Math.min(1 / 30, Math.max(0, t - E.lastT)); E.lastT = t;
    if (!E.manual) return E.auto((t - E.autoStart) % LOOP);
    for (let i = 0; i < 2; i++) {   // 半步细分，保持稳定
      const h = dt / 2;
      E.sVel += (190 * (E.sTarget - E.s) - 23 * E.sVel) * h; E.s += E.sVel * h;
      if (!E.dragging) { E.wVel += (150 * (E.wTarget - E.w) - 21 * E.wVel) * h; E.w += E.wVel * h; }
    }
    const idx = Math.round(Math.min(HI, Math.max(0, E.w)));
    if (idx !== E.lastIdx) { E.lastIdx = idx; onTick && onTick(); }   // 滚过一格轻震一下（原版没有震动）
    E.chipAlpha += ((E.chipOn ? 1 : 0) - E.chipAlpha) * Math.min(1, dt * 9);
    if (E.chipOn) { E.chipSecs = Math.max(0, Math.ceil(E.chipEnd - t)); if (E.chipEnd - t <= 0) E.chipOn = false; }
    E.taps = E.taps.filter(q => t - q[2] <= 0.6);
    if (!E.touching && t - E.lastTouch > 4.0) {   // 闲置后回到自动循环
      E.sTarget = 0; E.chipOn = false;
      if (E.s < 0.004 && Math.abs(E.sVel) < 0.02 && E.chipAlpha < 0.02) { E.manual = false; E.autoStart = t; E.w = 5; E.wTarget = 5; E.wVel = 0; E.s = 0; E.sVel = 0; return E.auto(0); }
    }
    return { s: Math.max(0, E.s), w: E.w, fabPress: bump(t - E.fabPressT, 0, 0.3), startPress: bump(t - E.startPressT, 0, 0.32), chipAlpha: E.chipAlpha, chipSeconds: E.chipSecs,
      ripples: E.taps.map(q => [q[0], q[1], (t - q[2]) / 0.6]) };
  };
  const enterManual = t => {
    if (E.manual) return;
    const p = (t - E.autoStart) % LOOP, o = E.auto(p);
    E.s = o.s; E.sVel = 0; E.sTarget = (p > 0.3 && p < 4.2) ? 1 : 0;
    E.w = o.w; E.wVel = 0; E.wTarget = Math.round(o.w); E.lastIdx = Math.round(o.w);
    E.chipOn = o.chipAlpha > 0.5; E.chipAlpha = o.chipAlpha; E.chipEnd = t + 59.6; E.chipSecs = 60; E.manual = true;
  };
  const rubber = x => x < 0 ? -(1 - 1 / (1 - x * 0.55)) / 0.55 * 0.9 : (x > HI ? HI + (1 - 1 / (1 + (x - HI) * 0.55)) / 0.55 * 0.9 : x);
  E.down = (x, y, t) => {
    enterManual(t); E.lastTouch = t; E.touching = true; E.x0 = x; E.y0 = y; E.lastY = y; E.lastMT = t; E.vy = 0;
    if (E.sTarget > 0.5 && Math.abs(y - L.wheelCY(E.s)) < L.rowH * 3.3) { E.dragging = true; E.dragStartW = E.w; E.wVel = 0; }
  };
  E.move = (x, y, t) => {
    if (!E.touching) return; E.lastTouch = t;
    if (t > E.lastMT) { E.vy = E.vy * 0.5 + (y - E.lastY) / (t - E.lastMT) * 0.5; E.lastY = y; E.lastMT = t; }
    if (E.dragging) { E.lastDragW = E.w; E.w = rubber(E.dragStartW - (y - E.y0) / L.rowH); }
  };
  E.up = (x, y, t) => {
    if (!E.touching) return; E.lastTouch = t;
    const moved = Math.hypot(x - E.x0, y - E.y0);
    if (moved < 8) {
      E.taps.push([x, y, t]);
      if (E.sTarget < 0.5) {
        if (Math.abs(x - L.fabX) < L.fabSize * 0.9 && Math.abs(y - L.fabY) < L.fabSize * 0.9) { E.sTarget = 1; E.fabPressT = t; onTap && onTap(); }
      } else if (y < L.sheetTop(E.s)) E.sTarget = 0;
      else {
        const r = L.startRect(E.s);
        if (x > r.x - 8 && x < r.x + r.w + 8 && y > r.y - 12 && y < r.y + r.h + 12) {
          E.startPressT = t; E.sTarget = 0; onTap && onTap();
          const idx = Math.round(Math.min(HI, Math.max(0, E.wTarget)));
          E.chipOn = true; E.chipEnd = t + OPTS[idx][1] * 60 - 0.4;
        } else if (E.dragging) { const d = Math.round((y - L.wheelCY(E.s)) / L.rowH); E.wTarget = Math.min(HI, Math.max(0, Math.round(E.w) + d)); }
      }
    } else if (E.dragging) {
      const proj = E.dragStartW - (y - E.y0 + E.vy * 0.25) / L.rowH;   // 按松手时的速度往前预估一段
      E.wTarget = Math.min(HI, Math.max(0, Math.round(proj))); E.wVel = (E.w - E.lastDragW) * 30;
    }
    E.dragging = false; E.touching = false;
  };
  return E;
}

// —— 绘制 ——
function rrect(c, x, y, w, h, r) { r = Math.max(0, Math.min(r, w / 2, h / 2)); c.beginPath(); c.moveTo(x + r, y); c.arcTo(x + w, y, x + w, y + h, r); c.arcTo(x + w, y + h, x, y + h, r); c.arcTo(x, y + h, x, y, r); c.arcTo(x, y, x + w, y, r); c.closePath(); }
function disc(c, x, y, r) { c.beginPath(); c.arc(x, y, Math.max(0, r), 0, Math.PI * 2); }
function txt(c, s, x, y, size, weight, color, align = 'center', spacing = 0, font = FONT) {
  c.font = `${weight} ${size}px ${font}`; c.fillStyle = color; c.textBaseline = 'middle';
  if (!spacing) { c.textAlign = align; c.fillText(s, x, y); return; }
  const chars = [...s], w = chars.reduce((a, ch) => a + c.measureText(ch).width + spacing, -spacing);
  let cx = align === 'center' ? x - w / 2 : align === 'right' ? x - w : x; c.textAlign = 'left';
  for (const ch of chars) { c.fillText(ch, cx, y); cx += c.measureText(ch).width + spacing; }
}
// 月牙：大圆减去一个偏移的小圆（用 evenodd 裁剪挖掉）
function crescent(c, x, y, r, color, tilt) {
  const off = r * 0.46, cr = r * 0.90, cx = x + Math.cos(tilt) * off, cy = y + Math.sin(tilt) * off;
  c.save(); c.beginPath(); c.rect(x - r - 2, y - r - 2, r * 2 + 4, r * 2 + 4); c.arc(cx, cy, cr, 0, Math.PI * 2); c.clip('evenodd');
  disc(c, x, y, r); c.fillStyle = color; c.fill(); c.restore();
}
function drawSleep(c, o, amb) {
  const { W, H, u } = L, phase = amb / LOOP * 2 * Math.PI;
  // 天空
  const horizon = H * 0.56 - o.s * H * 0.215;
  let g = c.createLinearGradient(0, 0, 0, horizon);
  [[0, 0x03040F], [0.30, 0x0A0A2C], [0.66, 0x2A1466], [0.90, 0x6A2494], [1, 0x8E3AA6]].forEach(([p, h]) => g.addColorStop(p, rgb(h)));
  c.fillStyle = g; c.fillRect(0, 0, W, H);
  const breathe = 0.5 + 0.5 * Math.sin(phase), gr = W * 0.95, gx = W * 0.62, gy = horizon + W * 0.10;   // 地平线辉光（轻微呼吸）
  g = c.createRadialGradient(gx, gy, 0, gx, gy, gr); g.addColorStop(0, rgb(0xC050C8, 0.30 + 0.08 * breathe)); g.addColorStop(0.5, rgb(0x7A2CA8, 0.10)); g.addColorStop(1, rgb(0x7A2CA8, 0));
  c.fillStyle = g; disc(c, gx, gy, gr); c.fill();
  // 星星
  const sLift = o.s * H * 0.06;
  for (const [sx, sy, sr, k, ph] of STARS) {
    const tw = 0.5 + 0.5 * Math.sin(phase * k + ph), a = (0.18 + 0.72 * tw) * (1 - sy / 0.46 * 0.75), r = sr * u * (0.8 + 0.3 * tw);
    const px = sx * W, py = sy * H - sLift * (0.5 + sr * 0.4);
    c.fillStyle = rgb(0xE6E2FF, a); disc(c, px, py, r); c.fill();
    if (sr > 1.35) { const gg = r * 4, rg = c.createRadialGradient(px, py, 0, px, py, gg); rg.addColorStop(0, rgb(0xBFB4FF, 0.22 * tw)); rg.addColorStop(1, rgb(0xBFB4FF, 0)); c.fillStyle = rg; disc(c, px, py, gg); c.fill(); }
  }
  // 流星
  const q = ((amb % LOOP) - 4.86) / 0.50;
  if (q > 0 && q < 1) {
    const e = 1 - Math.pow(1 - q, 2.2), a = Math.sin(q * Math.PI), hx = lerp(W * 0.86, W * 0.48, e), hy = lerp(H * 0.075, H * 0.215, e), tx = hx + W * 0.20 * a, ty = hy - H * 0.072 * a;
    const lg = c.createLinearGradient(hx, hy, tx, ty); lg.addColorStop(0, rgb(0xFFFFFF, 0.9 * a)); lg.addColorStop(1, rgb(0xB8A8FF, 0));
    c.strokeStyle = lg; c.lineWidth = 1.6 * u; c.lineCap = 'round'; c.beginPath(); c.moveTo(hx, hy); c.lineTo(tx, ty); c.stroke();
    c.fillStyle = rgb(0xFFFFFF, a); disc(c, hx, hy, 1.8 * u); c.fill();
  }
  // 月亮
  const mx = W * 0.385, my = L.top + 66 * u - o.s * H * 0.035 + Math.sin(phase) * 1.5 * u, mr = 17 * u, mg = mr * 5.2, pulse = 0.5 + 0.5 * Math.sin(phase + 1);
  g = c.createRadialGradient(mx, my, mr * 0.4, mx, my, mg); g.addColorStop(0, rgb(0xB9B0FF, 0.26 + 0.06 * pulse)); g.addColorStop(0.5, rgb(0x7A6CE8, 0.07)); g.addColorStop(1, rgb(0x7A6CE8, 0));
  c.fillStyle = g; disc(c, mx, my, mg); c.fill();
  c.fillStyle = rgb(0x8C86D8, 0.14); disc(c, mx, my, mr); c.fill();   // 地照
  crescent(c, mx, my, mr, rgb(0xF1EEFF), -0.55);
  // 云海：分层的正圆穹顶，面板升起时一起上浮
  CLOUDS.forEach(([lcy, top, mid, base, rim, domes], fi) => {
    const cy = lcy * H - o.s * H * (0.200 + 0.014 * fi), sway = Math.sin(phase + fi * 1.3) * (2 + fi * 1.2) * u, minY = cy - 0.03 * H;
    c.fillStyle = rgb(base); c.fillRect(0, minY, W, H - minY + 4);
    for (const [dx, dr, ddy, ph] of domes) {
      const r = dr * W * (1 + 0.012 * Math.sin(phase * 2 + ph)), x = dx * W + sway * Math.cos(ph), y = cy + ddy * H + Math.sin(phase + ph) * (2.5 + fi * 0.9) * u;
      const fg = c.createLinearGradient(x - r * 0.25, y - r, x + r * 0.15, y + r * 0.9); fg.addColorStop(0, rgb(top)); fg.addColorStop(0.42, rgb(mid)); fg.addColorStop(0.82, rgb(base));
      c.fillStyle = fg; disc(c, x, y, r); c.fill();
      const sg = c.createLinearGradient(x, y - r, x, y + r * 0.1); sg.addColorStop(0, rgb(rim, 0.62)); sg.addColorStop(1, rgb(rim, 0));   // 顶缘高光
      c.strokeStyle = sg; c.lineWidth = 1.3 * u; c.stroke();
    }
  });
  g = c.createLinearGradient(0, H * 0.80, 0, H); g.addColorStop(0, rgb(0x0A0E7A, 0)); g.addColorStop(1, rgb(0x0A0E7A, 0.28)); c.fillStyle = g; c.fillRect(0, H * 0.80, W, H * 0.20);
  // 右下的月亮按钮
  {
    const sc = 1 - 0.10 * o.fabPress, sz = L.fabSize * sc, x = L.fabX - sz / 2, y = L.fabY - sz / 2;
    c.save(); c.shadowColor = rgb(0x05063A, 0.55); c.shadowBlur = 14 * u; c.shadowOffsetY = 8 * u; rrect(c, x, y, sz, sz, 17 * u * sc); c.fillStyle = rgb(0x14124A, 0.90); c.fill(); c.restore();
    const fg = c.createLinearGradient(x, y, x + sz, y + sz); fg.addColorStop(0, rgb(0x2A2478, 0.95)); fg.addColorStop(1, rgb(0x100E3C, 0.95));
    rrect(c, x, y, sz, sz, 17 * u * sc); c.fillStyle = fg; c.fill(); c.strokeStyle = rgb(0x9C9CFF, 0.30 + 0.4 * o.fabPress); c.lineWidth = u; c.stroke();
    crescent(c, L.fabX - u, L.fabY + u, 10.5 * u * sc, rgb(0xF1EEFF), -0.55);
    c.fillStyle = rgb(0xF1EEFF, 0.9); disc(c, L.fabX + 9 * u, L.fabY - 8 * u, 1.5 * u * (0.8 + 0.4 * (0.5 + 0.5 * Math.sin(phase * 2)))); c.fill();
    if (o.chipAlpha > 0.01) { rrect(c, x - 4 * u, y - 4 * u, sz + 8 * u, sz + 8 * u, 20 * u); c.strokeStyle = rgb(0xB9B0FF, 0.55 * o.chipAlpha); c.lineWidth = 1.2 * u; c.stroke(); }   // 计时中的外环
    txt(c, '睡眠定时', L.fabX, L.fabY - L.fabSize / 2 - 11 * u, 9 * u, 600, rgb(0xDAD6FF, 0.85), 'center', 1.2 * u);
  }
  // 左上角：律动条 + 声音名 + 右上的「…」
  {
    const x0 = 24 * u, y0 = L.top + 22 * u;
    [0.55, 1.0, 0.7, 0.4].forEach((h, i) => {
      const k = i % 2 === 0 ? 2 : 3, v = 0.35 + 0.65 * (0.5 + 0.5 * Math.sin(phase * k + i * 1.9)) * h, bh = 13 * u * v;
      rrect(c, x0 + i * 4.6 * u, y0 + 13 * u - bh, 2.6 * u, bh, 1.3 * u); c.fillStyle = rgb(0xF1EEFF, 0.92); c.fill();
    });
    txt(c, '夜间白噪音', x0 + 26 * u, y0 + 7 * u, 11 * u, 600, rgb(0xE4E0FF, 0.78), 'left', 1.2 * u);
    const rcx = W - 34 * u, rcy = y0 + 7 * u; disc(c, rcx, rcy, 13 * u); c.strokeStyle = rgb(0xE4E0FF, 0.35); c.lineWidth = u; c.stroke();
    for (let i = -1; i <= 1; i++) { c.fillStyle = rgb(0xE4E0FF, 0.8); disc(c, rcx + i * 4.6 * u, rcy, 1.3 * u); c.fill(); }
    const a = o.chipAlpha;   // 倒计时徽标
    if (a > 0.01) {
      const cy = y0 + 40 * u + (1 - a) * 8 * u, ccx = x0 + 7 * u, cr = 6.5 * u;
      rrect(c, x0 - 8 * u, cy - 13 * u, 82 * u, 26 * u, 13 * u); c.fillStyle = rgb(0x0A0A2C, 0.45 * a); c.fill(); c.strokeStyle = rgb(0xB9B0FF, 0.28 * a); c.lineWidth = u; c.stroke();
      disc(c, ccx, cy, cr); c.strokeStyle = rgb(0xF1EEFF, a); c.lineWidth = 1.3 * u; c.stroke();
      c.beginPath(); c.moveTo(ccx, cy - cr * 0.55); c.lineTo(ccx, cy); c.lineTo(ccx + cr * 0.45, cy + cr * 0.2); c.lineWidth = 1.2 * u; c.lineCap = 'round'; c.lineJoin = 'round'; c.stroke();
      const sec = o.chipSeconds, p2 = n => String(n).padStart(2, '0');
      txt(c, sec >= 3600 ? `${Math.floor(sec / 3600)}:${p2(Math.floor(sec / 60) % 60)}:${p2(sec % 60)}` : `${p2(Math.floor(sec / 60))}:${p2(sec % 60)}`, x0 + 20 * u, cy, 11.5 * u, 600, rgb(0xF1EEFF, a), 'left', 0.8 * u, MONO);
    }
  }
  // 底部面板 + 滚轮
  if (o.s > 0.001) {
    const top = L.sheetTop(o.s);
    g = c.createLinearGradient(0, top - 46 * u, 0, top); g.addColorStop(0, rgb(0x02020A, 0)); g.addColorStop(1, rgb(0x02020A, 0.55 * Math.min(1, o.s * 1.5)));
    c.fillStyle = g; c.fillRect(0, top - 46 * u, W, 46 * u);
    c.fillStyle = rgb(0x050509); c.fillRect(0, top, W, H - top + 60); c.fillStyle = rgb(0x8E7CFF, 0.22); c.fillRect(0, top, W, 1);
    const ca = smooth(0.25, 0.9, o.s), slide = (1 - Math.min(1, o.s)) * 26 * u;
    c.save(); c.globalAlpha = ca;
    txt(c, '定时关闭', W / 2, top + 62 * u + slide, 27 * u, 900, '#fff', 'center', 2 * u);
    txt(c, '时间到了，声音会慢慢淡出', W / 2, top + 89 * u + slide, 11 * u, 500, rgb(0xD8D6E8, 0.85), 'center', 1.2 * u);
    const cy = L.wheelCY(o.s) + slide * 1.4, rowH = L.rowH, barW = W * 0.54, frac = o.w - Math.round(o.w), tick = 1 - Math.min(1, Math.abs(frac) * 2);   // 过格时高亮条轻闪
    rrect(c, (W - barW) / 2, cy - rowH / 2, barW, rowH, 7 * u); c.fillStyle = rgb(0xFFFFFF, 0.085 + 0.035 * tick); c.fill(); c.strokeStyle = rgb(0xA79BFF, 0.10 + 0.10 * tick); c.lineWidth = u; c.stroke();
    const step = 0.33, R = rowH / step, i0 = Math.max(0, Math.floor(o.w) - 4), i1 = Math.min(HI, Math.ceil(o.w) + 4);   // 每格对应圆柱上的角度
    for (let i = i0; i <= i1; i++) {
      const d = i - o.w, th = d * step; if (Math.abs(th) >= 1.5) continue;
      const y = cy + R * Math.sin(th) * 1.06, sy = Math.cos(th), near = clamp01(1 - Math.abs(d)), alpha = Math.pow(Math.max(0, Math.cos(th * 1.06)), 2.4) * lerp(0.62, 1, near), gray = Math.round(lerp(0.5, 1, near) * 255);
      c.save(); c.globalAlpha = ca * alpha; c.translate(W / 2, y); c.scale(lerp(0.90, 1.0, sy) * (1 + 0.06 * near), sy * (1 + 0.06 * near));
      txt(c, OPTS[i][0], 0, 0, 22 * u, 800, `rgb(${gray},${gray},${gray})`, 'center', 0.5 * u); c.restore();
    }
    const r = L.startRect(o.s), by = r.y + slide * 1.8, p = o.startPress, ins = 3 * u * p;   // 开始按钮：按下时被白色填满
    rrect(c, r.x + ins * 2, by + ins, r.w - ins * 4, r.h - ins * 2, r.h / 2); c.fillStyle = rgb(0xFFFFFF, 0.92 * p); c.fill(); c.strokeStyle = rgb(0xFFFFFF, 0.95); c.lineWidth = 1.6 * u; c.stroke();
    const tg = Math.round((1 - p) * 255); txt(c, '开始', r.x + r.w / 2, by + r.h / 2, 14 * u, 700, `rgb(${tg},${tg},${tg})`, 'center', 6 * u);
    c.restore();
  }
  // 点击涟漪
  for (const [x, y, qq] of o.ripples) {
    const e = 1 - Math.pow(1 - clamp01(qq), 3), r = (10 + 30 * e) * u, a = (1 - clamp01(qq)) * 0.55;
    c.fillStyle = rgb(0xFFFFFF, a * 0.35); disc(c, x, y, r); c.fill(); c.strokeStyle = rgb(0xFFFFFF, a); c.lineWidth = 1.2 * u; c.stroke();
  }
}
function sleepFit(W, H) { const k = Math.min((H - 24) / SH, (W * 0.9) / SW, 1); return { k, ox: (W - SW * k) / 2, oy: (H - SH * k) / 2 }; }

// —— 小程序接线 ——
Component({
  properties: { height: { type: Number, value: 640 } },
  data: { h: 640, scr: '' },
  lifetimes: {
    ready() {
      this.E = makeSleep({ onTick: () => wx.vibrateShort({ type: 'light' }), onTap: () => wx.vibrateShort({ type: 'medium' }) });
      this.createSelectorQuery().select('.c-slp').boundingClientRect(r => {
        const H = this.data.height, F = sleepFit(r.width, H);
        this.F = F;
        this.setData({ h: H, scr: `width: ${SW}px; height: ${SH}px; transform: translate(${F.ox}px, ${F.oy}px) scale(${F.k})` }, () => {
          this.measureRect();
          this.createSelectorQuery().select('#sl-cv').fields({ node: true }).exec(res => {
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
    now() { return Date.now() / 1000; },
    loop() {
      if (this.dead) return;
      const t = this.now(), o = this.E.frame(t);
      this.ctx.setTransform(this.dpr, 0, 0, this.dpr, 0, 0);
      drawSleep(this.ctx, o, t - this.E.t0);
      this.canvas.requestAnimationFrame(() => this.loop());
    },
    measureRect() { this.createSelectorQuery().select('.sl-scr').boundingClientRect(r => { if (r) this.rect = r; }).exec(); },
    pt(t) { const r = this.rect || { left: 0, top: 0 }, k = this.F.k; return [(t.clientX - r.left) / k, (t.clientY - r.top) / k]; },
    onStart(e) { this.measureRect(); if (this.ctx) this.E.down(...this.pt(e.touches[0]), this.now()); },
    onMove(e) { if (this.ctx) this.E.move(...this.pt(e.touches[0]), this.now()); },
    onEnd(e) { if (this.ctx) this.E.up(...this.pt(e.changedTouches[0]), this.now()); }
  }
})
