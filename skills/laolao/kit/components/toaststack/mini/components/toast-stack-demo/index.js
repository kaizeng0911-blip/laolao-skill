// Lucian UX/UI Prompt #435 · MIT License (c) 2026 Seokwoooo · https://lucianlabs.dev/uxui-prompt/#435
// 堆叠提示条：点「保存」从下面弹出提示条、细进度条慢慢缩短；多点几次叠成一摞（最多 3 张）。
// 长按这摞提示条展开成一列、倒计时暂停；往旁边一甩或点 × 关掉；点「撤销」原地变成「已撤销」
const H = 56, GAP = 8, LIFE = 4500, MAX = 3

Component({
  data: { toasts: [], open: false },
  lifetimes: {
    attached() { this.list = []; this.id = 0; this.tick = setInterval(() => this.step(), 50) },
    detached() { clearInterval(this.tick) }
  },
  methods: {
    // 每 50 毫秒扣一点时间、重新排位置；展开时暂停
    step() {
      if (!this.list.length) return
      if (!this.data.open) this.list.forEach(t => { t.left -= 50 })
      this.list.filter(t => t.left <= 0).forEach(t => this.remove(t.id))
      this.render()
    },
    render() {
      const n = this.list.length, open = this.data.open
      this.setData({
        toasts: this.list.map((t, k) => {
          const i = n - 1 - k
          return {
            id: t.id, undone: t.undone, x: t.x, drag: t.drag,
            y: t.entering ? 84 : open ? -i * (H + GAP) : -i * 11,
            s: t.entering ? 0.9 : open ? 1 : 1 - i * 0.055,
            o: t.entering ? 0 : (i < MAX ? 1 : 0) * Math.max(0.35, 1 - Math.abs(t.x) / 320),
            z: 20 - i, back: !open && i > 0, pct: Math.max(0, t.left / (t.undone ? 2000 : LIFE) * 100)
          }
        })
      })
    },
    onSave() {
      wx.vibrateShort({ type: 'light' })
      const t = { id: ++this.id, left: LIFE, undone: false, x: 0, entering: true }
      this.list.push(t)
      if (this.list.length > MAX) this.list.shift()
      this.render()
      setTimeout(() => { t.entering = false; this.render() }, 30)    // 下一帧从下面弹上来
    },
    find(id) { return this.list.find(t => t.id === id) },
    remove(id) { this.list = this.list.filter(t => t.id !== id); this.render() },
    onUndo(e) { const t = this.find(e.currentTarget.dataset.id); if (t && !t.undone) { t.undone = true; t.left = 2000; this.render() } },
    onX(e) { this.remove(e.currentTarget.dataset.id) },
    onOpen() { this.setData({ open: true }); this.render() },
    onClose() { if (this.data.open) { this.setData({ open: false }); this.render() } },
    onStart(e) { const t = this.find(e.currentTarget.dataset.id); if (!t) return; this.g = { t, x0: e.touches[0].clientX, hist: [[e.touches[0].clientX, e.timeStamp]] }; t.drag = true },
    onMove(e) {
      if (!this.g) return
      const x = e.touches[0].clientX
      this.g.t.x = x - this.g.x0
      this.g.hist.push([x, e.timeStamp]); if (this.g.hist.length > 5) this.g.hist.shift()
      this.render()
    },
    onEnd() {
      const g = this.g; this.g = null
      if (!g) return
      const a = g.hist[0], b = g.hist[g.hist.length - 1], v = b[1] > a[1] ? (b[0] - a[0]) / (b[1] - a[1]) : 0
      g.t.drag = false
      if (Math.abs(g.t.x) > 80 || Math.abs(v) > 0.6) {
        wx.vibrateShort({ type: 'light' })
        g.t.x = ((Math.abs(v) > 0.6 ? v : g.t.x) > 0 ? 1 : -1) * 380
        this.render()
        setTimeout(() => this.remove(g.t.id), 240)
      } else { g.t.x = 0; this.render() }
    }
  }
})
