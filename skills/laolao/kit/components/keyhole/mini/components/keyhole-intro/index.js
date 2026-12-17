// Lucian UX/UI Prompt #340 · MIT License (c) 2026 Seokwoooo · https://lucianlabs.dev/uxui-prompt/#340
// 钥匙孔转场。滚动层是透明的 scroll-view，按滚动进度在 2d 画布上重画挖了钥匙孔的门（小程序画布没有模糊，门不变糊，只淡出）
Component({
  properties: { title: { type: String, value: '门后的夜晚' }, subtitle: { type: String, value: '第 3 单元 · Night 夜晚的单词' } },
  data: { o: 0, dOp: 1, ho: 1, stars: Array.from({ length: 26 }, (_, i) => ({ i, x: (Math.random() * 100).toFixed(1), y: (Math.random() * 60).toFixed(1), d: (Math.random() * 2).toFixed(2) })) },
  lifetimes: {
    ready() {
      this.createSelectorQuery().in(this).select('#khDoor').fields({ node: true }).exec(([r]) => {
        const c = r.node, dpr = wx.getWindowInfo().pixelRatio
        c.width = 340 * dpr; c.height = 330 * dpr
        this.g = c.getContext('2d'); this.g.scale(dpr, dpr)
        this.draw(0)
      })
    }
  },
  methods: {
    onScroll(e) {
      const p = Math.min(1, Math.max(0, e.detail.scrollTop / (e.detail.scrollHeight - 330)))
      this.draw(p)
      const inside = p > 0.98
      if (inside && !this.entered) wx.vibrateShort({ type: 'medium' })   // 原版没有震动，这里滑进门里时震一下
      this.entered = inside
      this.setData({ o: Math.max(0, (p - 0.65) / 0.35).toFixed(2), dOp: (1 - Math.max(0, p - 0.7) / 0.3).toFixed(2), ho: Math.max(0, 1 - p * 5).toFixed(2) })
    },
    draw(p) {
      const g = this.g; if (!g) return
      const k = 1 + p * p * 24, cx = 170, cy = 140, r = 22 * k, w1 = 9 * k, w2 = 20 * k, h = 52 * k
      g.clearRect(0, 0, 340, 330)
      g.globalCompositeOperation = 'source-over'; g.fillStyle = '#8C5A3C'; g.fillRect(0, 0, 340, 330)
      g.globalCompositeOperation = 'destination-out'   // 挖掉钥匙孔（圆和梯形重叠处也只挖一次）
      g.beginPath()
      g.moveTo(cx + r, cy); g.arc(cx, cy, r, 0, Math.PI * 2)
      g.moveTo(cx - w1, cy + r * 0.6); g.lineTo(cx - w2, cy + r * 0.6 + h); g.lineTo(cx + w2, cy + r * 0.6 + h); g.lineTo(cx + w1, cy + r * 0.6); g.closePath()
      g.fillStyle = '#000'; g.fill()
    }
  }
})
