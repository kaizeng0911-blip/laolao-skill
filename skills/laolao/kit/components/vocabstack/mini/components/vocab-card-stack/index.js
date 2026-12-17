// Lucian UX/UI Prompt #422 · MIT License (c) 2026 Seokwoooo · https://lucianlabs.dev/uxui-prompt/#422
// 单词卡片堆：最上面一张单词卡，后面叠两张。每隔几秒最上面那张歪一下飞走，下一张弹上来，熟练度星星一颗颗亮起；
// 也能直接拖着划走（跟手倾斜，后面那张跟着往前凑）。手指按着时暂停自动翻
const WORDS = [
  ['serendipity', '/ˌserənˈdɪpəti/', 'n. 意外发现美好事物的运气', 'Meeting you was pure serendipity.', '名词', '#7B61FF', 2],
  ['resilient', '/rɪˈzɪliənt/', 'adj. 有韧性的；能很快恢复的', 'Kids are more resilient than we think.', '形容词', '#0EA5E9', 4],
  ['procrastinate', '/proʊˈkræstɪneɪt/', 'v. 拖延', "Don't procrastinate — start today.", '动词', '#F97316', 3],
  ['ubiquitous', '/juːˈbɪkwɪtəs/', 'adj. 无处不在的', 'Phones are ubiquitous now.', '形容词', '#14B8A6', 5]
]
const DEPTH = [[0, 1, 1], [12, 0.94, 1], [24, 0.88, 1], [24, 0.86, 0]]

Component({
  data: { cards: [] },
  lifetimes: {
    attached() { this.order = WORDS.map((_, i) => i); this.pose = { dx: 0, dy: 0 }; this.render(true); this.schedule() },
    detached() { clearTimeout(this.auto); clearTimeout(this.t) }
  },
  methods: {
    render(lit) {
      const { dx, dy } = this.pose, pull = Math.min(1, Math.abs(dx) / 140)
      const cards = WORDS.map((w, idx) => {
        const d = this.order.indexOf(idx), p = DEPTH[Math.min(d, 3)], fly = idx === this.flying
        const top = d === 0 && !fly
        return {
          word: w[0], phonetic: w[1], meaning: w[2], example: w[3], tag: w[4], color: w[5], soft: w[5] + '1F', level: w[6],
          top, fly, drag: top && this.dragging, lit: d === 0 && (lit || this.data.cards.length === 0 ? true : this.litNow === idx),
          x: fly ? `${this.flyDir * 130}%` : top ? `${dx}px` : '0px',
          y: (d === 1 ? p[0] - 12 * pull : fly ? -14 : p[0]) + (top ? dy : 0),
          r: fly ? this.flyDir * 14 : top ? dx / 18 : 0,
          s: d === 1 ? p[1] + 0.06 * pull : fly ? 1 : p[1],
          o: fly ? 0 : p[2], z: fly ? 12 : 10 - d
        }
      })
      this.setData({ cards })
    },
    schedule() { clearTimeout(this.auto); if (!this.dragging) this.auto = setTimeout(() => this.next(-1, false), 3200) },
    next(dir, byUser) {
      if (this.flying !== undefined) return
      if (byUser) wx.vibrateShort({ type: 'light' })
      this.flyDir = dir; this.flying = this.order[0]
      this.order.push(this.order.shift())
      this.pose = { dx: 0, dy: 0 }
      this.litNow = this.order[0]
      this.render()
      this.t = setTimeout(() => { this.flying = undefined; this.render(); this.schedule() }, 460)
    },
    onStart(e) { const t = e.touches[0]; this.g = { x: t.clientX, y: t.clientY, lx: t.clientX, lt: e.timeStamp, v: 0 }; this.dragging = true; clearTimeout(this.auto) },
    onMove(e) {
      if (!this.g) return
      const t = e.touches[0]
      this.g.v = (t.clientX - this.g.lx) / Math.max(1, e.timeStamp - this.g.lt); this.g.lx = t.clientX; this.g.lt = e.timeStamp
      this.pose = { dx: t.clientX - this.g.x, dy: (t.clientY - this.g.y) * 0.25 }
      this.render()
    },
    onEnd() {
      const g = this.g; this.g = null; this.dragging = false
      if (!g) return
      if (Math.abs(this.pose.dx) > 80 || Math.abs(g.v) > 0.6) this.next(this.pose.dx < 0 ? -1 : 1, true)
      else { this.pose = { dx: 0, dy: 0 }; this.render(); this.schedule() }
    }
  }
})
