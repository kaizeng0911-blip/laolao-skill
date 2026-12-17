// Lucian UX/UI Prompt #447 · MIT License (c) 2026 Seokwoooo · https://lucianlabs.dev/uxui-prompt/#447
// 昼夜开关：点一下，太阳滚过去变成带陨石坑的月亮，蓝天染成深蓝夜空，云沉下去、星星落下来一闪一闪。
// 正式用时在 onTap 里把主题存起来（wx.setStorageSync），再切换页面的配色
Component({
  properties: { night: { type: Boolean, value: false } },
  data: {
    stars: [[9, 9, 6], [38, 6, 5], [24, 31, 5], [57, 23, 4], [6, 30, 2.6], [49, 41, 2.2], [67, 9, 2.6], [35, 50, 2], [75, 37, 2]],
    back: [[34, 46, 18], [58, 36, 20], [86, 40, 18], [110, 28, 21], [132, 40, 18]],
    front: [[22, 60, 16], [46, 52, 18], [74, 56, 18], [98, 46, 19], [124, 54, 19]]
  },
  methods: {
    onTap() {
      const night = !this.data.night
      wx.vibrateShort({ type: 'light' })   // 原版没有震动，这里切换时轻震一下
      this.setData({ night })
      this.triggerEvent('change', { night })
    }
  }
})
