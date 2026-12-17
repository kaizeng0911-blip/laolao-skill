// Lucian UX/UI Prompt #223 · MIT License (c) 2026 Seokwoooo · https://lucianlabs.dev/uxui-prompt/#223
// 滚动叠卡。卡片用 position: sticky 粘在顶上；滚动时按后面的卡离粘住位置还有多远，算出每张卡要缩多少、暗多少
Component({
  data: {
    cards: [
      { num: '01', title: '挑一本词书', text: '从生活常用词开始，一天只学 10 个。', bg: 'linear-gradient(150deg,#9A82F5,#6C8BFA)' },
      { num: '02', title: '看图记单词', text: '每个单词配一张图，看一眼就想起来。', bg: 'linear-gradient(150deg,#F76707,#F59F00)' },
      { num: '03', title: '大声读出来', text: '跟着标准发音读，读对了会夸你。', bg: 'linear-gradient(150deg,#0CA678,#15AABF)' },
      { num: '04', title: '每天来复习', text: '快忘的单词会自动排到前面。', bg: 'linear-gradient(150deg,#E64980,#BE4BDB)' }
    ],
    scales: [1, 1, 1, 1], shades: [0, 0, 0, 0]
  },
  methods: {
    onScroll(e) {
      const off = e.detail.scrollTop, n = this.data.cards.length, head = 22 + 44, step = 330 + 24
      const scales = [], shades = []
      for (let i = 0; i < n; i++) {
        let depth = 0
        for (let j = i + 1; j < n; j++) {
          const pos = j * step - off + head
          depth += Math.max(0, Math.min(1, 1 - (pos - (14 + j * 12)) / 330))
        }
        scales.push((1 - depth * 0.06).toFixed(3)); shades.push((depth * 0.18).toFixed(3))
      }
      const covered = Math.floor((off + 6) / step)
      if (covered !== this._covered) { if (this._covered !== undefined) wx.vibrateShort({ type: 'light' }); this._covered = covered }   // 原版没有震动，这里每盖上一张卡轻震一下
      this.setData({ scales, shades })
    },
    onGo() { this.triggerEvent('start') }
  }
})
