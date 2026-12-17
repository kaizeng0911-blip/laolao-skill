// Lucian UX/UI Prompt #113 · MIT License (c) 2026 Seokwoooo · https://lucianlabs.dev/uxui-prompt/#113
// 像素画板。按住拖时按坐标算是哪一格，第一下决定这一笔是涂还是擦
const INITIAL = [10, 11, 12, 13, 17, 22, 25, 30, 33, 38, 41, 46, 50, 51, 52, 53]
const fresh = () => Array.from({ length: 64 }, (_, i) => INITIAL.includes(i))
Component({
  data: { cells: fresh(), count: INITIAL.length },
  lifetimes: { ready() { this.createSelectorQuery().in(this).select('.pb-grid').boundingClientRect(r => { this.box = r }).exec() } },
  methods: {
    // 格子区域去掉 5 的白边和 2 的内边距，再按 8 等分算行列
    at(t) { const b = this.box; if (!b) return -1; const step = (b.width - 14) / 8, c = Math.floor((t.clientX - b.left - 7) / step), r = Math.floor((t.clientY - b.top - 7) / step); return c >= 0 && c < 8 && r >= 0 && r < 8 ? r * 8 + c : -1 },
    set(i) {
      if (i < 0 || this.data.cells[i] === this.draw) return
      wx.vibrateShort({ type: 'light' })   // 原版没有震动，这里每改一格轻震一下
      this.setData({ ['cells[' + i + ']']: this.draw, count: this.data.count + (this.draw ? 1 : -1) })
    },
    onStart(e) { const i = this.at(e.touches[0]); if (i < 0) return; this.draw = !this.data.cells[i]; this.set(i) },
    onMove(e) { if (this.draw !== undefined) this.set(this.at(e.touches[0])) },
    onEnd() { this.draw = undefined },
    reset() { wx.vibrateShort({ type: 'medium' }); this.setData({ cells: fresh(), count: INITIAL.length }) }
  }
})
