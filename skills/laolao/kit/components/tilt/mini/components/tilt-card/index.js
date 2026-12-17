// 卡片悬停倾斜：手指按住拖，卡片朝手指那一侧压下去（最多 12°），手指处有一团柔光；松手后 1 秒慢慢放平。按下时轻震一下
const MAX = 12

Component({
  data: { rx: 0, ry: 0, gx: 50, gy: 50, lit: false, follow: false },
  methods: {
    onStart(e) {
      wx.vibrateShort({ type: 'light' })
      this.createSelectorQuery().select('.t-tilt').boundingClientRect(r => {
        this.rect = r
        this.aim(e.touches[0])
      }).exec()
      this.setData({ lit: true, follow: true })
    },
    onMove(e) { this.aim(e.touches[0]) },
    onEnd() { this.setData({ rx: 0, ry: 0, lit: false, follow: false }) },
    aim(t) {
      const r = this.rect
      if (!r || !t) return
      const px = Math.min(1, Math.max(0, (t.clientX - r.left) / r.width))
      const py = Math.min(1, Math.max(0, (t.clientY - r.top) / r.height))
      this.setData({
        rx: +((0.5 - py) * 2 * MAX).toFixed(2), ry: +((px - 0.5) * 2 * MAX).toFixed(2),
        gx: +(px * 100).toFixed(1), gy: +(py * 100).toFixed(1)
      })
    }
  }
})
