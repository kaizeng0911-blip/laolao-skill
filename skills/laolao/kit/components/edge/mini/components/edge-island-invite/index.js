// 需要基础库 2.9.0 及以上（canvas 2d）
// 例子：项目页里「邀请协作者」。点按钮，黑色灵动条贴着右边缘液态滑出；手指沿着条上下滑，头像磁吸放大、条体被手指「吸」得鼓出；
// 松手，条体向左膨胀成深色名单 → 弹窗确认 → 整体收回右边缘。5.5 秒一轮；从右边缘按住也能直接拉出来选人
// 弹簧、形状、时序都照搬参考实现，文字换成中文
const FONT = '"SF Pro Rounded","PingFang SC","Noto Sans SC",system-ui,sans-serif';
const clamp = (v, a, b) => Math.min(Math.max(v, a), b), lerp = (a, b, t) => a + (b - a) * t;
const smooth = t => { const x = clamp(t, 0, 1); return x * x * (3 - 2 * x); };
const rgb = (r, g, b, a = 1) => `rgba(${Math.round(r * 255)},${Math.round(g * 255)},${Math.round(b * 255)},${clamp(a, 0, 1).toFixed(4)})`;
const PEOPLE = [
  { name: '陈晨', status: 0, bg1: [0.99, 0.78, 0.45], bg2: [0.96, 0.45, 0.35], skin: [0.98, 0.84, 0.72], hair: [0.16, 0.12, 0.12], shirt: [0.2, 0.25, 0.4] },
  { name: '金素妍', status: 0, bg1: [0.98, 0.62, 0.75], bg2: [0.72, 0.36, 0.86], skin: [0.99, 0.88, 0.80], hair: [0.35, 0.16, 0.12], shirt: [1, 1, 1] },
  { name: '马骁', status: 1, bg1: [0.45, 0.86, 0.80], bg2: [0.16, 0.55, 0.75], skin: [0.80, 0.60, 0.46], hair: [0.10, 0.08, 0.08], shirt: [0.95, 0.95, 0.9] },
  { name: '王艾玛', status: 0, bg1: [1.0, 0.86, 0.5], bg2: [0.98, 0.6, 0.3], skin: [0.99, 0.86, 0.76], hair: [0.85, 0.6, 0.25], shirt: [0.85, 0.25, 0.35] },
  { name: '李杰', status: 0, bg1: [0.62, 0.70, 1.0], bg2: [0.36, 0.36, 0.9], skin: [0.93, 0.76, 0.62], hair: [0.2, 0.14, 0.1], shirt: [0.12, 0.14, 0.2] },
  { name: '欧丽薇', status: 2, bg1: [0.75, 0.92, 0.55], bg2: [0.25, 0.7, 0.45], skin: [0.72, 0.52, 0.4], hair: [0.12, 0.08, 0.07], shirt: [1.0, 0.9, 0.6] },
  { name: '朴大卫', status: 0, bg1: [0.7, 0.75, 0.82], bg2: [0.36, 0.42, 0.52], skin: [0.97, 0.82, 0.7], hair: [0.25, 0.2, 0.18], shirt: [0.25, 0.5, 0.9] },
  { name: '苏菲', status: 1, bg1: [1.0, 0.7, 0.62], bg2: [0.9, 0.32, 0.5], skin: [1.0, 0.9, 0.84], hair: [0.7, 0.3, 0.16], shirt: [0.3, 0.2, 0.45] },
];
const STATUS = ['在线', '离开', '离线'], STATUS_DOT = [[0.3, 0.85, 0.45], [1, 0.75, 0.25], [0.56, 0.56, 0.58]];
const ISLAND_N = 5, SPACING = 52, AVATAR_R = 19, BASE_DEPTH = 66, PERIOD = 5.5, LEAD = 1.0, TOP = 66;
const ROW_H = 58, ROW_GAP = 10, PAD_X = 26;

// 贴边灵动条的轮廓：贴边处一段凹圆角融入屏幕边缘，再接一段凸圆角转入平直条身；手指附近鼓出
function islandBase(g, e) {
  if (e <= 0 || g.depth <= 0) return 0;
  const rc = Math.min(g.depth * 0.4, 26), rv = Math.min(g.depth * 0.6, 40);
  if (e < rc) return rc - Math.sqrt(rc * rc - e * e);
  if (e < rc + rv) { const q = rv - (e - rc); return g.depth - rv + Math.sqrt(Math.max(0, rv * rv - q * q)); }
  return g.depth;
}
function profile(g, y) {
  const b = islandBase(g, g.halfH - Math.abs(y - g.centerY));
  if (b <= 0) return 0;
  const dy = y - g.fy;
  return b + g.bulge * Math.exp(-dy * dy / (2 * 50 * 50)) * (b / Math.max(g.depth, 1));
}

function makeEdge({ onHaptic } = {}) {
  const S = (k, c) => ({ x: 0, v: 0, target: 0, k, c });
  const M = {
    W: 390, H: 760, btn: S(260, 21), isl: S(290, 17), mag: S(320, 26), sheet: S(170, 22), alert: S(380, 26), fAlpha: S(500, 42), fPress: S(600, 36), selGlow: S(300, 30),
    finger: [0, 0], fy: 0, fx: 0, centerY: 0, sel: 2, ripples: [], clock: 0, wasPressed: false,
    interactive: false, touching: false, lastTouch: 0, alertAt: null, touchStart: [0, 0], grabbed: false, last: null, autoStart: null,
  };
  const springs = () => [M.btn, M.isl, M.mag, M.sheet, M.alert, M.fAlpha, M.fPress, M.selGlow];
  const buzz = k => onHaptic && onHaptic(k);
  M.defaultCenterY = () => M.H * 0.56;
  M.buttonCenter = () => [M.W / 2, TOP + 44 + 20 + 16 + 174 + 22];
  M.alertCenter = () => [M.W / 2, M.H * 0.5];
  M.okCenter = () => [M.W / 2, M.alertCenter()[1] + 78 - 16 - 20];
  M.listTop = () => TOP + 62;
  M.rowMidY = i => M.listTop() + i * (ROW_H + ROW_GAP) + ROW_H / 2;
  M.addRipple = p => M.ripples.push({ p: [p[0], p[1]], t: M.clock });
  M.avatarBaseY = i => M.centerY + (i - (ISLAND_N - 1) / 2) * SPACING;
  M.nearest = y => clamp(Math.round((y - M.centerY) / SPACING + (ISLAND_N - 1) / 2), 0, ISLAND_N - 1);
  M.sheetE = () => Math.max(0, M.sheet.x);
  M.magV = () => clamp(M.mag.x, 0, 1.2);
  M.geo = () => {
    const sE = M.sheetE(), pull = clamp((M.W - 33 - M.fx) * 0.55, 0, 36);
    return {
      depth: Math.max(0, M.isl.x) * BASE_DEPTH + smooth(sE) * (M.W + 30) + Math.max(0, M.sheet.x - 1) * 60,
      halfH: 150 + 34 * clamp(M.isl.x, 0, 1.3) + 10 * M.mag.x + sE * M.H * 1.7,
      bulge: Math.max(0, M.mag.x) * (8 + pull) * Math.max(0, 1 - sE * 1.5), fy: M.fy, centerY: M.centerY,
    };
  };
  M.rowAlpha = i => smooth((M.sheetE() - 0.42 - i * 0.035) / 0.38);
  // 每个头像这一帧在哪、多大：在条上时被手指磁吸放大，展开成名单时沿弧线飞到列表里
  M.avatarState = (i, g) => {
    const sS = smooth(M.sheetE()), target = [PAD_X + 32, M.rowMidY(i)];
    if (i >= ISLAND_N) { const a = M.rowAlpha(i); return { c: [target[0] + (1 - a) * 46, target[1]], scale: 1, opacity: a, ring: 0 }; }
    const m = M.magV(), by = M.avatarBaseY(i), dy = by - M.fy, gg = Math.exp(-dy * dy / (2 * 36 * 36));
    const push = m * 15 * (dy / SPACING) * Math.exp(-dy * dy / (2 * 80 * 80)), iy = by + push;
    const prof = Math.min(profile(g, iy), 130), ix = M.W - prof + 33 + m * gg * 4;
    const appear = smooth((M.isl.x - 0.2 - Math.abs(i - 2) * 0.08) / 0.5), vis = Math.max(appear, sS);
    const fly = smooth((M.sheetE() - 0.05) / 0.85), arc = Math.sin(fly * Math.PI) * -24 * (i === M.sel ? 1.6 : 1);
    const scale = lerp((1 + 0.42 * m * gg) * (0.4 + 0.6 * vis), 1, fly), focus = Math.max(gg * m, 1 - m * 0.55, fly);
    return { c: [lerp(ix, target[0], fly), lerp(iy, target[1], fly) + arc], scale, opacity: clamp(vis * (0.45 + 0.55 * focus), 0, 1), ring: clamp(m * gg * (1 - fly * 2), 0, 1) };
  };
  // 自动演示时手指的路线（关键帧之间 smoothstep）
  M.scriptFinger = t => {
    const W = M.W, H = M.H, B = M.buttonCenter(), ix = W - 33, ok = M.okCenter();
    const I = (i, dx) => [ix + dx, M.defaultCenterY() + (i - 2) * SPACING], P = [W * 0.74, H * 0.74];
    const keys = [[0.0, [B[0] + 56, B[1] + 120]], [0.36, [B[0] + 8, B[1] + 3]], [0.56, [B[0] + 8, B[1] + 3]], [1.05, I(0, -2)], [1.2, I(0, -2)], [1.7, I(2, -14)], [2.1, I(4, -30)],
      [2.55, I(1, -40)], [2.95, I(3, -12)], [3.12, I(3, -12)], [3.13, P], [3.8, P], [4.2, [ok[0] + 6, ok[1] + 3]], [4.6, [ok[0] + 6, ok[1] + 3]], [5.5, [ok[0] + 40, ok[1] + 90]]];
    for (let i = 0; i < keys.length - 1; i++) {
      const [t0, p0] = keys[i], [t1, p1] = keys[i + 1];
      if (t >= t0 && t <= t1) { const u = smooth((t - t0) / Math.max(t1 - t0, 1e-4)); return [lerp(p0[0], p1[0], u), lerp(p0[1], p1[1], u)]; }
    }
    return keys[keys.length - 1][1];
  };
  M.step = (now, W, H) => {
    M.W = W; M.H = H;
    if (M.centerY === 0) { M.centerY = M.defaultCenterY(); M.fy = M.centerY; M.fx = W; }
    if (M.last === null) { M.last = now; M.autoStart = now; return; }
    let dt = now - M.last; M.last = now;
    if (dt <= 0) return;
    dt = Math.min(dt, 1 / 20); M.clock += dt;
    if (M.interactive) {
      if (M.alertAt !== null && M.clock >= M.alertAt && M.sheet.target > 0.5) { M.alert.target = 1; M.alertAt = null; }
      if (!M.touching) {
        const idle = M.clock - M.lastTouch;
        if (idle > 4.0) { M.alert.target = 0; M.sheet.target = 0; M.isl.target = 0; M.btn.target = 0; M.mag.target = 0; }
        if (idle > 5.0) { M.interactive = false; M.autoStart = now - LEAD; M.centerY = M.defaultCenterY(); }
      }
      M.fAlpha.target = M.touching ? 1 : 0; M.fPress.target = M.touching ? 1 : 0;
    }
    if (!M.interactive) {
      const el = now - M.autoStart - LEAD, t = el < 0 ? 0 : el % PERIOD;
      const open = t >= 0.46 && t < 4.5;
      M.btn.target = open ? 1 : 0; M.isl.target = open ? 1 : 0;
      const dragging = t >= 1.05 && t < 3.0;
      M.mag.target = dragging ? 1 : 0;
      M.sheet.target = (t >= 3.0 && t < 4.5) ? 1 : 0;
      M.alert.target = (t >= 3.5 && t < 4.4) ? 1 : 0;
      M.finger = M.scriptFinger(t);
      if (t < 3.0) { M.fy = M.finger[1]; M.fx = M.finger[0]; }
      if (dragging) M.sel = M.nearest(M.fy);
      M.fAlpha.target = ((t >= 0.06 && t < 3.06) || (t >= 3.82 && t < 4.62)) ? 1 : 0;
      const pressed = (t >= 0.38 && t < 0.52) || dragging || (t >= 4.25 && t < 4.4);
      M.fPress.target = pressed ? 1 : 0;
      if (pressed && !M.wasPressed) M.addRipple(M.finger);
      if (!pressed && M.wasPressed && t >= 3.0 && t < 3.1) M.addRipple(M.finger);
      M.wasPressed = pressed;
    }
    M.selGlow.target = M.sheet.target;
    const n = Math.max(1, Math.ceil(dt * 240)), h = dt / n;
    for (let i = 0; i < n; i++) for (const s of springs()) { const a = -s.k * (s.x - s.target) - s.c * s.v; s.v += a * h; s.x += s.v * h; }
    M.ripples = M.ripples.filter(r => M.clock - r.t <= 0.6);
  };
  // —— 触摸：从右边缘按住拉出灵动条、上下滑选人；松手展开名单；点按钮开 / 关；深色页任意点收回 ——
  M.touchStart = p => {
    const W = M.W;
    M.interactive = true; M.touching = true; M.touchStart = p; M.grabbed = false; M.addRipple(p);
    if (M.sheet.target < 0.5) {
      const islandOpen = M.isl.target > 0.5, nearIsland = islandOpen && p[0] > W - 120 && Math.abs(p[1] - M.centerY) < 190;
      if ((!islandOpen && p[0] > W - 60) || nearIsland) {
        if (!islandOpen && M.isl.x < 0.15) M.centerY = clamp(p[1], 230, M.H - 230);
        M.isl.target = 1; M.btn.target = 1; M.mag.target = 1; M.grabbed = true; buzz('grab');
      }
    }
    M.touchMove(p);
  };
  M.touchMove = p => {
    M.lastTouch = M.clock; M.finger = p;
    if (M.grabbed) { M.fy = p[1]; M.fx = p[0]; const n = M.nearest(p[1]); if (n !== M.sel) { M.sel = n; buzz('select'); } }
  };
  M.touchEnd = p => {
    M.touching = false; M.lastTouch = M.clock;
    const W = M.W;
    if (M.sheet.target > 0.5) { M.alert.target = 0; M.sheet.target = 0; M.isl.target = 0; M.btn.target = 0; M.alertAt = null; }
    else if (M.grabbed) {
      M.mag.target = 0;
      if (p[0] > W - 150) { M.sheet.target = 1; M.alertAt = M.clock + 0.6; buzz('open'); M.addRipple(p); }
    } else {
      const b = M.buttonCenter(), moved = Math.hypot(p[0] - M.touchStart[0], p[1] - M.touchStart[1]);
      if (moved < 14 && Math.abs(p[1] - b[1]) < 30 && Math.abs(p[0] - b[0]) < W / 2 - 30) {
        const open = M.isl.target > 0.5;
        if (!open) { M.centerY = M.defaultCenterY(); M.fy = M.centerY; M.fx = W; }
        M.isl.target = open ? 0 : 1; M.btn.target = open ? 0 : 1; buzz('button');
      } else if (moved < 14 && M.isl.target > 0.5) { M.isl.target = 0; M.btn.target = 0; }
    }
    M.grabbed = false;
  };
  return M;
}

// —— 绘制 ——
function rr(c, x, y, w, h, r) { r = Math.max(0, Math.min(r, w / 2, h / 2)); c.beginPath(); c.moveTo(x + r, y); c.arcTo(x + w, y, x + w, y + h, r); c.arcTo(x + w, y + h, x, y + h, r); c.arcTo(x, y + h, x, y, r); c.arcTo(x, y, x + w, y, r); c.closePath(); }
function circ(c, x, y, r) { c.beginPath(); c.arc(x, y, Math.max(0, r), 0, Math.PI * 2); }
function ellp(c, cx, cy, rx, ry) { c.beginPath(); c.save(); c.translate(cx, cy); c.scale(Math.max(rx, 1e-3), Math.max(ry, 1e-3)); c.arc(0, 0, 1, 0, Math.PI * 2); c.restore(); }
function text(c, s, x, y, size, weight, color, align = 'left') { c.font = `${weight} ${size}px ${FONT}`; c.fillStyle = color; c.textAlign = align; c.textBaseline = 'middle'; c.fillText(s, x, y); }
const C = a => rgb(a[0], a[1], a[2]);
// 纯图形画的小头像
function avatar(c, p, cx, cy, d) {
  const r = d / 2;
  c.save(); circ(c, cx, cy, r); c.clip();
  const g = c.createLinearGradient(cx - r, cy - r, cx + r, cy + r); g.addColorStop(0, C(p.bg1)); g.addColorStop(1, C(p.bg2)); c.fillStyle = g; c.fillRect(cx - r, cy - r, d, d);
  ellp(c, cx, cy + r * 1.17, r * 0.78, r * 0.75); c.fillStyle = C(p.shirt); c.fill();
  rr(c, cx - r * 0.17, cy + r * 0.35 - r * 0.25, r * 0.34, r * 0.5, r * 0.12); c.fillStyle = C(p.skin); c.fill();
  ellp(c, cx, cy - r * 0.2, r * 0.47, r * 0.46); c.fillStyle = C(p.hair); c.fill();
  ellp(c, cx, cy - r * 0.03, r * 0.36, r * 0.41); c.fillStyle = C(p.skin); c.fill();
  // 刘海：半个圆再拉一条弧
  c.beginPath(); const fx = cx, fy = cy - r * 0.18;
  c.arc(fx, fy, r * 0.42, Math.PI, Math.PI * 2, false); c.quadraticCurveTo(cx - r * 0.05, cy - r * 0.42, cx - r * 0.42, cy - r * 0.18); c.closePath(); c.fillStyle = C(p.hair); c.fill();
  const hl = c.createLinearGradient(cx, cy - r, cx, cy); hl.addColorStop(0, 'rgba(255,255,255,0.2)'); hl.addColorStop(1, 'rgba(255,255,255,0)'); c.fillStyle = hl; c.fillRect(cx - r, cy - r, d, d);
  c.restore();
}
function plane(c, x, y, col) {   // 纸飞机
  c.save(); c.translate(x, y); c.rotate(-0.5); c.beginPath(); c.moveTo(-8, 1); c.lineTo(9, -7); c.lineTo(3, 9); c.lineTo(0, 3); c.closePath(); c.fillStyle = col; c.fill();
  c.beginPath(); c.moveTo(0, 3); c.lineTo(9, -7); c.strokeStyle = 'rgba(58,127,242,0.6)'; c.lineWidth = 1.2; c.stroke(); c.restore();
}
function stroke(c, col, w) { c.strokeStyle = col; c.lineWidth = w; c.lineCap = 'round'; c.lineJoin = 'round'; c.stroke(); }

// 项目页（按钮会变形成红色关闭键）
function drawProjects(c, W, btn, press) {
  const g = c.createLinearGradient(0, 0, 0, 760); g.addColorStop(0, rgb(0.27, 0.53, 0.97)); g.addColorStop(1, rgb(0.2, 0.44, 0.93)); c.fillStyle = g; c.fillRect(0, 0, W, 2000);
  const L = 20, inner = W - 40 - 32, b = clamp(btn, 0, 1), blue = rgb(0.235, 0.49, 0.95), green = rgb(0.25, 0.86, 0.45);
  text(c, '项目', L, TOP + 22, 30, 700, '#fff');
  avatar(c, PEOPLE[5], W - L - 19, TOP + 22, 38); circ(c, W - L - 19, TOP + 22, 19); stroke(c, 'rgba(255,255,255,0.7)', 1.5);
  // 项目卡片
  const cy0 = TOP + 64; rr(c, L, cy0, W - 40, 250, 22); c.fillStyle = 'rgba(255,255,255,0.13)'; c.fill();
  const x0 = L + 16; let y = cy0 + 16;
  rr(c, x0, y, 44, 44, 12); c.fillStyle = 'rgba(255,255,255,0.18)'; c.fill(); plane(c, x0 + 22, y + 22, '#fff');
  text(c, 'App 改版', x0 + 56, y + 12, 18, 700, '#fff'); text(c, '进行中 · 已完成 68%', x0 + 56, y + 34, 13, 500, 'rgba(255,255,255,0.7)');
  y += 56; rr(c, x0, y, inner, 4, 2); c.fillStyle = 'rgba(255,255,255,0.2)'; c.fill(); rr(c, x0, y, inner * 0.68, 4, 2); c.fillStyle = green; c.fill();
  y += 18; text(c, '重新设计界面，让用户更愿意用，', x0, y + 9, 14, 400, 'rgba(255,255,255,0.82)'); text(c, '看起来也更新鲜。', x0, y + 29, 14, 400, 'rgba(255,255,255,0.82)');
  y += 54; text(c, '成员', x0, y + 15, 13, 500, 'rgba(255,255,255,0.7)');
  for (let i = 0; i < 4; i++) {
    const ax = x0 + inner - 30 * 4 + 9 * 3 + i * 21 + 15;
    if (i < 3) avatar(c, PEOPLE[i], ax, y + 15, 30); else { circ(c, ax, y + 15, 15); c.fillStyle = 'rgba(255,255,255,0.25)'; c.fill(); text(c, '+3', ax, y + 15, 11, 700, '#fff', 'center'); }
    circ(c, ax, y + 15, 15); stroke(c, blue, 2);
  }
  y += 46;
  // 会变形的按钮：白色长条 → 红色小圆 ×
  c.save(); c.translate(x0 + inner / 2, y + 22); c.scale(1 - 0.05 * press, 1 - 0.05 * press);
  const bw = Math.max(44, lerp(inner, 66, btn));
  c.save(); c.shadowColor = rgb(0.6, 0.05, 0.15, 0.35 * b); c.shadowBlur = 20; c.shadowOffsetY = 5;
  rr(c, -bw / 2, -22, bw, 44, 22); c.fillStyle = rgb(lerp(1, 0.93, b), lerp(1, 0.2, b), lerp(1, 0.27, b)); c.fill(); c.restore();
  const la = 1 - smooth(b * 2.2);
  if (la > 0.01) { c.save(); c.globalAlpha = la; c.scale(1 - 0.25 * b, 1 - 0.25 * b); c.font = `600 15px ${FONT}`; const tw = c.measureText('邀请协作者').width; const sx = -(tw + 19) / 2;
    c.beginPath(); c.moveTo(sx + 1, 0); c.lineTo(sx + 12, 0); c.moveTo(sx + 6.5, -5.5); c.lineTo(sx + 6.5, 5.5); stroke(c, blue, 2.2); text(c, '邀请协作者', sx + 19, 0, 15, 600, blue); c.restore(); }
  const xa = smooth((b - 0.4) / 0.5);
  if (xa > 0.01) { c.save(); c.globalAlpha = xa; c.rotate(-Math.PI / 2 * (1 - btn)); c.scale(0.5 + 0.5 * btn, 0.5 + 0.5 * btn); c.beginPath(); c.moveTo(-6, -6); c.lineTo(6, 6); c.moveTo(6, -6); c.lineTo(-6, 6); stroke(c, '#fff', 2.8); c.restore(); }
  c.restore();
  // 最近动态
  y = cy0 + 250 + 18; rr(c, L, y, W - 40, 150, 22); c.fillStyle = 'rgba(255,255,255,0.13)'; c.fill();
  text(c, '最近动态', x0, y + 27, 17, 700, '#fff');
  [['金素妍更新了设计说明', '2 小时前'], ['马骁完成了代码检查', '5 小时前'], ['王艾玛分享了 4 张新稿', '1 天前']].forEach(([t, tm], i) => {
    const yy = y + 62 + i * 32; circ(c, x0 + 3.5, yy, 3.5); c.fillStyle = green; c.fill();
    text(c, t, x0 + 17, yy, 14, 500, 'rgba(255,255,255,0.9)'); text(c, tm, W - L - 16, yy, 12, 400, 'rgba(255,255,255,0.55)', 'right');
  });
  // 两个统计卡片
  y += 150 + 18; const cw = (W - 40 - 12) / 2;
  [['12', '待办任务', 0], ['4', '本周到期', 1]].forEach(([n, lb, k], i) => {
    const x = L + i * (cw + 12); rr(c, x, y, cw, 107, 22); c.fillStyle = 'rgba(255,255,255,0.13)'; c.fill();
    const ix = x + 16, iy = y + 16;
    if (k === 0) { c.beginPath(); for (let j = 0; j < 3; j++) { c.moveTo(ix + 7, iy + 3 + j * 5.5); c.lineTo(ix + 16, iy + 3 + j * 5.5); c.moveTo(ix, iy + 3 + j * 5.5); c.lineTo(ix + 2.5, iy + 3 + j * 5.5); } stroke(c, 'rgba(255,255,255,0.8)', 2); }
    else { rr(c, ix, iy, 16, 15, 3.5); stroke(c, 'rgba(255,255,255,0.8)', 1.8); c.beginPath(); c.moveTo(ix, iy + 5); c.lineTo(ix + 16, iy + 5); stroke(c, 'rgba(255,255,255,0.8)', 1.8); }
    text(c, n, x + 16, y + 56, 26, 700, '#fff'); text(c, lb, x + 16, y + 86, 12, 500, 'rgba(255,255,255,0.65)');
  });
}

function islandPath(c, g, W, H) {
  c.beginPath();
  if (g.depth <= 0.3) return false;
  const y0 = Math.max(-20, g.centerY - g.halfH), y1 = Math.min(H + 20, g.centerY + g.halfH);
  if (y1 <= y0) return false;
  c.moveTo(W + 6, y0);
  for (let y = y0; y < y1; y += 1) c.lineTo(W - profile(g, y), y);
  c.lineTo(W - profile(g, y1), y1); c.lineTo(W + 6, y1); c.closePath();
  return true;
}

// 画一整帧（W、H 是设计尺寸：手机屏宽 × 760）
function drawEdge(c, M, W, H) {
  const g = M.geo(), sE = M.sheetE(), sS = smooth(sE);
  const B = M.buttonCenter();
  const pressBtn = (M.fPress.x > 0.5 && Math.abs(M.finger[1] - B[1]) < 30 && M.finger[0] < W - 110 && sE < 0.3) ? 1 : 0;
  drawProjects(c, W, M.btn.x, pressBtn);
  // 边缘待机小把手：提示这里能拉出东西
  const ga = clamp(1 - M.isl.x * 3, 0, 1) * (1 - smooth(sE * 4));
  if (ga > 0.01) { rr(c, W - 8, M.defaultCenterY() - 23, 5, 46, 2.5); c.fillStyle = `rgba(255,255,255,${(0.55 * ga).toFixed(3)})`; c.fill(); }
  // 灵动条本体 + 边缘高光
  if (islandPath(c, g, W, H)) {
    c.save(); c.shadowColor = rgb(0.02, 0.06, 0.28, 0.5 * clamp(g.depth / 40, 0, 1) * (1 - sS)); c.shadowBlur = 32; c.shadowOffsetX = -6; c.shadowOffsetY = 8;
    c.fillStyle = '#000'; c.fill(); c.restore();
    if (1 - sS > 0.01) {
      const lg = c.createLinearGradient(0, g.centerY - g.halfH, 0, g.centerY + g.halfH);
      lg.addColorStop(0, 'rgba(255,255,255,0)'); lg.addColorStop(1 / 3, 'rgba(255,255,255,0.34)'); lg.addColorStop(2 / 3, rgb(0.55, 0.72, 1, 0.3)); lg.addColorStop(1, 'rgba(255,255,255,0)');
      c.save(); c.globalAlpha = 1 - sS; c.strokeStyle = lg; c.lineWidth = 1.2; c.stroke(); c.restore();
    }
    // 名单和头像只露在条体里面
    c.save(); islandPath(c, g, W, H); c.clip();
    if (sE > 0.02) {
      const ta = smooth((sE - 0.5) / 0.4), glow = clamp(M.selGlow.x, 0, 1), accent = rgb(0.35, 0.62, 1);
      if (ta > 0.01) { c.save(); c.globalAlpha = ta; text(c, '邀请协作者', PAD_X + 2 + (1 - ta) * 30, TOP + 22, 26, 700, '#fff'); c.restore(); }
      PEOPLE.forEach((p, i) => {
        const a = M.rowAlpha(i); if (a <= 0.005) return;
        const isSel = i === M.sel, x = 26 + (1 - a) * 46, y = M.rowMidY(i), w = W - 52;
        c.save(); c.globalAlpha = a;
        rr(c, x, y - 29, w, 58, 18); c.fillStyle = `rgba(255,255,255,${(isSel ? 0.085 + 0.075 * glow : 0.085).toFixed(3)})`; c.fill();
        if (isSel && glow > 0.01) { c.strokeStyle = rgb(0.35, 0.62, 1, 0.9 * glow); c.lineWidth = 1.6; c.stroke(); }
        text(c, p.name, x + 62, y - 9, 16, 600, '#fff');
        circ(c, x + 65.5, y + 11, 3.5); c.fillStyle = C(STATUS_DOT[p.status]); c.fill();
        text(c, STATUS[p.status], x + 74, y + 11, 12, 500, 'rgba(255,255,255,0.55)');
        const ox = x + w - 12 - 14;
        const ca = isSel ? 1 - glow : 1;
        if (ca > 0.01) { c.beginPath(); c.moveTo(ox - 2.5, y - 5.5); c.lineTo(ox + 3, y); c.lineTo(ox - 2.5, y + 5.5); stroke(c, `rgba(255,255,255,${(0.25 * ca).toFixed(3)})`, 2.2); }
        if (isSel && glow > 0.01) { c.save(); c.globalAlpha = a * glow; circ(c, ox, y, 10); c.fillStyle = accent; c.fill(); c.beginPath(); c.moveTo(ox - 4.5, y); c.lineTo(ox - 1.2, y + 3.4); c.lineTo(ox + 4.6, y - 3.6); stroke(c, '#000', 2.2); c.restore(); }
        c.restore();
      });
    }
    // 头像
    PEOPLE.forEach((p, i) => {
      const st = M.avatarState(i, g); if (st.opacity <= 0.005 && st.ring <= 0.005) return;
      const d = AVATAR_R * 2 * st.scale;
      if (st.ring > 0.01) { circ(c, st.c[0], st.c[1], (AVATAR_R * 2 + 6) / 2 * st.scale - 0.7); stroke(c, `rgba(255,255,255,${(st.ring * 0.95).toFixed(3)})`, 1.4 * st.scale); }
      c.save(); c.globalAlpha = st.opacity; avatar(c, p, st.c[0], st.c[1], d); c.restore();
    });
    c.restore();
  }
  // 选中的名字气泡
  const la = clamp(M.magV(), 0, 1) * (1 - smooth(sE * 3));
  if (la > 0.01) {
    const st = M.avatarState(M.sel, g), r = AVATAR_R * st.scale, edge = W - profile(g, st.c[1]), right = Math.min(edge, st.c[0] - r) - 12 + (1 - la) * 16;
    c.font = `600 14px ${FONT}`; const w = c.measureText(PEOPLE[M.sel].name).width + 26;
    c.save(); c.globalAlpha = la; c.shadowColor = rgb(0.02, 0.06, 0.3, 0.35); c.shadowBlur = 16; c.shadowOffsetY = 5;
    rr(c, right - w, st.c[1] - 17, w, 34, 17); c.fillStyle = '#000'; c.fill(); c.restore();
    c.save(); c.globalAlpha = la; text(c, PEOPLE[M.sel].name, right - w / 2, st.c[1], 14, 600, '#fff', 'center'); c.restore();
  }
  // 确认弹窗
  const al = M.alert.x, a = clamp(al, 0, 1);
  if (al > 0.01) {
    c.fillStyle = `rgba(0,0,0,${(0.55 * a).toFixed(3)})`; c.fillRect(0, 0, W, H);
    const [cx, cy] = M.alertCenter(), okP = clamp(M.fPress.x, 0, 1) * (Math.abs(M.finger[1] - M.okCenter()[1]) < 30 ? 1 : 0), p = PEOPLE[M.sel];
    c.save(); c.globalAlpha = smooth(a * 1.4); c.translate(cx, cy); const sc = 0.82 + 0.18 * al; c.scale(sc, sc);
    const gg = c.createLinearGradient(0, -78, 0, 78); gg.addColorStop(0, 'rgb(51,51,51)'); gg.addColorStop(1, 'rgb(33,33,33)');
    rr(c, -135, -78, 270, 156, 26); c.fillStyle = gg; c.fill(); c.strokeStyle = 'rgba(255,255,255,0.12)'; c.lineWidth = 1; c.stroke();
    avatar(c, p, -135 + 19 + 19, -78 + 40, 38);
    text(c, p.name, -135 + 19 + 38 + 11, -78 + 31, 17, 700, '#fff'); text(c, '邀请已发送', -135 + 19 + 38 + 11, -78 + 52, 13, 500, 'rgba(255,255,255,0.55)');
    c.save(); c.translate(0, 42); c.scale(1 - 0.04 * okP, 1 - 0.04 * okP); rr(c, -119, -20, 238, 40, 20); c.fillStyle = rgb(0.25, 0.52, 0.98, 1 - 0.3 * okP); c.fill(); text(c, '好的', 0, 0, 16, 600, '#fff', 'center'); c.restore();
    c.restore();
  }
  // 点击涟漪 + 演示用的手指
  for (const rp of M.ripples) {
    const u = clamp((M.clock - rp.t) / 0.55, 0, 1), r = 16 + 34 * (1 - Math.pow(1 - u, 3));
    circ(c, rp.p[0], rp.p[1], r); c.strokeStyle = `rgba(255,255,255,${((1 - u) * 0.5).toFixed(3)})`; c.lineWidth = 2; c.stroke();
  }
  const fa = clamp(M.fAlpha.x, 0, 1);
  if (fa > 0.01) {
    const pr = clamp(M.fPress.x, -0.2, 1.2), r = 23 - 5 * pr, [fx, fy] = M.finger;
    c.save(); c.globalAlpha = fa; c.shadowColor = 'rgba(0,0,0,0.25)'; c.shadowBlur = 12; c.shadowOffsetY = 4;
    const rg = c.createRadialGradient(fx - r * 0.2, fy - r * 0.24, 0, fx - r * 0.2, fy - r * 0.24, r * 1.2);
    rg.addColorStop(0, `rgba(242,242,242,${(0.62 + 0.2 * pr).toFixed(3)})`); rg.addColorStop(1, `rgba(184,184,184,${(0.5 + 0.2 * pr).toFixed(3)})`);
    circ(c, fx, fy, r); c.fillStyle = rg; c.fill(); c.restore();
    c.save(); c.globalAlpha = fa; circ(c, fx, fy, r - 0.6); c.strokeStyle = 'rgba(255,255,255,0.75)'; c.lineWidth = 1.2; c.stroke(); c.restore();
  }
}
// 放进容器：按一块 760 高的手机屏设计，放不下就整体缩小；屏宽 = min(容器宽, 430)
function edgeFit(W, H) { const s = Math.min(1, (H - 12) / 760), dw = Math.min(W * 0.94 / s, 430); return { s, dw, dh: 760, ox: (W - dw * s) / 2, oy: (H - 760 * s) / 2 }; }

// —— 小程序接线 ——
Component({
  properties: { height: { type: Number, value: 640 } },
  data: { h: 640, scr: '' },
  lifetimes: {
    ready() {
      this.M = makeEdge({ onHaptic: k => wx.vibrateShort({ type: k === 'select' ? 'light' : 'medium' }) });
      this.createSelectorQuery().select('.c-ei').boundingClientRect(r => {
        const H = this.data.height, F = edgeFit(r.width, H);
        this.F = F;
        this.setData({ h: H, scr: `width: ${F.dw}px; height: ${F.dh}px; transform: translate(${F.ox}px, ${F.oy}px) scale(${F.s})` }, () => {
          this.measureRect();
          this.createSelectorQuery().select('#ei-cv').fields({ node: true }).exec(res => {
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
      this.M.step(Date.now() / 1000, F.dw, F.dh);
      this.ctx.setTransform(this.dpr, 0, 0, this.dpr, 0, 0);
      drawEdge(this.ctx, this.M, F.dw, F.dh);
      this.canvas.requestAnimationFrame(() => this.loop());
    },
    // 触摸点换算到设计尺寸：减去屏幕区域在页面上的位置，再除以缩放
    measureRect() { this.createSelectorQuery().select('.ei-scr').boundingClientRect(r => { if (r) this.rect = r; }).exec(); },
    pt(t) { const F = this.F, r = this.rect || { left: 0, top: 0 }; return [(t.clientX - r.left) / F.s, (t.clientY - r.top) / F.s]; },
    onStart(e) { this.measureRect(); if (this.M && this.F) this.M.touchStart(this.pt(e.touches[0])); },
    onMove(e) { if (this.M && this.F) this.M.touchMove(this.pt(e.touches[0])); },
    onEnd(e) { if (this.M && this.F) this.M.touchEnd(this.pt(e.changedTouches[0])); }
  }
})
