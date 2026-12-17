// 需要基础库 2.9.0 及以上（canvas 2d）
// 例子：草坪上一块粗石头，被凿三下冒火花，「砰」地炸出泡泡和星星，弹出一只刻好的小猫雕像，Q 弹地晃两下；
// 最后一团灰尘把它收回石头，4.5 秒无缝循环。点一下冒星星、再多弹一下；拖动让草坪倾斜。颜色、时序照搬参考实现
const LOOP_T = 4.5, T_ANTIC = 1.50, T_BURST = 1.72, T_SQUAT = 3.72, T_DUST = 3.86, T_SWAP = 4.02;
const PAL = { bg0: '#1B2530', bg1: '#0E1319', card: '#C9EFE2', cardHi: '#E4FAF1', cardLo: '#8CC9B8', grass: '#4DBE38', grassHi: '#63D148', grassLo: '#379F2F',
  hedge: '#2C8E2E', hedgeHi: '#3BA637', stoneHi: '#EEFDFA', stone: '#CDEFEC', stoneMid: '#B4E2DF', stoneSide: '#86C8C6', stoneDeep: '#64A9AC', carve: '#79BDBD', track: '#5FA596', gold: '#FFE27A' };
const rgba = (hex, a) => { const v = parseInt(hex.slice(1), 16); return `rgba(${(v >> 16) & 255},${(v >> 8) & 255},${v & 255},${Math.max(0, Math.min(1, a)).toFixed(4)})`; };
const rnd = (i, salt) => { const x = Math.sin(i * 127.1 + salt * 311.7 + 0.5) * 43758.5453; return x - Math.floor(x); };
const clamp01 = x => Math.min(1, Math.max(0, x));
const smooth = (a, b, x) => { const t = clamp01((x - a) / (b - a)); return t * t * (3 - 2 * t); };
const DEPTH = [0.55, -0.40];   // 斜着往右上的厚度方向
const CHISEL_PTS = [[-13, -86], [15, -55], [-7, -27]], CHISEL_T = [0.50, 0.86, 1.22];
const BLOCK = [[-35, 0], [-37, -38], [-31, -76], [-34, -103], [-21, -118], [7, -122], [27, -113], [31, -84], [36, -52], [33, -20], [35, 0]];
// 小猫尾巴：一段三次曲线描成 12 宽的圆头粗线，这里先算成多边形（和身体同一个绕向，填充时自然合并）
const TAIL = (() => {
  const P = [[24, -7], [50, -4], [56, -30], [46, -46]], N = 24, hw = 6, L = [], R = [];
  const at = t => { const u = 1 - t; return [0, 1].map(k => u * u * u * P[0][k] + 3 * u * u * t * P[1][k] + 3 * u * t * t * P[2][k] + t * t * t * P[3][k]); };
  const dt = t => { const u = 1 - t; return [0, 1].map(k => 3 * u * u * (P[1][k] - P[0][k]) + 6 * u * t * (P[2][k] - P[1][k]) + 3 * t * t * (P[3][k] - P[2][k])); };
  for (let i = 0; i <= N; i++) {
    const t = i / N, p = at(t), d = dt(t), l = Math.hypot(d[0], d[1]) || 1, n = [-d[1] / l, d[0] / l];
    L.push([p[0] + n[0] * hw, p[1] + n[1] * hw]); R.push([p[0] - n[0] * hw, p[1] - n[1] * hw]);
  }
  const cap = (c, from, to) => { const out = [], a0 = Math.atan2(from[1] - c[1], from[0] - c[0]); for (let k = 1; k < 8; k++) { const a = a0 + Math.PI * k / 8 * (to); out.push([c[0] + Math.cos(a) * hw, c[1] + Math.sin(a) * hw]); } return out; };
  const e = at(1), s = at(0);
  // 末端从 L 绕到 R、起点从 R 绕回 L：用叉积判断该往哪边绕
  const sideE = Math.sign((L[N][0] - e[0]) * (R[N][1] - e[1]) - (L[N][1] - e[1]) * (R[N][0] - e[0])) || 1;
  let poly = [...L, ...cap(e, L[N], -sideE), ...R.reverse(), ...cap(s, R[R.length - 1], -sideE)];
  let area = 0; for (let i = 0; i < poly.length; i++) { const a = poly[i], b = poly[(i + 1) % poly.length]; area += a[0] * b[1] - b[0] * a[1]; }
  if (area < 0) poly.reverse();   // 和身体一样按顺时针（屏幕坐标）
  return poly;
})();

// —— 路径 ——
function ell(c, cx, cy, rx, ry) { c.moveTo(cx + rx, cy); c.save(); c.translate(cx, cy); c.scale(rx, ry); c.arc(0, 0, 1, 0, Math.PI * 2, false); c.restore(); }
function poly(c, pts, ox = 0, oy = 0) { c.moveTo(pts[0][0] + ox, pts[0][1] + oy); for (let i = 1; i < pts.length; i++) c.lineTo(pts[i][0] + ox, pts[i][1] + oy); c.closePath(); }
function rrect(c, x, y, w, h, r) { r = Math.min(r, w / 2, h / 2); c.moveTo(x + r, y); c.arcTo(x + w, y, x + w, y + h, r); c.arcTo(x + w, y + h, x, y + h, r); c.arcTo(x, y + h, x, y, r); c.arcTo(x, y, x + w, y, r); c.closePath(); }
function starPath(c, r, pinch = 0.16) {
  const tips = [[0, -r], [r * 0.82, 0], [0, r], [-r * 0.82, 0]];
  c.moveTo(tips[0][0], tips[0][1]);
  for (let i = 1; i <= 4; i++) { const a = tips[i - 1], b = tips[i % 4]; c.quadraticCurveTo((a[0] + b[0]) * pinch, (a[1] + b[1]) * pinch, b[0], b[1]); }
  c.closePath();
}
// 小猫轮廓：身体 + 头 + 两只耳朵 + 尾巴，全部顺时针，填充 / 裁剪时自然合成一块
function catShape(c, ox = 0, oy = 0) {
  c.save(); c.translate(ox, oy);
  c.moveTo(-31, 0); c.bezierCurveTo(-36, -24, -27, -46, -17, -54); c.lineTo(17, -54); c.bezierCurveTo(27, -46, 36, -24, 31, 0); c.closePath();
  ell(c, 0, -72, 38, 29);
  c.moveTo(-36, -78); c.quadraticCurveTo(-37, -104, -30, -121); c.quadraticCurveTo(-20, -116, -5, -97); c.closePath();
  c.moveTo(5, -97); c.quadraticCurveTo(20, -116, 30, -121); c.quadraticCurveTo(37, -104, 36, -78); c.closePath();
  poly(c, TAIL);
  c.restore();
}
function fillCat(c, color, ox = 0, oy = 0) { c.beginPath(); catShape(c, ox, oy); c.fillStyle = color; c.fill(); }
// 石块：多边形外扩 2.5 的圆角（填充 + 5 宽圆角描边）
function fillBlock(c, color, ox = 0, oy = 0) { c.beginPath(); poly(c, BLOCK, ox, oy); c.fillStyle = color; c.fill(); c.lineJoin = 'round'; c.lineWidth = 5; c.strokeStyle = color; c.stroke(); }

function star(c, x, y, r, rot, color) { if (r <= 0.2) return; c.save(); c.translate(x, y); c.rotate(rot); c.beginPath(); starPath(c, r); c.fillStyle = color; c.fill(); c.restore(); }
function glow(c, x, y, r, hex, a) {
  if (r <= 0.5) return;
  const g = c.createRadialGradient(x, y, 0, x, y, r); g.addColorStop(0, rgba(hex, a)); g.addColorStop(1, rgba(hex, 0));
  c.beginPath(); ell(c, x, y, r, r); c.fillStyle = g; c.fill();
}
// 斜投影的盒子：正面、右侧、顶面
function box(c, cx, bottom, w, h, d, shiftD = 0) {
  const ox = shiftD * DEPTH[0], oy = shiftD * DEPTH[1];
  const x0 = cx - w / 2 + ox, x1 = cx + w / 2 + ox, y1 = bottom + oy, y0 = y1 - h, dx = d * DEPTH[0], dy = d * DEPTH[1];
  c.beginPath(); poly(c, [[x1, y0], [x1 + dx, y0 + dy], [x1 + dx, y1 + dy], [x1, y1]]); c.fillStyle = PAL.stoneSide; c.fill();
  c.beginPath(); poly(c, [[x0, y0], [x0 + dx, y0 + dy], [x1 + dx, y0 + dy], [x1, y0]]); c.fillStyle = PAL.stoneHi; c.fill();
  c.fillStyle = PAL.stone; c.fillRect(x0, y0, w, h);
  c.fillStyle = PAL.stoneMid; c.fillRect(x0, y1 - 3, w, 3);
}
// 挤出厚度：往右上一层层叠，再盖亮面、内侧压一层本色当倒角
function extrude(c, fill, shape, depth) {
  const n = Math.floor(depth * 2);
  for (let i = n; i >= 1; i--) { const k = i / 2; fill(c, i > n - 2 ? PAL.stoneDeep : PAL.stoneSide, k * DEPTH[0], k * DEPTH[1]); }
  fill(c, PAL.stoneHi);
  c.save(); c.beginPath(); shape(c); c.clip(); fill(c, PAL.stone, 2.2, 2.4); c.restore();
}

function drawBlock(c, rawT) {
  const t = rawT >= T_SWAP ? rawT - LOOP_T : rawT;
  extrude(c, fillBlock, cc => poly(cc, BLOCK), 16);
  c.save(); c.beginPath(); poly(c, BLOCK); c.clip();
  const F = (pts, col) => { c.beginPath(); poly(c, pts); c.fillStyle = col; c.fill(); };
  F([[-40, -125], [12, -125], [-4, -92], [-40, -70]], rgba(PAL.stoneHi, 0.75));
  F([[40, -60], [8, -34], [14, 4], [40, 4]], PAL.stoneMid);
  F([[-40, -30], [-16, -18], [-22, 4], [-40, 4]], rgba(PAL.stoneMid, 0.7));
  for (const [x, y, r] of [[14, -96, 3.2], [-20, -52, 2.4], [20, -14, 2.0], [-6, -108, 1.8]]) { c.beginPath(); ell(c, x, y, r, r * 0.7); c.fillStyle = rgba(PAL.carve, 0.8); c.fill(); }
  // 每凿一下，裂纹从落点长出来
  c.lineCap = 'round'; c.lineJoin = 'round';
  CHISEL_T.forEach((ct, i) => {
    const d = t - ct; if (d < 0) return;
    const g = 1 - Math.exp(-14 * d), o = CHISEL_PTS[i];
    const crack = (ox, oy) => {
      c.beginPath();
      for (let b = 0; b < 3; b++) {
        let ang = b / 3 * 2 * Math.PI + rnd(i, 30 + b) * 1.2, q = [o[0], o[1]];
        c.moveTo(q[0] + ox, q[1] + oy);
        for (let s = 0; s < 3; s++) { ang += (rnd(i * 3 + b, 40 + s) - 0.5) * 1.3; const len = (9 + 9 * rnd(i * 3 + b, 50 + s)) * g; q = [q[0] + Math.cos(ang) * len, q[1] + Math.sin(ang) * len]; c.lineTo(q[0] + ox, q[1] + oy); }
      }
    };
    crack(0.9, 0.9); c.strokeStyle = PAL.stoneHi; c.lineWidth = 1.4; c.stroke();
    crack(0, 0); c.strokeStyle = PAL.stoneDeep; c.lineWidth = 1.7; c.stroke();
    c.beginPath(); ell(c, o[0], o[1], 4.5 * g, 4.5 * g); c.fillStyle = PAL.carve; c.fill();
  });
  c.restore();
  // 快炸开前整块发白
  const a = smooth(T_ANTIC, T_BURST, t);
  if (a > 0) fillBlock(c, `rgba(255,255,255,${(0.85 * a * a).toFixed(4)})`);
}

function drawCat(c, t, tb) {
  extrude(c, fillCat, catShape, 14);
  c.save(); c.beginPath(); catShape(c); c.clip();
  c.beginPath(); poly(c, [[44, -70], [10, -40], [22, 6], [60, 6]]); c.fillStyle = rgba(PAL.stoneMid, 0.8); c.fill();
  c.beginPath(); ell(c, -14, -86, 20, 13); c.fillStyle = rgba(PAL.stoneHi, 0.55); c.fill();
  // 刻出来的五官：眯眼、胡子、嘴、爪子
  const carve = (ox, oy) => {
    c.beginPath();
    for (const s of [-1, 1]) {
      c.moveTo(s * 22 + ox, -68 + oy); c.quadraticCurveTo(s * 15.5 + ox, -79 + oy, s * 9 + ox, -68 + oy);
      c.moveTo(s * 25 + ox, -60 + oy); c.lineTo(s * 33 + ox, -62 + oy);
      c.moveTo(s * 25 + ox, -55 + oy); c.lineTo(s * 32 + ox, -53 + oy);
      c.moveTo(0 + ox, -58 + oy); c.quadraticCurveTo(s * 4 + ox, -51 + oy, s * 8 + ox, -56 + oy);
      c.moveTo(s * 9 + ox, -1 + oy); c.quadraticCurveTo(s * 3.5 + ox, -9 + oy, s * 9 + ox, -15 + oy);
    }
  };
  c.lineWidth = 3.2; c.lineCap = 'round'; c.lineJoin = 'round';
  carve(1, 1.1); c.strokeStyle = PAL.stoneHi; c.stroke();
  carve(0, 0); c.strokeStyle = PAL.stoneDeep; c.stroke();
  const solid = (ox, oy, col) => {
    c.beginPath();
    poly(c, [[-4, -63], [4, -63], [0, -58.5]], ox, oy);
    for (const s of [-1, 1]) poly(c, [[s * 30, -90], [s * 28, -111], [s * 15, -98]], ox, oy);
    c.save(); c.translate(ox, -30 + oy); starPath(c, 9.5, 0.22); c.restore();
    c.fillStyle = col; c.fill();
  };
  solid(1, 1.1, PAL.stoneHi); solid(0, 0, PAL.carve);
  // 一道反光扫过
  const sw = (t - 2.55) / 0.6;
  if (sw > 0 && sw < 1) {
    const x = -90 + 180 * (sw * sw * (3 - 2 * sw));
    c.beginPath(); poly(c, [[x, 10], [x + 22, 10], [x + 62, -130], [x + 40, -130]]); c.fillStyle = `rgba(255,255,255,${(0.5 * Math.sin(Math.PI * sw)).toFixed(4)})`; c.fill();
    c.beginPath(); poly(c, [[x + 30, 10], [x + 36, 10], [x + 76, -130], [x + 70, -130]]); c.fillStyle = `rgba(255,255,255,${(0.35 * Math.sin(Math.PI * sw)).toFixed(4)})`; c.fill();
  }
  c.restore();
  // 胸口的星星闪一下
  const gd = t - 3.05;
  if (gd > 0 && gd < 0.5) { const k = Math.sin(Math.PI * gd / 0.5); glow(c, 0, -30, 18 * k, '#FFFFFF', 0.6 * k); star(c, 0, -30, 13 * k, gd * 2, '#FFFFFF'); }
  // 刚炸出来时整只是白的，慢慢褪掉
  const fl = Math.exp(-6.5 * tb);
  if (fl > 0.01) fillCat(c, `rgba(255,255,255,${Math.min(1, fl * 1.1).toFixed(4)})`);
}

function drawCard(c, t, tb, burstK) {
  // 地上的影子
  const fs = c.createRadialGradient(0, 125, 0, 0, 125, 120); fs.addColorStop(0, 'rgba(0,0,0,0.45)'); fs.addColorStop(1, 'rgba(0,0,0,0)');
  c.beginPath(); ell(c, 0, 125, 120, 17); c.fillStyle = fs; c.fill();
  const R = [-122, -138, 244, 248];
  c.beginPath(); rrect(c, R[0], R[1] + 9, R[2], R[3], 22); c.fillStyle = PAL.cardLo; c.fill();
  c.beginPath(); rrect(c, R[0], R[1], R[2], R[3], 22); c.fillStyle = PAL.cardHi; c.fill();
  c.beginPath(); rrect(c, R[0] + 2.5, R[1] + 4, R[2] - 5, R[3] - 5, 20); c.fillStyle = PAL.card; c.fill();
  // 草坪
  const LR = [-110, -126, 220, 190];
  c.beginPath(); rrect(c, LR[0], LR[1] + 2.5, LR[2], LR[3], 13); c.fillStyle = PAL.cardLo; c.fill();
  c.beginPath(); rrect(c, LR[0], LR[1], LR[2], LR[3], 13); c.fillStyle = PAL.grass; c.fill();
  c.save(); c.beginPath(); rrect(c, LR[0], LR[1], LR[2], LR[3], 13); c.clip();
  c.fillStyle = rgba(PAL.grassHi, 0.55);   // 割草条纹
  for (let k = -3; k < 6; k++) { const x = k * 52; c.beginPath(); poly(c, [[x, 70], [x + 26, 70], [x + 96, -130], [x + 70, -130]]); c.fill(); }
  const hedge = oy => { c.beginPath(); c.rect(-112, -130 + oy, 224, 30); for (let i = 0; i < 12; i++) { const x = -104 + i * 19, r = 10.5 + 2 * rnd(i, 60); ell(c, x, -103 + 0.1 * r + oy, r, 0.8 * r); } };
  hedge(5); c.fillStyle = PAL.grassLo; c.fill();
  hedge(0); c.fillStyle = PAL.hedge; c.fill();
  c.fillStyle = PAL.hedgeHi;
  for (let i = 0; i < 12; i++) { c.beginPath(); ell(c, -104 + i * 19 - 2, -117 + 6 * rnd(i, 61), 5, 3); c.fill(); }
  // 草丛和小雏菊：跟着爆炸抖一抖
  const tufts = [[-84, 40], [-70, -40], [82, 46], [74, -30], [-40, 54], [50, 8], [-90, -4]];
  tufts.forEach(([x, y], i) => {
    c.save(); c.translate(x, y);
    c.rotate(Math.sin(t / LOOP_T * 2 * Math.PI * 2 + i * 1.7) * 0.06 + burstK * 0.5 * (i % 2 === 0 ? 1 : -1));
    c.scale(1, 1 + burstK * 0.35);
    c.beginPath();
    for (let b = -1; b <= 1; b++) { const bx = b * 4; c.moveTo(bx - 2, 0); c.quadraticCurveTo(bx - 1, -6, bx * 2.1, -9 - (b === 0 ? 3 : 0)); c.quadraticCurveTo(bx + 2, -5, bx + 2, 0); }
    c.fillStyle = i % 2 === 0 ? PAL.grassLo : PAL.hedge; c.fill();
    if (i % 3 === 1) {
      c.fillStyle = '#FFFFFF';
      for (let p = 0; p < 5; p++) { const a = p / 5 * 2 * Math.PI; c.beginPath(); ell(c, 8 + Math.cos(a) * 2.6, -4 + Math.sin(a) * 2.6, 1.8, 1.8); c.fill(); }
      c.beginPath(); ell(c, 8, -4, 1.4, 1.4); c.fillStyle = PAL.gold; c.fill();
    }
    c.restore();
  });
  c.restore();
  // 卡片下沿的进度条：炸开时往前冲一截，灰尘收回时退回去
  const T = [-86, 78, 172, 15];
  c.beginPath(); rrect(c, T[0], T[1] + 1.5, T[2], T[3], 7.5); c.fillStyle = PAL.cardHi; c.fill();
  c.beginPath(); rrect(c, T[0], T[1], T[2], T[3], 7.5); c.fillStyle = PAL.track; c.fill();
  let frac = 0.34;
  if (tb >= 0) { const up = 1 - Math.exp(-7 * tb) * Math.cos(13 * tb), down = smooth(T_DUST + 0.05, T_DUST + 0.45, t); frac = 0.34 + 0.50 * up * (1 - down); }
  const fw = Math.max(15, T[2] * frac);
  c.beginPath(); rrect(c, T[0], T[1], fw, T[3], 7.5); c.fillStyle = PAL.grassHi; c.fill();
  c.beginPath(); rrect(c, T[0] + 6, T[1] + 3, Math.max(2, fw - 12), 3.4, 1.7); c.fillStyle = 'rgba(255,255,255,0.45)'; c.fill();
  if (tb >= 0 && tb < 0.7) star(c, T[0] + fw - 2, T[1] + T[3] / 2, 9 * Math.sin(Math.PI * tb / 0.7), tb * 3, '#FFFFFF');
}

// 画一整帧：W、H 是逻辑尺寸，now 是从开始算的秒数，pokes 是用户点过的 [{time, x, y}]（场景坐标）
function drawChisel(c, W, H, now, pokes) {
  const t = now % LOOP_T, s = Math.min(W, H) / 330;
  const bg = c.createRadialGradient(W / 2, H / 2 - 20 * s, 0, W / 2, H / 2 - 20 * s, 300 * s); bg.addColorStop(0, PAL.bg0); bg.addColorStop(1, PAL.bg1);
  c.fillStyle = bg; c.fillRect(0, 0, W, H);
  c.save();
  c.translate(W / 2, H / 2 + 12 * s); c.scale(s, s);
  const tb = t - T_BURST, isCat = t >= T_BURST && t < T_SWAP;
  const burstK = tb >= 0 ? Math.exp(-6.5 * tb) * Math.sin(21 * tb) : 0;
  let pokeSq = 0;   // 用户点过：再多弹一下
  for (const p of pokes) { const d = now - p.time; if (d >= 0 && d < 2) pokeSq += 0.26 * Math.exp(-5.5 * d) * Math.sin(19 * d); }

  // 爆开时背后的光芒
  if (tb >= 0 && tb < 0.8) {
    c.save(); c.translate(0, -40); c.rotate(tb * 0.9);
    const a = (1 - smooth(0.05, 0.75, tb)) * 0.20, len = 120 + 110 * (1 - Math.exp(-6 * tb));
    c.beginPath();
    for (let i = 0; i < 12; i++) { const ang = i / 12 * 2 * Math.PI, w = 0.085; c.moveTo(0, 0); c.lineTo(Math.cos(ang - w) * len, Math.sin(ang - w) * len); c.lineTo(Math.cos(ang + w) * len, Math.sin(ang + w) * len); c.closePath(); }
    const g = c.createRadialGradient(0, 0, 30, 0, 0, len); g.addColorStop(0, `rgba(255,255,255,${Math.min(1, a * 1.6).toFixed(4)})`); g.addColorStop(1, 'rgba(191,246,230,0)');
    c.fillStyle = g; c.fill(); c.restore();
  }
  // 慢慢往上飘的光点
  for (let i = 0; i < 14; i++) {
    const ph = (t / LOOP_T + rnd(i, 70)) % 1;
    const x = (rnd(i, 71) - 0.5) * 320 + Math.sin((ph + rnd(i, 72)) * 2 * Math.PI) * 8, y = 170 - ph * 340, r = 1.2 + 1.8 * rnd(i, 73);
    c.beginPath(); ell(c, x, y, r, r); c.fillStyle = rgba('#BFF6E6', Math.sin(Math.PI * ph) * (0.18 + 0.22 * rnd(i, 74))); c.fill();
  }
  // 草坪卡片（爆炸时压一下）
  c.save();
  const bump = 1 + 0.035 * burstK - pokeSq * 0.05;
  c.translate(0, 118); c.scale(bump, 2 - bump); c.translate(0, -118);
  drawCard(c, t, tb, burstK + pokeSq);
  c.restore();

  // 雕像的挤压、弹跳、晃动
  const ground = 34;
  let sy = 1, rot = 0, hop = 0, jx = 0;
  if (isCat) {
    sy = 1 - 0.42 * Math.exp(-5.0 * tb) * Math.cos(15.5 * tb);
    hop = -18 * Math.sin(Math.PI * clamp01(tb / 0.36));
    rot = 0.05 * Math.exp(-5 * tb) * Math.sin(13 * tb);
    const a = (t - T_SQUAT) / (T_SWAP - T_SQUAT); if (a > 0) sy -= 0.26 * a * a;
    const env = smooth(2.3, 2.7, t) * (1 - smooth(3.4, 3.72, t));   // 停住时轻轻呼吸
    sy += 0.016 * env * Math.sin((t - 2.3) * 2 * Math.PI / 0.7);
  } else {
    const tt = t >= T_SWAP ? t - LOOP_T : t;   // 新石块算下一轮的
    CHISEL_T.forEach((ct, i) => { const d = tt - ct; if (d >= 0) { sy -= 0.075 * Math.exp(-9 * d) * Math.cos(34 * d); rot += (i % 2 === 0 ? 1 : -1) * 0.055 * Math.exp(-8 * d) * Math.sin(38 * d); } });
    const a = smooth(T_ANTIC, T_BURST, tt); sy -= 0.22 * a * a; jx = Math.sin(t * 95) * 1.3 * a;
    const d = t - T_SWAP; if (d >= 0) sy -= 0.24 * Math.exp(-11 * d) * Math.cos(24 * d);
  }
  sy -= pokeSq;
  const sx = 1 + (1 - sy) * 0.55;
  { const k = 1 + hop / 60, w = 66 * sx * k; c.beginPath(); ell(c, 6 - w + w + 5, ground + 3, w + 5, 12); c.fillStyle = 'rgba(30,107,34,0.38)'; c.fill(); }
  // 底座
  const pedSq = 1 - (1 - sy) * 0.18;
  c.save(); c.translate(0, ground + 6); c.scale(2 - pedSq, pedSq);
  box(c, -8, 0, 104, 13, 30); box(c, -6, -13 - 1.6, 80, 11, 22, 4);
  c.restore();
  const pedTop = ground + 6 + (-24 - 3.2 - 4) * pedSq;
  c.save(); c.translate(-2 + jx, pedTop + hop); c.rotate(rot); c.scale(sx, sy);
  if (isCat) drawCat(c, t, tb); else drawBlock(c, t);
  c.restore();

  // 凿子落下：火花 + 碎石
  if (t < T_BURST) CHISEL_T.forEach((ct, i) => {
    const d = t - ct; if (d < 0 || d >= 0.7) return;
    const o = [-2 + CHISEL_PTS[i][0], pedTop + CHISEL_PTS[i][1]];
    for (let j = 0; j < 6; j++) {
      const ang = -Math.PI / 2 + (rnd(j, i * 7 + 1) - 0.5) * 2.6, sp = 55 + 60 * rnd(j, i * 7 + 2);
      const r = (2.2 + 2.6 * rnd(j, i * 7 + 3)) * (1 - smooth(0.3, 0.62, d));
      c.save(); c.translate(o[0] + Math.cos(ang) * sp * d, o[1] + Math.sin(ang) * sp * d + 260 * d * d); c.rotate(d * 9 * (rnd(j, 5) - 0.5) * 4);
      c.beginPath(); rrect(c, -r, -r * 0.7, 2 * r, 1.4 * r, 0.8); c.fillStyle = j % 2 === 0 ? PAL.stoneHi : PAL.stoneSide; c.fill(); c.restore();
    }
    const k = Math.sin(Math.PI * clamp01(d / 0.42)), pop = k * (1 + 0.25 * Math.exp(-12 * d));
    glow(c, o[0], o[1], 26 * pop, '#FFFFFF', 0.55 * k);
    star(c, o[0], o[1], 15 * pop, d * 2.2, '#FFFFFF');
    star(c, o[0] + 14, o[1] - 12, 6 * Math.sin(Math.PI * clamp01((d - 0.06) / 0.36)), -d * 3, PAL.gold);
    star(c, o[0] - 13, o[1] + 9, 4.5 * Math.sin(Math.PI * clamp01((d - 0.12) / 0.3)), d * 3, '#FFFFFF');
  });
  // 炸开：冲击环 + 泡泡和星星
  if (tb >= 0 && tb < 1.5) {
    const o = [-2, pedTop - 62];
    const rr = 28 + 95 * (1 - Math.exp(-7 * tb)), ra = 1 - smooth(0, 0.45, tb);
    if (ra > 0.01) { c.beginPath(); ell(c, o[0], o[1], rr, rr); c.strokeStyle = `rgba(255,255,255,${(0.75 * ra).toFixed(4)})`; c.lineWidth = 1 + 7 * ra; c.stroke(); }
    for (let i = 0; i < 30; i++) {
      const ang = i / 30 * 2 * Math.PI + (rnd(i, 1) - 0.5) * 0.5, reach = 52 + 72 * rnd(i, 2), life = 0.7 + 0.6 * rnd(i, 3), e = 1 - Math.exp(-4.6 * tb);
      const x = o[0] + Math.cos(ang) * reach * e * 1.05, y = o[1] + Math.sin(ang) * reach * e * 0.95 - 16 * e + 46 * tb * tb;
      const r = (2.5 + 7.5 * Math.pow(rnd(i, 4), 1.6)) * smooth(0, 0.07, tb) * (1 - smooth(life * 0.45, life, tb));
      if (r <= 0.15) continue;
      if (i % 5 === 0) star(c, x, y, r * 1.9, tb * 3 + i, PAL.gold);
      else { c.beginPath(); ell(c, x, y, r, r); c.fillStyle = i % 7 === 3 ? '#FFF4BF' : (i % 4 === 1 ? '#DDF8F3' : '#FFFFFF'); c.fill(); }
    }
  }
  // 停住时身边一闪一闪
  if (isCat) for (const [ts, x, y, r] of [[2.25, -52, -92, 9], [2.55, 50, -70, 7], [2.95, 40, -112, 10], [3.25, -46, -40, 6], [3.45, -30, -118, 7]]) {
    const d = t - ts; if (d < 0 || d >= 0.55) continue;
    const k = Math.sin(Math.PI * d / 0.55);
    glow(c, x, y, r * 1.8 * k, '#FFFFFF', 0.35 * k); star(c, x, y, r * k, d * 2.5, (ts % 0.5) < 0.26 ? '#FFFFFF' : PAL.gold);
  }
  // 一团灰尘把小猫收回石头
  const dd = t - T_DUST;
  if (dd >= 0 && dd < 0.5) {
    const o = [-2, pedTop];
    for (let i = 0; i < 11; i++) {
      const col = i % 3 - 1, row = Math.floor(i / 3), k = Math.sin(Math.PI * clamp01((dd - 0.02 * rnd(i, 9)) / 0.44)), late = smooth(0.2, 0.5, dd);
      const spread = 1 + 0.35 * smooth(0, 0.2, dd) + 0.75 * late;
      const x = o[0] + 4 + (col * 27 + (rnd(i, 10) - 0.5) * 10) * spread, y = o[1] - 58 + (42 - row * 36 + (rnd(i, 11) - 0.5) * 8) * (0.9 + 0.3 * spread) - 14 * late;
      const r = (28 + 7 * rnd(i, 12)) * Math.pow(k, 0.7) * (1 - 0.35 * late);
      if (r <= 0.2) continue;
      c.beginPath(); ell(c, x, y, r, r); c.fillStyle = i % 4 === 0 ? '#D3F0EC' : (i % 4 === 2 ? '#E9F9F6' : '#FFFFFF'); c.fill();
    }
    for (let i = 0; i < 4; i++) {
      const k = Math.sin(Math.PI * clamp01((dd - 0.05) / 0.4)), ang = i / 4 * 2 * Math.PI + 0.6;
      star(c, o[0] + Math.cos(ang) * 62 * (0.6 + dd), o[1] - 60 + Math.sin(ang) * 66 * (0.6 + dd), 6 * k, dd * 4, i % 2 === 0 ? PAL.gold : '#FFFFFF');
    }
  }
  // 用户点的地方冒星星
  pokes.forEach((p, pi) => {
    const d = now - p.time; if (d < 0 || d >= 1) return;
    const k = Math.sin(Math.PI * clamp01(d / 0.4));
    glow(c, p.x, p.y, 30 * k, '#FFFFFF', 0.5 * k); star(c, p.x, p.y, 16 * k, d * 3, '#FFFFFF');
    for (let i = 0; i < 10; i++) {
      const ang = i / 10 * 2 * Math.PI + rnd(i, pi + 20), e = 1 - Math.exp(-5 * d), reach = 34 + 30 * rnd(i, pi + 21), r = (2 + 4 * rnd(i, pi + 22)) * (1 - smooth(0.3, 0.9, d));
      const qx = p.x + Math.cos(ang) * reach * e, qy = p.y + Math.sin(ang) * reach * e + 50 * d * d;
      if (i % 3 === 0) star(c, qx, qy, r * 1.8, d * 4, PAL.gold); else if (r > 0) { c.beginPath(); ell(c, qx, qy, r, r); c.fillStyle = '#FFFFFF'; c.fill(); }
    }
  });
  c.restore();
}

// 交互状态：点过的位置、拖动倾斜（松手用弹簧 0.5 / 0.45 弹回）
function makeChisel() {
  const clock = () => Date.now() / 1000, t0 = clock();
  const M = { pokes: [], tilt: [0, 0], vel: [0, 0], drag: null, last: t0 };
  M.now = () => clock() - t0;
  const K = (2 * Math.PI / 0.5) ** 2, D = 4 * Math.PI * 0.45 / 0.5;
  M.step = () => {
    const n = clock(), dt = Math.min(0.05, Math.max(0, n - M.last)); M.last = n;
    if (M.drag) return;
    const h = dt / 4;
    for (let k = 0; k < 4; k++) for (let a = 0; a < 2; a++) { M.vel[a] += (-K * M.tilt[a] - D * M.vel[a]) * h; M.tilt[a] += M.vel[a] * h; }
  };
  M.down = (x, y) => { M.drag = [x, y]; M.vel = [0, 0]; };
  M.move = (x, y) => { if (M.drag) M.tilt = [Math.max(-160, Math.min(160, x - M.drag[0])), Math.max(-160, Math.min(160, y - M.drag[1]))]; };
  // 松手：位移不到 12 算点了一下，返回 true
  M.up = (x, y, W, H) => {
    if (!M.drag) return false;
    const moved = Math.abs(x - M.drag[0]) + Math.abs(y - M.drag[1]); M.drag = null;
    if (moved >= 12) return false;
    const s = Math.min(W, H) / 330;
    M.pokes.push({ time: M.now(), x: (x - W / 2) / s, y: (y - H / 2) / s - 12 });
    if (M.pokes.length > 6) M.pokes.splice(0, M.pokes.length - 6);
    return true;
  };
  // 整块画布的倾斜：绕竖轴 tilt.x × 0.09°、绕横轴 −tilt.y × 0.09°
  M.tiltCss = (W, H) => `transform:perspective(${(Math.max(W, H) / 0.6).toFixed(0)}px) rotateY(${(M.tilt[0] * 0.09).toFixed(3)}deg) rotateX(${(-M.tilt[1] * 0.09).toFixed(3)}deg)`;
  return M;
}

// —— 小程序接线 ——
Component({
  properties: { height: { type: Number, value: 420 } },
  data: { h: 420, tilt: '' },
  lifetimes: {
    ready() {
      this.M = makeChisel();
      this.setData({ h: this.data.height });
      this.createSelectorQuery().select('#ch-cv').fields({ node: true, size: true }).exec(res => {
        const r = res[0]; if (!r || !r.node) return;
        const info = wx.getWindowInfo ? wx.getWindowInfo() : wx.getSystemInfoSync();
        this.dpr = Math.min(2, info.pixelRatio || 2); this.W = r.width; this.H = r.height;
        this.canvas = r.node; this.canvas.width = Math.round(this.W * this.dpr); this.canvas.height = Math.round(this.H * this.dpr);
        this.ctx = this.canvas.getContext('2d');
        this.measureRect();
        this.loop();
      });
    },
    detached() { this.dead = true; }
  },
  methods: {
    loop() {
      if (this.dead) return;
      this.M.step();
      this.ctx.setTransform(this.dpr, 0, 0, this.dpr, 0, 0);
      drawChisel(this.ctx, this.W, this.H, this.M.now(), this.M.pokes);
      const css = this.M.tiltCss(this.W, this.H);
      if (css !== this.data.tilt) this.setData({ tilt: css });
      this.canvas.requestAnimationFrame(() => this.loop());
    },
    // 触摸点换算成画面里的坐标：减去画面在页面上的位置
    measureRect() { this.createSelectorQuery().select('.c-ch').boundingClientRect(r => { if (r) this.rect = r; }).exec(); },
    pt(t) { const r = this.rect || { left: 0, top: 0 }; return [t.clientX - r.left, t.clientY - r.top]; },
    // 点一下冒星星；按住拖动让画面倾斜，松手弹回
    onStart(e) { this.measureRect(); if (this.M) this.M.down(...this.pt(e.touches[0])); },
    onMove(e) { if (this.M) this.M.move(...this.pt(e.touches[0])); },
    onEnd(e) { if (this.M && this.M.up(...this.pt(e.changedTouches[0]), this.W, this.H)) wx.vibrateShort({ type: 'light' }); },
    onCancel() { this.M.up(1e9, 1e9, this.W, this.H); }
  }
})
