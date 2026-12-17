// Lucian UX/UI Prompt #061 · MIT License (c) 2026 Seokwoooo · https://lucianlabs.dev/uxui-prompt/#061
// 缩略图放大查看。小程序里用 wx.createAnimation 让查看器从缩略图的位置长到整张卡片（0.52 秒），双击放大 2 倍，
// 横着划超过 70 换照片，往下拖超过 110 关掉。正式用时把 photos 换成你的真实图片地址
Component({
  data: {
    photos: [
      { title: '城山日出峰', subtitle: '第 1 天 · 早上', src: '/images/p1.jpg' },
      { title: '挟才海滩', subtitle: '第 2 天 · 下午', src: '/images/p2.jpg' },
      { title: '山茶花小路', subtitle: '第 2 天 · 傍晚', src: '/images/p3.jpg' },
      { title: '汉拿山山脊', subtitle: '第 3 天 · 清晨', src: '/images/p4.jpg' }
    ],
    cur: -1, ready: false, zoom: 1, scrim: 1, anim: null, viewStyle: ''
  },
  methods: {
    rectOf(i, cb) {
      const q = wx.createSelectorQuery().in(this)
      q.select('.c-lb').boundingClientRect()
      q.select('.lb-th' + i).boundingClientRect()
      q.exec(([box, t]) => cb({ l: t.left - box.left, t: t.top - box.top, w: t.width, h: t.height }))
    },
    morph(from, to, done) {
      const ease = 'cubic-bezier(.2,.8,.2,1)'
      this.setData({ viewStyle: `left:${from.l}px;top:${from.t}px;width:${from.w}px;height:${from.h}px;border-radius:${from.r}px;` })
      setTimeout(() => {
        const a = wx.createAnimation({ duration: 520, timingFunction: ease })
        a.left(to.l).top(to.t).width(to.w).height(to.h).step()
        this.setData({ anim: a.export(), viewStyle: this.data.viewStyle.replace(/border-radius:\d+px/, `border-radius:${to.r}px`) + 'transition:border-radius .52s;' })
        setTimeout(done, 520)
      }, 30)
    },
    onOpen(e) {
      const i = +e.currentTarget.dataset.i
      wx.vibrateShort({ type: 'light' })   // 原版没有震动，这里放大和换照片时轻震一下
      this.rectOf(i, r => {
        this.setData({ cur: i, zoom: 1, scrim: 1 })
        this.morph({ ...r, r: 18 }, { l: 0, t: 0, w: 340, h: 480, r: 30 }, () => this.setData({ ready: true }))
      })
    },
    onClose() {
      const i = this.data.cur
      if (i < 0) return
      this.setData({ ready: false, zoom: 1, scrim: 0 })
      this.rectOf(i, r => this.morph({ l: 0, t: 0, w: 340, h: 480, r: 30 }, { ...r, r: 18 }, () => this.setData({ cur: -1, anim: null, viewStyle: '' })))
    },
    go(d) {
      const n = this.data.photos.length
      wx.vibrateShort({ type: 'light' })
      this.setData({ cur: (this.data.cur + d + n) % n, zoom: 1 })
    },
    onStart(e) {
      const now = Date.now()
      if (now - (this._lastTap || 0) < 300) { this.setData({ zoom: this.data.zoom > 1 ? 1 : 2 }); this._lastTap = 0; return }
      this._lastTap = now
      this._x = e.touches[0].clientX; this._y = e.touches[0].clientY; this._mode = ''
    },
    onMove(e) {
      if (this.data.zoom > 1) return
      const dx = e.touches[0].clientX - this._x, dy = e.touches[0].clientY - this._y
      if (!this._mode && Math.hypot(dx, dy) > 6) this._mode = Math.abs(dy) > Math.abs(dx) ? 'down' : 'side'
      this._dx = dx; this._dy = dy
      if (this._mode === 'down') this.setData({ scrim: Math.max(0.2, 1 - Math.max(0, dy) / 300) })
    },
    onEnd() {
      const m = this._mode; this._mode = ''
      if (m === 'down' && this._dy > 110) { this.onClose(); return }
      if (m === 'side' && Math.abs(this._dx) > 70) this.go(this._dx < 0 ? 1 : -1)
      this.setData({ scrim: 1 })
    }
  }
})
