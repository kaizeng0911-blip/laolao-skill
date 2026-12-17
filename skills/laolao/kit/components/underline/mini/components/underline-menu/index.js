// Lucian UX/UI Prompt #373 · MIT License (c) 2026 Seokwoooo · https://lucianlabs.dev/uxui-prompt/#373
// 五种下划线。手机上没有悬停，点一下亮起那一种下划线
Component({
  data: { on: -1, links: [{ t: '首页', s: '从左划过' }, { t: '单词', s: '中间展开' }, { t: '听力', s: '变成波浪' }, { t: '口语', s: '两条交叉' }, { t: '我的', s: '圆点拉长' }] },
  methods: {
    onTap(e) {
      const i = +e.currentTarget.dataset.i
      wx.vibrateShort({ type: 'light' })   // 原版没有震动，这里选中时轻震一下
      this.setData({ on: i })
      this.triggerEvent('select', { index: i })
    }
  }
})
