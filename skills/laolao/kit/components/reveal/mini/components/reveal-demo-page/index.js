// Lucian UX/UI Prompt #219 · MIT License (c) 2026 Seokwoooo · https://lucianlabs.dev/uxui-prompt/#219
// 圆形扩散深色模式：点右上角的太阳，深色页面从按钮位置画圆扩散盖满整页；再点从同一个地方收回去。
// 小程序里的折线图换成了柱状图；正式用时在 onToggle 里切换页面主题并存起来
Component({
  data: { on: false, cx: 300, cy: 30, bars: [30, 42, 26, 48, 55, 50, 78] },
  methods: {
    onToggle(e) {
      // 圆心放在按下的那个按钮中间（换算到组件内部坐标）
      wx.createSelectorQuery().in(this).select('.c-reveal').boundingClientRect(r => {
        const t = e.currentTarget
        this.setData({ cx: Math.round(t.offsetLeft + 16), cy: Math.round(t.offsetTop + 16), on: !this.data.on })
        wx.vibrateShort({ type: 'light' })   // 原版没有震动，这里切换时轻震一下
        this.triggerEvent('change', { dark: !this.data.on })
      }).exec()
    }
  }
})
