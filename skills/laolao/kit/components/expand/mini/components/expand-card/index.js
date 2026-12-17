// 弹簧参数沿用参考实现：SwiftUI spring(response, dampingFraction)
const OPEN = [0.42, 0.84], CLOSE = [0.38, 0.86], PRESS = [0.22, 0.80]
const PRESS_SCALE = 0.972, PRESS_MS = 120
const clamp = v => Math.min(1, Math.max(0, v))

Component({
  properties: { autoplay: { type: Boolean, value: false } },   // 演示用：自动循环
  data: { st: {} },
  lifetimes: {
    attached() {
      this.p = 0; this.s = 1; this.open = false; this.anims = {}
      const info = wx.getWindowInfo ? wx.getWindowInfo() : wx.getSystemInfoSync()
      this.W = info.windowWidth; this.H = 400               // 组件高度 400px，宽度跟屏幕一样
      this.k = Math.min(this.W, this.H) / 400              // 按 402 屏宽设计，等比缩放
      this.render()
      if (this.data.autoplay) this.auto = setTimeout(() => this.cycle(), 1700)
    },
    detached() { this.dead = true; clearTimeout(this.auto) }
  },
  methods: {
    render() {
      const { p, s, k, W, H } = this, pc = clamp(p), L = (a, b) => (a + (b - a) * p) * k
      const C = L(340, 362), x0 = (W - C) / 2, y0 = (H - C) / 2, inset = L(16, 6), coverY = L(80, 6)
      const headerO = 1 - Math.min(1, pc / 0.24), detailT = clamp((pc - 0.62) / 0.34)
      this.setData({ st: {
        glow: `width:${C * 0.78}px;height:${C * 0.5}px;opacity:${0.2 + 0.16 * pc};filter:blur(${38 * k}px);transform:translate(${x0 + C * 0.11}px,${y0 + C * 0.56}px)`,
        panel: `width:${C}px;height:${C}px;border-radius:${L(34, 38)}px;transform:translate(${x0}px,${y0}px) scale(${s});box-shadow:0 ${14 * k}px ${26 * k}px rgba(27,37,56,.07),0 1px 1.5px rgba(27,37,56,.05)`,
        hdr: `width:${C - 48 * k}px;font-size:${12 * k}px;opacity:${headerO};filter:blur(${2 * (1 - headerO)}px);transform:translate(${24 * k}px,${18 * k - 8 * k * pc}px)`,
        cover: `width:${C - 2 * inset}px;height:${L(152, 182)}px;border-radius:${L(20, 32)}px;transform:translate(${inset}px,${coverY}px)`,
        ttl: `font-size:${28 * k}px;transform:translate(${24 * k}px,${L(246, 204)}px) scale(${(21 + 7 * p) / 28})`,
        sum: `width:${290 * k}px;font-size:${14 * k}px;line-height:${20 * k}px;transform:translate(${24 * k}px,${L(277, 245)}px)`,
        foot: `width:${C - 48 * k}px;opacity:${Math.min(1, detailT * 1.6)};transform:translate(${24 * k}px,${C - 64 * k + 6 * k * (1 - detailT)}px)`,
        av: `width:${28 * k}px;height:${28 * k}px;margin-right:${8 * k}px`,
        name: `font-size:${13 * k}px`, time: `font-size:${11 * k}px`,
        pill: `height:${32 * k}px;padding:0 ${14 * k}px;font-size:${13 * k}px;opacity:${Math.min(1, detailT * 3)};transform:scale(${0.88 + 0.12 * detailT})`,
        x: `width:${32 * k}px;height:${32 * k}px;font-size:${18 * k}px;opacity:${detailT};pointer-events:${detailT > 0.5 ? 'auto' : 'none'};transform:translate(${C - inset - 44 * k}px,${coverY + 12 * k}px) scale(${0.8 + 0.2 * detailT})`
      } })
    },
    // 弹簧：stiffness = (2π / response)²，damping = 4π·dampingFraction / response
    spring(key, target, [resp, zeta]) {
      const a = this.anims[key] || (this.anims[key] = { v: 0 })
      a.target = target; a.K = (2 * Math.PI / resp) ** 2; a.D = 4 * Math.PI * zeta / resp
      if (a.running) return
      a.running = true; let last = Date.now()
      const step = () => {
        if (this.dead) return
        const now = Date.now(), dt = Math.min(0.032, (now - last) / 1000); last = now
        for (let i = 0; i < 4; i++) {
          const h = dt / 4
          a.v += (-a.K * (this[key] - a.target) - a.D * a.v) * h
          this[key] += a.v * h
        }
        if (Math.abs(this[key] - a.target) < 0.0005 && Math.abs(a.v) < 0.0005) {
          this[key] = a.target; a.v = 0; a.running = false; this.render(); return
        }
        this.render(); setTimeout(step, 16)
      }
      setTimeout(step, 16)
    },
    toggle() {
      this.spring('s', PRESS_SCALE, PRESS)
      setTimeout(() => {
        this.spring('s', 1, PRESS)
        this.open = !this.open
        this.spring('p', this.open ? 1 : 0, this.open ? OPEN : CLOSE)
      }, PRESS_MS)
    },
    cycle() {
      if (this.dead) return
      const willOpen = !this.open
      this.toggle()
      this.auto = setTimeout(() => this.cycle(), willOpen ? 2400 : 3100)   // 展开停 2.4 秒，收起停 3.1 秒
    },
    onTap() {
      clearTimeout(this.auto)
      wx.vibrateShort({ type: 'light' })
      this.toggle()
      if (this.data.autoplay) this.auto = setTimeout(() => this.cycle(), 3000)
    }
  }
})
