// Lucian UX/UI Prompt #311 · MIT License (c) 2026 Seokwoooo · https://lucianlabs.dev/uxui-prompt/#311
// 活动弹窗：三张横幅自动轮播、也能拖；点「今天不再显示」弹窗缩进右下角的礼物按钮，旁边冒出「明天见～」，点礼物按钮能再看一次。
// 今天关过的日期存在本地（wx.setStorageSync），今天打开就不再弹
const KEY = 'eventPopupHiddenDay'
const today = () => { const d = new Date(); return d.getFullYear() + '-' + (d.getMonth() + 1) + '-' + d.getDate() }
Component({
  data: {
    off: false, cur: 0, dx: 0, dragging: false, bye: false, bump: false,
    banners: [
      { tag: '年终大促', title: '全场低至 3 折', sub: '12 月 12 日 – 12 月 18 日', bg: 'linear-gradient(150deg, #F97316, #E11D48)' },
      { tag: '新人首单', title: '85 折券 + 包邮', sub: '注册就能领', bg: 'linear-gradient(150deg, #6366F1, #A855F7)' },
      { tag: 'App 专享', title: '每天上午 10 点秒杀', sub: '打开提醒，别错过', bg: 'linear-gradient(150deg, #0EA5E9, #14B8A6)' }
    ]
  },
  lifetimes: {
    attached() { this.setData({ off: wx.getStorageSync(KEY) === today() }); this.arm() },
    detached() { clearTimeout(this.auto); clearTimeout(this.t1); clearTimeout(this.t2) }
  },
  methods: {
    arm() { clearTimeout(this.auto); if (this.data.off) return; this.auto = setTimeout(() => this.go(this.data.cur + 1), 2800) },
    go(i) { const n = this.data.banners.length; this.setData({ cur: (i + n) % n, dx: 0 }); this.arm() },
    onStart(e) { clearTimeout(this.auto); this.x0 = e.touches[0].clientX; this.setData({ dragging: true }) },
    onMove(e) { this.setData({ dx: e.touches[0].clientX - this.x0 }) },
    onEnd() { const d = this.data.dx; this.setData({ dragging: false }); if (d < -40) this.go(this.data.cur + 1); else if (d > 40) this.go(this.data.cur - 1); else { this.setData({ dx: 0 }); this.arm() } },
    hide(isToday) {
      wx.vibrateShort({ type: 'light' })   // 原版没有震动，这里收起时轻震一下
      clearTimeout(this.auto)
      this.setData({ off: true, bump: false })
      if (isToday) wx.setStorageSync(KEY, today())
      this.t1 = setTimeout(() => {
        this.setData({ bump: true, bye: isToday })
        if (isToday) this.t2 = setTimeout(() => this.setData({ bye: false }), 2200)
      }, 520)
    },
    onToday() { this.hide(true) },
    onClose() { this.hide(false) },
    onGift() { wx.vibrateShort({ type: 'light' }); this.setData({ off: false, bye: false }); this.arm() }
  }
})
