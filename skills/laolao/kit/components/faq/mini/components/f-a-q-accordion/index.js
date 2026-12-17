// Lucian UX/UI Prompt #424 · MIT License (c) 2026 Seokwoooo · https://lucianlabs.dev/uxui-prompt/#424
// FAQ 折叠问答：点问题，答案顺滑展开，加号的竖线转着躺平变成减号；一次只开一个
Component({
  properties: {
    items: { type: Array, value: [
      { q: '可以免费试用吗？', a: '可以，所有功能都能免费用 14 天，不用绑定银行卡。' },
      { q: '随时能退订吗？', a: '在「设置」里一键退订，已经付过的时间照常用到期。' },
      { q: '能和家人一起用吗？', a: '家庭版最多 6 个人共用，每个人的进度分开记。' },
      { q: '我的数据安全吗？', a: '所有数据都加密保存，每天自动备份一次。' }
    ] }
  },
  data: { open: -1 },
  methods: {
    onTap(e) {
      const i = e.currentTarget.dataset.i
      wx.vibrateShort({ type: 'light' })   // 原版没有震动，这里开合时轻轻点一下
      this.setData({ open: this.data.open === i ? -1 : i })
    }
  }
})
