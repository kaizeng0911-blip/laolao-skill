// Lucian UX/UI Prompt #428 · MIT License (c) 2026 Seokwoooo · https://lucianlabs.dev/uxui-prompt/#428
// 信封留言表单：发送后整张表单折成信封，封盖合上、盖一枚爱心火漆，信封飞走，原地出现「已发送」。
// 空着就发，表单左右晃一下。正式用时在 onSend 里用 wx.request 把内容发给你的接口
Component({
  data: { name: '', email: '', msg: '', stage: 'form', bad: false, err0: false, err1: false, err2: false },
  lifetimes: { detached() { (this.ts || []).forEach(clearTimeout) } },
  methods: {
    later(fn, ms) { (this.ts = this.ts || []).push(setTimeout(fn, ms)) },
    onInput(e) { this.setData({ [e.currentTarget.dataset.k]: e.detail.value }) },
    onSend() {
      if (this.data.stage !== 'form') return
      const { name, email, msg } = this.data
      const err0 = !name.trim(), err1 = !/^[^\s@]+@[^\s@]+\.[^\s@]{2,}$/.test(email.trim()), err2 = msg.trim().length < 2
      const bad = err0 || err1 || err2
      this.setData({ err0, err1, err2, bad: false })
      if (bad) {
        wx.nextTick(() => this.setData({ bad: true }))   // 先摘掉再加回去，让晃动每次都重播
        wx.vibrateLong()                                  // 原版没有震动，这里出错时长震一下
        return
      }
      this.setData({ stage: 'busy' })
      this.later(() => this.setData({ stage: 'fold' }), 450)
      this.later(() => wx.vibrateShort({ type: 'light' }), 1450)   // 火漆盖上时轻震一下
      this.later(() => this.setData({ stage: 'fly' }), 1900)
      this.later(() => this.setData({ stage: 'sent' }), 2550)
    },
    onAgain() {
      (this.ts || []).forEach(clearTimeout); this.ts = []
      this.setData({ name: '', email: '', msg: '', stage: 'form', bad: false, err0: false, err1: false, err2: false })
    }
  }
})
