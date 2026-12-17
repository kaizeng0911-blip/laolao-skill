// Lucian UX/UI Prompt #180 · MIT License (c) 2026 Seokwoooo · https://lucianlabs.dev/uxui-prompt/#180
// 盖章打卡。每点一次盖下一个章，三个盖满后再点就重来
Component({
  data: { done: 1, fresh: false, steps: [{ name: '背单词', seal: '单词' }, { name: '练听力', seal: '听力' }, { name: '做复习', seal: '复习' }], labels: ['完成听力，盖章', '完成复习，盖章', '三项都完成了 · 重来'] },
  methods: {
    next() {
      const d = this.data.done === 3 ? 1 : this.data.done + 1
      wx.vibrateShort({ type: d === 3 ? 'heavy' : 'medium' })   // 原版没有震动，这里盖章时“咚”一下，盖满时重一点
      this.setData({ done: d, fresh: false })
      if (d > 1) wx.nextTick(() => this.setData({ fresh: true }))   // 先去掉再加上 land，动画才会重放
    }
  }
})
