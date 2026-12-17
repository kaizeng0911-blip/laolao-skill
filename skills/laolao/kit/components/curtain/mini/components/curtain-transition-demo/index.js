// Lucian UX/UI Prompt #321 · MIT License (c) 2026 Seokwoooo · https://lucianlabs.dev/uxui-prompt/#321
// 幕布转场。phase 依次是 is-cover（幕布升起盖住）→ is-cover is-hide（换内容）→ is-lift（掀走，新内容依次升起）
Component({
  data: {
    pages: [{ name: '单词', title: '每天十分钟\n记住 10 个新词', kicker: '今日任务' }, { name: '听力', title: '跟着对话\n练耳朵', kicker: '听力练习' }, { name: '我的', title: '已经连续\n学习 12 天', kicker: '学习记录' }],
    cur: 0, marker: 0, phase: '', label: '', mkL: 3, mkW: 0
  },
  lifetimes: {
    ready() { this.createSelectorQuery().in(this).selectAll('.ct-ln').boundingClientRect().select('.ct-ls').boundingClientRect().exec(([ls, box]) => { this.tabs = ls.map(r => ({ l: r.left - box.left, w: r.width })); this.mark(0) }) },
    detached() { (this.ts || []).forEach(clearTimeout) }
  },
  methods: {
    mark(i) { const t = this.tabs && this.tabs[i]; if (t) this.setData({ marker: i, mkL: t.l, mkW: t.w }) },
    later(fn, ms) { this.ts = this.ts || []; this.ts.push(setTimeout(fn, ms)) },
    onTap(e) {
      const i = +e.currentTarget.dataset.i
      if (i === this.data.cur || this.busy) return
      wx.vibrateShort({ type: 'light' })   // 原版没有震动，这里点菜单换页时轻震一下
      this.busy = true; this.mark(i)
      this.setData({ label: this.data.pages[i].name, phase: 'is-cover' })
      this.later(() => {
        this.setData({ cur: i, phase: 'is-cover is-hide' })
        this.later(() => {
          this.setData({ phase: 'is-lift is-hide' })
          this.later(() => this.setData({ phase: 'is-lift' }), 30)
          this.later(() => { this.setData({ phase: '' }); this.busy = false }, 600)
        }, 380)
      }, 520)
    }
  }
})
