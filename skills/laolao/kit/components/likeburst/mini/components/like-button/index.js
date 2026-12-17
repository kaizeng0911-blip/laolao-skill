// 点赞按钮：点一下爱心填满变红、先缩一下再弹回，周围炸开 8 个小点；再点取消。点赞时轻震一下
// 需要基础库 2.13.0 及以上（样式里用了 CSS 变量）
const OFF = 'data:image/svg+xml;base64,PHN2ZyB4bWxucz0iaHR0cDovL3d3dy53My5vcmcvMjAwMC9zdmciIHZpZXdCb3g9IjAgMCAyNCAyNCI+PHBhdGggZD0iTTEyIDIwLjNzLTcuNC00LjUtOS41LTlDMSA4IDIuNyA0LjYgNi4yIDQuMmMyLjItLjIgMy45LjkgNS44IDMgMS45LTIuMSAzLjYtMy4yIDUuOC0zIDMuNS40IDUuMiAzLjggMy43IDcuMS0yLjEgNC41LTkuNSA5LTkuNSA5eiIgZmlsbD0ibm9uZSIgc3Ryb2tlPSIjMTcxNzFDIiBzdHJva2Utd2lkdGg9IjEuOCIgc3Ryb2tlLWxpbmVqb2luPSJyb3VuZCIvPjwvc3ZnPg=='
const ON = 'data:image/svg+xml;base64,PHN2ZyB4bWxucz0iaHR0cDovL3d3dy53My5vcmcvMjAwMC9zdmciIHZpZXdCb3g9IjAgMCAyNCAyNCI+PHBhdGggZD0iTTEyIDIwLjNzLTcuNC00LjUtOS41LTlDMSA4IDIuNyA0LjYgNi4yIDQuMmMyLjItLjIgMy45LjkgNS44IDMgMS45LTIuMSAzLjYtMy4yIDUuOC0zIDMuNS40IDUuMiAzLjggMy43IDcuMS0yLjEgNC41LTkuNSA5LTkuNSA5eiIgZmlsbD0iI0Y0MDA1MSIgc3Ryb2tlPSIjRjQwMDUxIiBzdHJva2Utd2lkdGg9IjEuOCIgc3Ryb2tlLWxpbmVqb2luPSJyb3VuZCIvPjwvc3ZnPg=='
const rand = (a, b) => a + Math.random() * (b - a)

Component({
  data: { liked: false, count: 128, popping: false, bursting: false, dots: [], off: OFF, on: ON },
  methods: {
    onTap() {
      const liked = !this.data.liked
      this.setData({ liked, count: this.data.count + (liked ? 1 : -1) })
      if (!liked) return
      wx.vibrateShort({ type: 'light' })
      // 每次都重新随机方向、远近、大小，看起来更自然
      const dots = Array.from({ length: 8 }, (_, i) => {
        const ang = (i / 8) * Math.PI * 2 + rand(-0.35, 0.35), dist = 20 * rand(0.8, 1.45), size = 2.5 * rand(0.7, 1.35)
        return `width: ${size}px; height: ${size}px; left: ${-size / 2}px; top: ${-size / 2}px; ` +
          `--px: ${(Math.cos(ang) * dist).toFixed(1)}px; --py: ${(Math.sin(ang) * dist).toFixed(1)}px; ` +
          `--pe: ${rand(0.3, 0.8).toFixed(2)}; --pdur: ${Math.round(rand(480, 680))}ms; --pdelay: ${Math.round(rand(0, 60))}ms;`
      })
      // 先去掉动画的 class，下一帧再加回来，连点时每次都能重新播
      this.setData({ popping: false, bursting: false, dots }, () => {
        setTimeout(() => this.setData({ popping: true, bursting: true }), 16)
      })
      clearTimeout(this.t)
      this.t = setTimeout(() => this.setData({ bursting: false, popping: false }), 800)
    }
  }
})
