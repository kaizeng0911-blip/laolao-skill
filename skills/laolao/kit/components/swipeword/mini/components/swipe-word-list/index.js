// 左滑单词条：往左滑露出「收藏」「斩」两个按钮（各宽 80）；松手滑过 80 就停在打开的位置，不到就弹回。
// 拉过两个按钮之后阻力变大（0.55）；手指一口气滑过整行 60%，「斩」撑满整行并震一下，松手就斩掉（已掌握）
const OPEN = 160, COMMIT = 0.6, RESIST = 0.55
const SAMPLES = [
  ['abandon', '/əˈbændən/', 'v. 放弃；抛弃'], ['meticulous', '/məˈtɪkjələs/', 'adj. 一丝不苟的'],
  ['resilient', '/rɪˈzɪliənt/', 'adj. 有韧性的'], ['ubiquitous', '/juːˈbɪkwɪtəs/', 'adj. 无处不在的'],
  ['procrastinate', '/proʊˈkræstɪneɪt/', 'v. 拖延']
]

Component({
  data: {
    words: SAMPLES.map(([word, phonetic, meaning], id) => ({ id, word, phonetic, meaning, x: 0, cutW: 80, anim: '', armed: false, gone: false, fav: false })),
    lockY: false
  },
  lifetimes: { attached() { this.W = wx.getWindowInfo().windowWidth - 32 } },
  methods: {
    set(i, patch) {
      const d = {}
      for (const k in patch) d[`words[${i}].${k}`] = patch[k]
      this.setData(d)
    },
    place(i, x, anim, armed) {
      this.set(i, { x, anim: anim || '', armed: !!armed, cutW: Math.max(80, -x - (armed ? 0 : 80)) })
    },
    onStart(e) {
      const i = e.currentTarget.dataset.i, t = e.touches[0]
      if (this.openI !== undefined && this.openI !== i) { this.place(this.openI, 0, 'snap'); this.openI = undefined }
      this.g = { i, sx: t.clientX, sy: t.clientY, base: this.data.words[i].x, decided: false, horiz: false, armed: false }
    },
    onMove(e) {
      const g = this.g, t = e.touches[0]
      if (!g) return
      const dx = t.clientX - g.sx, dy = t.clientY - g.sy
      if (!g.decided) {
        if (Math.abs(dx) < 6 && Math.abs(dy) < 6) return
        g.decided = true; g.horiz = Math.abs(dx) > Math.abs(dy)
      }
      if (!g.horiz) return
      const raw = Math.min(0, g.base + dx)
      let x = raw
      if (-x > OPEN) x = -(OPEN + (-x - OPEN) * RESIST)   // 拉过两个按钮之后阻力变大
      const armed = -raw > this.W * COMMIT
      if (armed && !g.armed) wx.vibrateShort({ type: 'light' })
      g.armed = armed
      this.place(g.i, x, '', armed)
    },
    onEnd() {
      const g = this.g
      this.g = null
      if (!g || !g.horiz) return
      if (g.armed) return this.cut(g.i)
      const x = this.data.words[g.i].x
      if (-x > 80) { this.place(g.i, -OPEN, 'snap'); this.openI = g.i } else this.place(g.i, 0, 'snap')
    },
    onCut(e) { this.cut(e.currentTarget.dataset.i) },
    onStar(e) {
      const i = e.currentTarget.dataset.i
      wx.vibrateShort({ type: 'light' })
      this.set(i, { fav: !this.data.words[i].fav })
      this.place(i, 0, 'snap'); this.openI = undefined
    },
    cut(i) {
      wx.vibrateShort({ type: 'medium' })
      this.place(i, -this.W, 'out', true)
      this.openI = undefined
      setTimeout(() => this.set(i, { gone: true }), 200)
      setTimeout(() => {
        const id = this.data.words[i].id
        this.setData({ words: this.data.words.filter(w => w.id !== id) })
      }, 400)
    }
  }
})
