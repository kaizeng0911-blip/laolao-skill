// 需要基础库 2.9.0 及以上（canvas 2d）
// 例子：预约 App「日程本」。墨色底上两张纸：切到日历时，两张纸中间的缝变成一个会弹的把手（「新建预约」），
// 往下拖这条缝，一周的日期条展开成整月；松手弹回。5.5 秒一轮。颜色、弹簧、布局都照搬参考实现，文字换成中文
const SW = 393, SH = 852, SAFE_TOP = 59, LOOP = 5.5, ROW_H = 44, SEL_ROW = 2;
const PAL = { ink: [0.035, 0.039, 0.055], sheet: [0.984, 0.978, 0.965], card: [0.948, 0.940, 0.920], line: [0.905, 0.895, 0.872], text: [0.085, 0.090, 0.110],
  sub: [0.545, 0.550, 0.590], accent: [1.0, 0.365, 0.235], amber: [0.965, 0.655, 0.140], teal: [0.070, 0.690, 0.560], violet: [0.490, 0.365, 0.985], sky: [0.185, 0.585, 0.985], pill: [0.115, 0.120, 0.145] };
const FONT = '"SF Pro Rounded","PingFang SC","Noto Sans SC",system-ui,sans-serif';
const clamp01 = x => Math.min(1, Math.max(0, x)), lerp = (a, b, t) => a + (b - a) * t, smooth = x => { const u = clamp01(x); return u * u * (3 - 2 * u); };
const col = (c, a = 1) => `rgba(${Math.round(c[0] * 255)},${Math.round(c[1] * 255)},${Math.round(c[2] * 255)},${clamp01(a).toFixed(4)})`;

// —— 弹簧模拟：p = 页面（0 首页，1 日历），e = 展开（0 一周，1 整月）——
function makeSplit({ onHaptic } = {}) {
  const S = { p: 0, pv: 0, e: 0, ev: 0, touch: 0, start: null, last: 0, dragging: false, userUntil: -1, userP: 0, userE: 0, dragStartE: 0, x0: 0, y0: 0, dy: 0, vy: 0, lastY: 0, lastT: 0 };
  S.step = now => {
    if (S.start === null) { S.start = now; S.last = now; return; }
    let dt = Math.min(Math.max(now - S.last, 0), 0.05); S.last = now;
    const tau = (now - S.start) % LOOP;
    let pt = 0, et = 0, ke = 190, ze = 0.5, touchT = 0;
    if (S.dragging || now < S.userUntil) { pt = S.userP; et = S.userE; if (S.dragging) { ke = 900; ze = 1; } }
    else {
      pt = (tau >= 0.75 && tau < 4.78) ? 1 : 0;
      if (tau >= 1.55 && tau < 2.15) { et = 1.14 * smooth((tau - 1.55) / 0.6); ke = 800; ze = 1; touchT = 1; }
      else if (tau >= 2.15 && tau < 3.35) { et = 1; if (tau > 3.2) touchT = 1; }
      else if (tau >= 3.35 && tau < 3.9) { et = 1 - 1.075 * smooth((tau - 3.35) / 0.55); ke = 800; ze = 1; touchT = 1; }
      else if (tau >= 1.42 && tau < 1.55) touchT = 1;
    }
    const kp = 210, zp = 0.68;
    while (dt > 0) {
      const h = Math.min(dt, 1 / 240);
      const ap = -kp * (S.p - pt) - 2 * zp * Math.sqrt(kp) * S.pv; S.pv += ap * h; S.p += S.pv * h;
      const ae = -ke * (S.e - et) - 2 * ze * Math.sqrt(ke) * S.ev; S.ev += ae * h; S.e += S.ev * h;
      S.touch += (touchT - S.touch) * Math.min(1, h * 16);
      dt -= h;
    }
  };
  const rub = d => 0.3 * (1 - Math.exp(-d * 2.2));
  S.down = (x, y, now) => {
    S.dragging = true; S.x0 = x; S.y0 = y; S.lastY = y; S.lastT = now; S.vy = 0;
    S.userP = S.p > 0.5 ? 1 : 0; S.dragStartE = S.userP === 1 ? (S.e > 0.5 ? 1 : 0) : 0; S.userE = S.dragStartE;
  };
  S.move = (x, y, now) => {
    const dy = y - S.y0; if (now > S.lastT) { S.vy = S.vy * 0.5 + (y - S.lastY) / (now - S.lastT) * 0.5; S.lastY = y; S.lastT = now; }
    if (Math.abs(dy) <= 4) return;
    // 在首页往下拖：直接切到日历并跟着手指展开（原版在首页只会被弹回，试用时容易以为拖不动）
    if (S.userP === 0 && dy > 4) { S.userP = 1; S.dragStartE = 0; S.y0 += 4; onHaptic && onHaptic(); }
    const raw = S.dragStartE + (y - S.y0) / 176;
    S.userE = S.userP === 1 ? (raw < 0 ? -rub(-raw) * 0.4 : (raw > 1 ? 1 + rub(raw - 1) : raw)) : (raw < 0 ? -rub(-raw) * 1.2 : rub(raw) * 3);
  };
  S.up = (x, y, now) => {
    S.dragging = false; S.userUntil = now + 3.0;
    const dx = x - S.x0, dy = y - S.y0;
    if (Math.abs(dx) + Math.abs(dy) < 8) {
      if (y > SH - 92) { const idx = Math.floor(x / (SW / 5)); if (idx === 0) { S.userP = 0; S.userE = 0; onHaptic && onHaptic(); } if (idx === 1) { S.userP = 1; S.userE = 0; onHaptic && onHaptic(); } }
      else if (S.userP === 1) { S.userE = S.dragStartE > 0.5 ? 0 : 1; onHaptic && onHaptic(); }
    } else if (S.userP === 1) {
      const pred = S.dragStartE + (dy + S.vy * 0.2) / 176; const v = pred > 0.5 ? 1 : 0; if (v !== S.dragStartE) onHaptic && onHaptic(); S.userE = v;
    } else S.userE = 0;
  };
  return S;
}

// —— 绘制小工具 ——
function rr(c, x, y, w, h, r) { r = Math.max(0, Math.min(r, w / 2, h / 2)); c.beginPath(); c.moveTo(x + r, y); c.arcTo(x + w, y, x + w, y + h, r); c.arcTo(x + w, y + h, x, y + h, r); c.arcTo(x, y + h, x, y, r); c.arcTo(x, y, x + w, y, r); c.closePath(); }
function T(c, s, x, y, size, weight, color, align = 'left', base = 'middle', spacing = 0) {
  c.font = `${weight} ${size}px ${FONT}`; c.fillStyle = color; c.textBaseline = base;
  if (!spacing) { c.textAlign = align; c.fillText(s, x, y); return c.measureText(s).width; }
  const w = [...s].reduce((a, ch) => a + c.measureText(ch).width + spacing, -spacing); let cx = align === 'center' ? x - w / 2 : align === 'right' ? x - w : x;
  c.textAlign = 'left'; for (const ch of s) { c.fillText(ch, cx, y); cx += c.measureText(ch).width + spacing; } return w;
}
function circ(c, x, y, r, color) { c.beginPath(); c.arc(x, y, Math.max(0, r), 0, Math.PI * 2); c.fillStyle = color; c.fill(); }
function strokeP(c, pts, color, w) { c.beginPath(); c.moveTo(pts[0][0], pts[0][1]); for (const q of pts.slice(1)) c.lineTo(q[0], q[1]); c.strokeStyle = color; c.lineWidth = w; c.lineCap = 'round'; c.lineJoin = 'round'; c.stroke(); }
// 简单的填充图标（白色或指定颜色）
function icon(c, name, x, y, color, k = 1) {
  c.save(); c.translate(x, y); c.scale(k, k); c.fillStyle = color; c.strokeStyle = color; c.lineWidth = 2.2; c.lineCap = 'round'; c.lineJoin = 'round';
  if (name === 'grid') { for (const [dx, dy] of [[-4.5, -4.5], [4.5, -4.5], [-4.5, 4.5], [4.5, 4.5]]) circ(c, dx, dy, 3.4, color); }
  else if (name === 'stack') { rr(c, -6, -2, 12, 9, 2.5); c.fill(); rr(c, -4.5, -6, 9, 3, 1.5); c.fill(); }
  else if (name === 'doc') { rr(c, -5.5, -7, 11, 14, 2.5); c.fill(); c.globalCompositeOperation = 'destination-out'; strokeP(c, [[-2.5, -2], [2.5, -2]], '#000', 1.6); strokeP(c, [[-2.5, 1.5], [2.5, 1.5]], '#000', 1.6); c.globalCompositeOperation = 'source-over'; }
  else if (name === 'bars') { rr(c, -7, 0, 3.5, 7, 1); c.fill(); rr(c, -1.75, -4, 3.5, 11, 1); c.fill(); rr(c, 3.5, -7, 3.5, 14, 1); c.fill(); }
  else if (name === 'arrow') { strokeP(c, [[-5, 5], [5, -5]], color, 2.6); strokeP(c, [[-2, -5], [5, -5], [5, 2]], color, 2.6); }
  else if (name === 'house') { c.beginPath(); c.moveTo(-8, -0.5); c.lineTo(0, -8); c.lineTo(8, -0.5); c.lineTo(6, -0.5); c.lineTo(6, 7.5); c.lineTo(2, 7.5); c.lineTo(2, 2.5); c.lineTo(-2, 2.5); c.lineTo(-2, 7.5); c.lineTo(-6, 7.5); c.lineTo(-6, -0.5); c.closePath(); c.fill(); }
  else if (name === 'calendar') { rr(c, -8, -6.5, 16, 14.5, 3); c.lineWidth = 1.8; c.stroke(); strokeP(c, [[-8, -2], [8, -2]], color, 1.8); strokeP(c, [[-4, -9], [-4, -5]], color, 1.8); strokeP(c, [[4, -9], [4, -5]], color, 1.8); }
  else if (name === 'people') { circ(c, -3.5, -3.5, 3.4, color); circ(c, 4.5, -2.5, 2.8, color); c.beginPath(); c.ellipse(-3.5, 6, 6.5, 4, 0, Math.PI, 0); c.fill(); c.beginPath(); c.ellipse(5, 6, 4.5, 3.4, 0, Math.PI, 0); c.fill(); }
  else if (name === 'pie') { c.beginPath(); c.moveTo(0, 0); c.arc(0, 0, 8, -Math.PI / 2, Math.PI * 1.2); c.closePath(); c.fill(); c.beginPath(); c.moveTo(1.5, -1.5); c.arc(1.5, -1.5, 7, -Math.PI / 2, -Math.PI * 0.05 + Math.PI * 0.25); c.closePath(); c.fill(); }
  else { c.beginPath(); for (let i = 0; i < 8; i++) { const a = i / 8 * Math.PI * 2; c.lineTo(Math.cos(a) * 8, Math.sin(a) * 8); c.lineTo(Math.cos(a + 0.2) * 6, Math.sin(a + 0.2) * 6); } c.closePath(); c.fill(); c.globalCompositeOperation = 'destination-out'; circ(c, 0, 0, 2.8, '#000'); c.globalCompositeOperation = 'source-over'; }
  c.restore();
}

// —— 首页上半：问候 + 本周进度 ——
function homeTop(c, W, p, time) {
  const L = 20, R = W - 10 - 20; let y = 0;
  rr(c, L, y + 4, 30, 30, 9); c.fillStyle = col(PAL.accent); c.fill(); circ(c, L + 12, y + 16, 6, '#fff');
  c.beginPath(); c.arc(L + 18, y + 22, 6, 0, 7); c.strokeStyle = '#fff'; c.lineWidth = 2.2; c.stroke();
  T(c, '日程本', L + 39, y + 19, 19, 700, col(PAL.text));
  c.save(); c.beginPath(); c.arc(R - 18, y + 19, 18, 0, 7); c.clip(); c.fillStyle = col(PAL.card); c.fill(); circ(c, R - 18, y + 15, 5.5, col(PAL.text, 0.75)); rr(c, R - 27.5, y + 23.5, 19, 9, 4.5); c.fillStyle = col(PAL.text, 0.75); c.fill(); c.restore();
  const k = (time / 1.1) % 1;
  c.beginPath(); c.arc(R - 4.5, y + 5.5, (9 + 16 * k) / 2, 0, 7); c.strokeStyle = col(PAL.accent, 0.7 * (1 - k)); c.lineWidth = 1.5; c.stroke();
  circ(c, R - 4.5, y + 5.5, 4.5, col(PAL.accent)); c.beginPath(); c.arc(R - 4.5, y + 5.5, 4.5, 0, 7); c.strokeStyle = col(PAL.sheet); c.lineWidth = 2; c.stroke();
  T(c, '晚上好', L, y + 61, 11, 600, col(PAL.sub), 'left', 'middle', 1.4);
  T(c, '你好，访客', L, y + 88, 31, 700, col(PAL.text)); T(c, '6月18日 周四', R, y + 93, 13, 500, col(PAL.sub), 'right');
  y = 120; rr(c, L, y, R - L, 92, 22); c.fillStyle = col(PAL.card, 0.75); c.fill();
  T(c, '本周', L + 16, y + 27, 15, 600, col(PAL.text)); circ(c, R - 26, y + 27, 10, col(PAL.text)); strokeP(c, [[R - 30, y + 27], [R - 22, y + 27]], '#fff', 1.8); strokeP(c, [[R - 26, y + 23], [R - 26, y + 31]], '#fff', 1.8);
  T(c, '已预约', L + 16, y + 47, 12, 500, col(PAL.sub)); T(c, '1,860 / 3,000', R - 16, y + 47, 12, 600, col(PAL.text, 0.8), 'right');
  const bx = L + 16, bw = R - L - 32, by = y + 64; rr(c, bx, by, bw, 7, 3.5); c.fillStyle = col(PAL.line); c.fill();
  const fw = bw * Math.max(0.03, 0.62 * (1 - smooth(p * 1.3)));
  c.save(); rr(c, bx, by, fw, 7, 3.5); c.clip(); const g = c.createLinearGradient(bx, 0, bx + fw, 0); g.addColorStop(0, col(PAL.amber)); g.addColorStop(1, col(PAL.accent)); c.fillStyle = g; c.fillRect(bx, by, fw, 7);
  const kk = (time / 1.375) % 1, sx = bx - 70 + 420 * kk, sg = c.createLinearGradient(sx, 0, sx + 70, 0); sg.addColorStop(0, 'rgba(255,255,255,0)'); sg.addColorStop(0.5, 'rgba(255,255,255,0.75)'); sg.addColorStop(1, 'rgba(255,255,255,0)');
  c.fillStyle = sg; c.fillRect(sx, by, 70, 7); c.restore();
}
// —— 日历上半：一行周 ↔ 整月 ——
const DOTS = new Set([3, 9, 11, 16, 18, 19, 24, 26]);
function calendarTop(c, W, e, eo, rh, gridH) {
  const L = 20, R = W - 10 - 20, cw = (R - L) / 7;
  T(c, '日历', L, 19, 22, 700, col(PAL.text));
  let w0 = T(c, '本周共 ', L, 63, 14, 500, col(PAL.sub)); T(c, '10 小时', L + w0, 63, 14, 700, col(PAL.text));
  c.font = `600 13px ${FONT}`; const pw = c.measureText('汇总').width + 28; rr(c, R - pw, 48, pw, 30, 15); c.fillStyle = col(PAL.card); c.fill(); T(c, '汇总', R - pw / 2, 63, 13, 600, col(PAL.text), 'center');
  T(c, '2026年6月', L, 106, 16, 600, col(PAL.text));
  strokeP(c, [[R - 27, 101], [R - 32, 106], [R - 27, 111]], col(PAL.text, 0.7), 1.8); strokeP(c, [[R - 7, 101], [R - 2, 106], [R - 7, 111]], col(PAL.text, 0.7), 1.8);
  ['一', '二', '三', '四', '五', '六', '日'].forEach((d, i) => T(c, d, L + cw * (i + 0.5), 136, 11, 600, col(PAL.sub, 0.8), 'center'));
  // 有弹性的格子：平时一行，展开五行
  const gy = 146, gh = Math.max(ROW_H, gridH);
  c.save(); c.beginPath(); c.rect(0, gy, W, gh); c.clip();
  for (let r = 0; r < 5; r++) {
    const isSel = r === SEL_ROW, dist = Math.abs(r - SEL_ROW), vis = isSel ? 1 : smooth(eo * 1.5 - dist * 0.22);
    if (vis <= 0.005) continue;
    const ry = gy + r * rh - SEL_ROW * rh * (1 - eo) + (rh - ROW_H) / 2, sc = isSel ? 1 : 0.9 + 0.1 * vis;
    c.save(); c.globalAlpha = vis; c.translate(W / 2 - 5, ry + ROW_H / 2); c.scale(sc, sc); c.translate(-(W / 2 - 5), -(ry + ROW_H / 2));
    for (let k = 0; k < 7; k++) {
      const day = r * 7 + k + 1, inMonth = day <= 30, label = inMonth ? day : day - 30, sel = day === 18, cx = L + cw * (k + 0.5), cy = ry + 3.5 + 15;
      if (sel) { c.save(); c.shadowColor = col(PAL.accent, 0.35); c.shadowBlur = 10; c.shadowOffsetY = 2; circ(c, cx, cy, 15, col(PAL.accent)); c.restore(); }
      T(c, String(label), cx, cy + 0.5, 14, sel ? 700 : 500, sel ? '#fff' : (inMonth ? col(PAL.text) : col(PAL.sub, 0.45)), 'center');
      if (DOTS.has(day)) circ(c, cx, cy + 20, 2, sel ? col(PAL.accent) : col(PAL.text, 0.55));
    }
    c.restore();
  }
  c.restore();
}
// —— 首页下半：快捷入口 + 今天的预约 ——
const TILES = [['收入', PAL.teal, 'grid'], ['定金', PAL.accent, 'stack'], ['发票', PAL.sky, 'doc'], ['分析', PAL.violet, 'bars'], ['提现', PAL.amber, 'arrow']];
const ROWS = [['10:00', '林米拉', '首次咨询', '280', true], ['12:30', '奥安塞', '复诊', '90', true], ['15:00', '卡朱诺', '皮肤咨询', '420', false], ['17:30', '林佩特', '咨询', '免费', true]];
function homeBottom(c, W, p) {
  const L = 14, inner = W - 10 - 28, cw = inner / 5;
  TILES.forEach(([name, tc, ic], i) => {
    const cx = L + cw * (i + 0.5), y = 6 + p * i * 5;
    c.save(); c.shadowColor = col(tc, 0.28); c.shadowBlur = 12; c.shadowOffsetY = 3; rr(c, cx - 23, y, 46, 46, 14);
    const g = c.createLinearGradient(0, y, 0, y + 46); g.addColorStop(0, col(tc, 0.82)); g.addColorStop(1, col(tc)); c.fillStyle = g; c.fill(); c.restore();
    icon(c, ic, cx, y + 23, '#fff'); T(c, name, cx, y + 62, 11, 500, col(PAL.sub), 'center');
  });
  let w = T(c, '今天', L + 8, 99, 11, 700, col(PAL.sub), 'left', 'middle', 1.3); circ(c, L + 8 + w + 7.5, 99, 1.5, col(PAL.sub)); T(c, '4 场预约', L + 8 + w + 15, 99, 11, 700, col(PAL.sub), 'left', 'middle', 1.3);
  ROWS.forEach(([tm, name, sub, price, ok], i) => {
    const y = 110 + i * 63 + p * (i + 1) * 9, x0 = L + 8, x1 = W - 10 - L - 8;
    T(c, tm, x0, y + 9, 14, 600, col(PAL.text), 'left', 'top');
    T(c, name, x0 + 62, y + 9, 15, 600, col(PAL.text), 'left', 'top'); T(c, sub, x0 + 62, y + 32, 12, 500, col(PAL.sub), 'left', 'top');
    T(c, price, x1, y + 9, 15, 700, col(PAL.text), 'right', 'top');
    const st = ok ? '已确认' : '待确认', sc = ok ? PAL.teal : PAL.amber; c.font = `600 11px ${FONT}`; const sw = c.measureText(st).width;
    circ(c, x1 - sw - 7, y + 37, 3, col(sc)); T(c, st, x1, y + 37, 11, 600, col(sc), 'right');
    if (i < 3) { c.fillStyle = col(PAL.line); c.fillRect(x0, y + 62, x1 - x0, 1); }
  });
}
// —— 日历下半：当天时间轴 ——
function dayBottom(c, W, lift, time) {
  const L = 14 + 8, R = W - 10 - 14 - 8;
  let w = T(c, '今天共 ', L, 15, 14, 500, col(PAL.sub)); T(c, '5 小时 30 分', L + w, 15, 14, 700, col(PAL.text)); T(c, '今天', R, 15, 13, 600, col(PAL.accent), 'right');
  const y0 = 40 - lift * 10, hh = 58;
  ['09:00', '10:00', '11:00', '12:00', '13:00', '14:00', '15:00'].forEach((h, i) => { const y = y0 + i * hh + 7; T(c, h, L, y, 11, 500, col(PAL.sub)); c.fillStyle = col(PAL.line); c.fillRect(L + 50, y, R - L - 50, 1); });
  const card = (y, h, name, sub, price, tint, tag) => {
    const x = L + 52; rr(c, x, y, R - x, h, 16); c.fillStyle = col(tint, 0.10); c.fill(); rr(c, x + 8, y + 10, 4, h - 20, 2); c.fillStyle = col(tint); c.fill();
    T(c, name, x + 22, y + 10, 15, 600, col(PAL.text), 'left', 'top'); T(c, sub, x + 22, y + 32, 12, 500, col(PAL.sub), 'left', 'top');
    T(c, price, R - 14, y + 10, 15, 700, col(PAL.text), 'right', 'top'); c.font = `600 11px ${FONT}`; const tw = c.measureText(tag).width;
    circ(c, R - 14 - tw - 7, y + 38, 3, col(tint)); T(c, tag, R - 14, y + 38, 11, 600, col(tint), 'right');
  };
  card(y0 + hh + 11, hh * 1.5 - 8, '林米拉', '首次咨询', '280', PAL.teal, '已确认');
  card(y0 + hh * 3.5 + 11, hh - 8, '奥安塞', '复诊', '90', PAL.violet, '已确认');
  // 「现在」的指针
  const k = (time / 1.1) % 1, ny = y0 + hh * 0.62 + 7;
  circ(c, L + 44 + 4, ny, (8 + 20 * k) / 2, col(PAL.accent, 0.35 * (1 - k))); circ(c, L + 48, ny, 4, col(PAL.accent)); c.fillStyle = col(PAL.accent); c.fillRect(L + 52, ny - 0.75, R - L - 52, 1.5);
}
// —— 底部标签栏：小红条在两个标签之间移动时被拉长 ——
function tabBar(c, W, p) {
  const cell = W / 5;
  c.fillStyle = col(PAL.sheet); c.fillRect(0, 0, W, 86); c.fillStyle = col(PAL.line); c.fillRect(0, 0, W, 1);
  ['house', 'calendar', 'people', 'pie', 'gear'].forEach((n, i) => {
    const on = i === 0 ? 1 - clamp01(p) : (i === 1 ? clamp01(p) : 0), cx = cell * (i + 0.5), cy = 31, k = 1 + 0.1 * on;
    c.save(); c.globalAlpha = 1 - on; icon(c, n, cx, cy, col(PAL.sub, 0.7), k); c.restore();
    if (on > 0.01) { c.save(); c.globalAlpha = on; icon(c, n, cx, cy, col(PAL.text), k); c.restore(); }
  });
  const pp = p * (1 - p), stretch = 1 + 2.2 * (pp > 0 ? pp * 4 : 0) * 0.35;
  rr(c, cell * 0.5 + cell * p - 9 * stretch, -2, 18 * stretch, 4, 2); c.fillStyle = col(PAL.accent); c.fill();
}

// 画一整屏（逻辑尺寸 393 × 852）
function drawSplit(c, S, time) {
  const W = SW, H = SH, m = 5, p = S.p, e = S.e, pc = clamp01(p), eo = Math.min(Math.max(e, 0), 1);
  const rh = ROW_H * (1 + Math.max(0, e - 1) * 0.85), gridH = rh * (1 + 4 * eo);
  const calExtra = e < 0 ? 176 * e : gridH - ROW_H, extra = lerp(44 * e, calExtra, pc);
  const split = lerp(SAFE_TOP + 226, SAFE_TOP + 212, p) + extra, gap = Math.max(5, lerp(7, 58, p)), botTop = split + gap, sheetW = W - 2 * m;
  c.fillStyle = col(PAL.ink); c.fillRect(0, 0, W, H);
  // 上面那张纸
  const th = Math.max(60, split - m);
  c.save(); rr(c, m, m, sheetW, th, 42); c.clip(); c.fillStyle = col(PAL.sheet); c.fillRect(m, m, sheetW, th);
  const ha = 1 - smooth((pc - 0.08) / 0.6);
  if (ha > 0.01) { c.save(); c.globalAlpha = ha; c.translate(m, m + SAFE_TOP + 4 - 14 * pc); c.translate(sheetW / 2, 0); c.scale(1 - 0.03 * pc, 1 - 0.03 * pc); c.translate(-sheetW / 2, 0); homeTop(c, W, pc, time); c.restore(); }
  const ca = smooth((pc - 0.32) / 0.6);
  if (ca > 0.01) { c.save(); c.globalAlpha = ca; c.translate(m, m + SAFE_TOP + 4 + 18 * (1 - p)); calendarTop(c, W, e, eo, rh, gridH); c.restore(); }
  rr(c, W / 2 - 17, m + th - 10, 34, 4, 2); c.fillStyle = col(PAL.line); c.fill();
  c.restore();
  // 缝里的按钮：缝越宽越饱满
  const ba = smooth(pc * 1.6 - 0.5);
  if (ba > 0.01) {
    const bw = sheetW - 26, sx = 0.86 + 0.14 * p, sy = Math.max(0.2, Math.min(1.08, (gap - 10) / 48)), cx = m + 13 + bw / 2, cy = split + gap / 2;
    c.save(); c.globalAlpha = ba; c.translate(cx, cy); c.scale(sx, sy);
    rr(c, -bw / 2, -21, bw, 42, 21); c.fillStyle = col(PAL.pill); c.fill(); c.strokeStyle = 'rgba(255,255,255,0.07)'; c.lineWidth = 1; c.stroke();
    c.font = `600 15px ${FONT}`; const tw = c.measureText('新建预约').width, x0 = -(tw + 20) / 2;
    c.save(); c.translate(x0 + 6, 0); c.rotate((90 * (1 - pc) + 90 * e) * Math.PI / 180); rr(c, -6, -1, 12, 2, 1); c.fillStyle = '#fff'; c.fill(); rr(c, -1, -6, 2, 12, 1); c.fill(); c.restore();
    T(c, '新建预约', x0 + 20, 0.5, 15, 600, '#fff');
    c.restore();
  }
  // 下面那张纸
  const bh = Math.max(100, H - m - botTop);
  c.save(); rr(c, m, botTop, sheetW, bh, 42); c.clip(); c.fillStyle = col(PAL.sheet); c.fillRect(m, botTop, sheetW, bh);
  if (ha > 0.01) { c.save(); c.globalAlpha = ha; c.translate(m, botTop + 20 + 22 * pc); homeBottom(c, W, pc); c.restore(); }
  if (ca > 0.01) { c.save(); c.globalAlpha = ca; c.translate(m, botTop + 20 + 26 * (1 - p)); dayBottom(c, W, e, time); c.restore(); }
  rr(c, W / 2 - 17, botTop + 7, 34, 4, 2); c.fillStyle = col(PAL.line); c.fill();
  c.save(); c.translate(m, botTop + bh - 86); tabBar(c, sheetW, p); c.restore();
  c.restore();
  // 演示用的手指
  if (S.touch > 0.01) {
    const d = 50, sc = 1.25 - 0.25 * S.touch, fx = W * 0.5 + 96, fy = split + gap / 2;
    c.save(); c.globalAlpha = S.touch * 0.95; c.translate(fx, fy); c.scale(sc, sc);
    circ(c, 0, 0, d / 2, 'rgba(255,255,255,0.30)'); c.beginPath(); c.arc(0, 0, d / 2 - 0.75, 0, 7); c.strokeStyle = 'rgba(255,255,255,0.75)'; c.lineWidth = 1.5; c.stroke(); circ(c, 0, 0, d / 2 - 11, col(PAL.accent, 0.35));
    c.restore();
  }
}
function splitFit(W, H) { const k = Math.min((H - 24) / SH, (W * 0.9) / SW, 1); return { k, ox: (W - SW * k) / 2, oy: (H - SH * k) / 2 }; }

// —— 小程序接线 ——
Component({
  properties: { height: { type: Number, value: 640 } },
  data: { h: 640, scr: '' },
  lifetimes: {
    ready() {
      this.S = makeSplit({ onHaptic: () => wx.vibrateShort({ type: 'light' }) });
      this.createSelectorQuery().select('.c-sp2').boundingClientRect(r => {
        const H = this.data.height, F = splitFit(r.width, H);
        this.F = F;
        this.setData({ h: H, scr: `width: ${SW}px; height: ${SH}px; transform: translate(${F.ox}px, ${F.oy}px) scale(${F.k})` }, () => {
          this.measureRect();
          this.createSelectorQuery().select('#s2-cv').fields({ node: true }).exec(res => {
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
      this.S.step(this.now());
      this.ctx.setTransform(this.dpr, 0, 0, this.dpr, 0, 0);
      drawSplit(this.ctx, this.S, this.now());
      this.canvas.requestAnimationFrame(() => this.loop());
    },
    measureRect() { this.createSelectorQuery().select('.s2-scr').boundingClientRect(r => { if (r) this.rect = r; }).exec(); },
    pt(t) { const r = this.rect || { left: 0, top: 0 }, k = this.F.k; return [(t.clientX - r.left) / k, (t.clientY - r.top) / k]; },
    onStart(e) { this.measureRect(); if (this.ctx) this.S.down(...this.pt(e.touches[0]), this.now()); },
    onMove(e) { if (this.ctx) this.S.move(...this.pt(e.touches[0]), this.now()); },
    onEnd(e) { if (this.ctx) this.S.up(...this.pt(e.changedTouches[0]), this.now()); }
  }
})
