// Lucian UX/UI Prompt #409 · MIT License (c) 2026 Seokwoooo · https://lucianlabs.dev/uxui-prompt/#409
// 饼干 Cookie 弹窗：点「允许」饼干被咬一口、碎屑滚落，卡片缩成「谢谢你」小药丸飘走；
// 点「仅必要」饼干缩成碎屑，卡片缩成小圆点悄悄收起。之后重新出现（演示用，正式用时改成真的关掉）
// 需要基础库 2.13.0 及以上（样式里用了 CSS 变量）
const WHOLE = 'data:image/svg+xml;base64,PHN2ZyB4bWxucz0iaHR0cDovL3d3dy53My5vcmcvMjAwMC9zdmciIHZpZXdCb3g9IjAgMCA2NCA2NCI+PGRlZnM+PHJhZGlhbEdyYWRpZW50IGlkPSJkIiBjeD0iMzglIiBjeT0iMzIlIiByPSI3MiUiPjxzdG9wIG9mZnNldD0iMCIgc3RvcC1jb2xvcj0iI0Y1Q0Y4RSIvPjxzdG9wIG9mZnNldD0iLjU1IiBzdG9wLWNvbG9yPSIjRTJBOTVFIi8+PHN0b3Agb2Zmc2V0PSIxIiBzdG9wLWNvbG9yPSIjQkM3QTNBIi8+PC9yYWRpYWxHcmFkaWVudD48bWFzayBpZD0ibSIgbWFza1VuaXRzPSJ1c2VyU3BhY2VPblVzZSIgeD0iLTEwIiB5PSItMTAiIHdpZHRoPSI4NCIgaGVpZ2h0PSI4NCI+PHJlY3QgeD0iLTEwIiB5PSItMTAiIHdpZHRoPSI4NCIgaGVpZ2h0PSI4NCIgZmlsbD0iI2ZmZiIvPjwvbWFzaz48Y2xpcFBhdGggaWQ9ImMiPjxwYXRoIGQ9Ik0zMiA1QzQwIDQuNiA0Ny41IDggNTIuNiAxMy42QzU3LjggMTkuMyA2MCAyNiA1OS40IDMzLjJDNTguOCA0MSA1NS42IDQ3LjYgNDkuNiA1Mi44QzQ0IDU3LjYgMzcuNiA1OS42IDMwLjYgNTkuMkMyMyA1OC44IDE2LjQgNTUuNiAxMS42IDQ5LjhDNi44IDQ0IDQuOCAzNy40IDUuMiAzMC40QzUuNiAyMy40IDguNiAxNi44IDEzLjggMTEuOEMxOSA2LjkgMjUuMiA1LjMgMzIgNVoiLz48L2NsaXBQYXRoPjwvZGVmcz48ZyBtYXNrPSJ1cmwoI20pIj48cGF0aCBkPSJNMzIgNUM0MCA0LjYgNDcuNSA4IDUyLjYgMTMuNkM1Ny44IDE5LjMgNjAgMjYgNTkuNCAzMy4yQzU4LjggNDEgNTUuNiA0Ny42IDQ5LjYgNTIuOEM0NCA1Ny42IDM3LjYgNTkuNiAzMC42IDU5LjJDMjMgNTguOCAxNi40IDU1LjYgMTEuNiA0OS44QzYuOCA0NCA0LjggMzcuNCA1LjIgMzAuNEM1LjYgMjMuNCA4LjYgMTYuOCAxMy44IDExLjhDMTkgNi45IDI1LjIgNS4zIDMyIDVaIiBmaWxsPSJ1cmwoI2QpIi8+PGcgY2xpcC1wYXRoPSJ1cmwoI2MpIj48cGF0aCBkPSJNMzIgNUM0MCA0LjYgNDcuNSA4IDUyLjYgMTMuNkM1Ny44IDE5LjMgNjAgMjYgNTkuNCAzMy4yQzU4LjggNDEgNTUuNiA0Ny42IDQ5LjYgNTIuOEM0NCA1Ny42IDM3LjYgNTkuNiAzMC42IDU5LjJDMjMgNTguOCAxNi40IDU1LjYgMTEuNiA0OS44QzYuOCA0NCA0LjggMzcuNCA1LjIgMzAuNEM1LjYgMjMuNCA4LjYgMTYuOCAxMy44IDExLjhDMTkgNi45IDI1LjIgNS4zIDMyIDVaIiBmaWxsPSJub25lIiBzdHJva2U9IiM5RTVFMjYiIHN0cm9rZS1vcGFjaXR5PSIuMzUiIHN0cm9rZS13aWR0aD0iMyIvPjxlbGxpcHNlIGN4PSIyMiIgY3k9IjIyIiByeD0iMy4yIiByeT0iMi43MiIgZmlsbD0iIzRBMjgxNyIvPjxlbGxpcHNlIGN4PSIzOS41IiBjeT0iMTciIHJ4PSIyLjQiIHJ5PSIyLjA0IiBmaWxsPSIjNEEyODE3Ii8+PGVsbGlwc2UgY3g9IjQ0IiBjeT0iMzYiIHJ4PSIzLjAiIHJ5PSIyLjU1IiBmaWxsPSIjNEEyODE3Ii8+PGVsbGlwc2UgY3g9IjI3IiBjeT0iNDAiIHJ4PSIyLjkiIHJ5PSIyLjQ2IiBmaWxsPSIjNEEyODE3Ii8+PGVsbGlwc2UgY3g9IjE0IiBjeT0iMzIiIHJ4PSIxLjkiIHJ5PSIxLjYxIiBmaWxsPSIjNEEyODE3Ii8+PGVsbGlwc2UgY3g9IjM1IiBjeT0iNTEiIHJ4PSIxLjkiIHJ5PSIxLjYxIiBmaWxsPSIjNEEyODE3Ii8+PGVsbGlwc2UgY3g9IjUxIiBjeT0iMjUuNSIgcng9IjEuNCIgcnk9IjEuMTkiIGZpbGw9IiM0QTI4MTciLz48ZWxsaXBzZSBjeD0iMzMiIGN5PSIyOCIgcng9IjEuNiIgcnk9IjEuMzYiIGZpbGw9IiM0QTI4MTciLz48L2c+PC9nPjwvc3ZnPg=='
const BITTEN = 'data:image/svg+xml;base64,PHN2ZyB4bWxucz0iaHR0cDovL3d3dy53My5vcmcvMjAwMC9zdmciIHZpZXdCb3g9IjAgMCA2NCA2NCI+PGRlZnM+PHJhZGlhbEdyYWRpZW50IGlkPSJkIiBjeD0iMzglIiBjeT0iMzIlIiByPSI3MiUiPjxzdG9wIG9mZnNldD0iMCIgc3RvcC1jb2xvcj0iI0Y1Q0Y4RSIvPjxzdG9wIG9mZnNldD0iLjU1IiBzdG9wLWNvbG9yPSIjRTJBOTVFIi8+PHN0b3Agb2Zmc2V0PSIxIiBzdG9wLWNvbG9yPSIjQkM3QTNBIi8+PC9yYWRpYWxHcmFkaWVudD48bWFzayBpZD0ibSIgbWFza1VuaXRzPSJ1c2VyU3BhY2VPblVzZSIgeD0iLTEwIiB5PSItMTAiIHdpZHRoPSI4NCIgaGVpZ2h0PSI4NCI+PHJlY3QgeD0iLTEwIiB5PSItMTAiIHdpZHRoPSI4NCIgaGVpZ2h0PSI4NCIgZmlsbD0iI2ZmZiIvPjxjaXJjbGUgY3g9IjU1IiBjeT0iOSIgcj0iMTAiIGZpbGw9IiMwMDAiLz48Y2lyY2xlIGN4PSI2MC41IiBjeT0iMjEiIHI9IjcuMiIgZmlsbD0iIzAwMCIvPjxjaXJjbGUgY3g9IjQ1LjUiIGN5PSIzIiByPSI3IiBmaWxsPSIjMDAwIi8+PC9tYXNrPjxjbGlwUGF0aCBpZD0iYyI+PHBhdGggZD0iTTMyIDVDNDAgNC42IDQ3LjUgOCA1Mi42IDEzLjZDNTcuOCAxOS4zIDYwIDI2IDU5LjQgMzMuMkM1OC44IDQxIDU1LjYgNDcuNiA0OS42IDUyLjhDNDQgNTcuNiAzNy42IDU5LjYgMzAuNiA1OS4yQzIzIDU4LjggMTYuNCA1NS42IDExLjYgNDkuOEM2LjggNDQgNC44IDM3LjQgNS4yIDMwLjRDNS42IDIzLjQgOC42IDE2LjggMTMuOCAxMS44QzE5IDYuOSAyNS4yIDUuMyAzMiA1WiIvPjwvY2xpcFBhdGg+PC9kZWZzPjxnIG1hc2s9InVybCgjbSkiPjxwYXRoIGQ9Ik0zMiA1QzQwIDQuNiA0Ny41IDggNTIuNiAxMy42QzU3LjggMTkuMyA2MCAyNiA1OS40IDMzLjJDNTguOCA0MSA1NS42IDQ3LjYgNDkuNiA1Mi44QzQ0IDU3LjYgMzcuNiA1OS42IDMwLjYgNTkuMkMyMyA1OC44IDE2LjQgNTUuNiAxMS42IDQ5LjhDNi44IDQ0IDQuOCAzNy40IDUuMiAzMC40QzUuNiAyMy40IDguNiAxNi44IDEzLjggMTEuOEMxOSA2LjkgMjUuMiA1LjMgMzIgNVoiIGZpbGw9InVybCgjZCkiLz48ZyBjbGlwLXBhdGg9InVybCgjYykiPjxwYXRoIGQ9Ik0zMiA1QzQwIDQuNiA0Ny41IDggNTIuNiAxMy42QzU3LjggMTkuMyA2MCAyNiA1OS40IDMzLjJDNTguOCA0MSA1NS42IDQ3LjYgNDkuNiA1Mi44QzQ0IDU3LjYgMzcuNiA1OS42IDMwLjYgNTkuMkMyMyA1OC44IDE2LjQgNTUuNiAxMS42IDQ5LjhDNi44IDQ0IDQuOCAzNy40IDUuMiAzMC40QzUuNiAyMy40IDguNiAxNi44IDEzLjggMTEuOEMxOSA2LjkgMjUuMiA1LjMgMzIgNVoiIGZpbGw9Im5vbmUiIHN0cm9rZT0iIzlFNUUyNiIgc3Ryb2tlLW9wYWNpdHk9Ii4zNSIgc3Ryb2tlLXdpZHRoPSIzIi8+PGVsbGlwc2UgY3g9IjIyIiBjeT0iMjIiIHJ4PSIzLjIiIHJ5PSIyLjcyIiBmaWxsPSIjNEEyODE3Ii8+PGVsbGlwc2UgY3g9IjM5LjUiIGN5PSIxNyIgcng9IjIuNCIgcnk9IjIuMDQiIGZpbGw9IiM0QTI4MTciLz48ZWxsaXBzZSBjeD0iNDQiIGN5PSIzNiIgcng9IjMuMCIgcnk9IjIuNTUiIGZpbGw9IiM0QTI4MTciLz48ZWxsaXBzZSBjeD0iMjciIGN5PSI0MCIgcng9IjIuOSIgcnk9IjIuNDYiIGZpbGw9IiM0QTI4MTciLz48ZWxsaXBzZSBjeD0iMTQiIGN5PSIzMiIgcng9IjEuOSIgcnk9IjEuNjEiIGZpbGw9IiM0QTI4MTciLz48ZWxsaXBzZSBjeD0iMzUiIGN5PSI1MSIgcng9IjEuOSIgcnk9IjEuNjEiIGZpbGw9IiM0QTI4MTciLz48ZWxsaXBzZSBjeD0iNTEiIGN5PSIyNS41IiByeD0iMS40IiByeT0iMS4xOSIgZmlsbD0iIzRBMjgxNyIvPjxlbGxpcHNlIGN4PSIzMyIgY3k9IjI4IiByeD0iMS42IiByeT0iMS4zNiIgZmlsbD0iIzRBMjgxNyIvPjxjaXJjbGUgY3g9IjU1IiBjeT0iOSIgcj0iMTAiIGZpbGw9Im5vbmUiIHN0cm9rZT0iI0Y4RERBNiIgc3Ryb2tlLXdpZHRoPSIyLjQiLz48Y2lyY2xlIGN4PSI2MC41IiBjeT0iMjEiIHI9IjcuMiIgZmlsbD0ibm9uZSIgc3Ryb2tlPSIjRjhEREE2IiBzdHJva2Utd2lkdGg9IjIuNCIvPjxjaXJjbGUgY3g9IjQ1LjUiIGN5PSIzIiByPSI3IiBmaWxsPSJub25lIiBzdHJva2U9IiNGOEREQTYiIHN0cm9rZS13aWR0aD0iMi40Ii8+PC9nPjwvZz48L3N2Zz4='
// [x, y, 大小, 横向位移, 纵向位移, 旋转]
const CR = [[64, 13, 10, 18, 118, 230], [73, 23, 8, 34, 104, -180], [58, 6, 9, -10, 128, 260], [79, 31, 7, 42, 92, -140], [68, 10, 8, 6, 136, 200], [56, 19, 7, -22, 112, -230]]
const crumbStyle = () => CR.map((c, k) => `left: ${c[0]}px; top: ${c[1]}px; width: ${c[2]}px; height: ${c[2] * 0.85}px; ` +
  `--x: ${c[3]}px; --y: ${c[4]}px; --r: ${c[5]}deg; --d: ${1020 + k * 40}ms; --dl: ${15 + k * 25}ms;`)

Component({
  data: { phase: '', bitten: false, entering: false, fallClass: '', crumbs: crumbStyle(), wholeSrc: WHOLE, bittenSrc: BITTEN },
  lifetimes: { detached() { (this.ts || []).forEach(clearTimeout) } },
  methods: {
    later(fn, ms) { (this.ts = this.ts || []).push(setTimeout(fn, ms)) },
    onAllow() {
      if (this.data.phase) return
      wx.vibrateShort({ type: 'light' })
      this.triggerEvent('allow')
      this.setData({ phase: 'bite', bitten: true, fallClass: 'fall' })   // 咬一口，碎屑开始落
      this.later(() => this.setData({ phase: 'pill' }), 1250)
      this.later(() => this.setData({ phase: 'fly' }), 2450)
      this.later(() => this.comeBack(), 3150)
    },
    onEssential() {
      if (this.data.phase) return
      wx.vibrateShort({ type: 'light' })
      this.triggerEvent('essential')
      this.setData({ phase: 'tiny' })
      this.later(() => this.setData({ phase: 'dot' }), 560)
      this.later(() => this.setData({ phase: 'tuck' }), 1550)
      this.later(() => this.comeBack(), 2350)
    },
    comeBack() {
      this.setData({ phase: '', bitten: false, entering: true, fallClass: '' })
      this.later(() => this.setData({ entering: false }), 900)
    }
  }
})
