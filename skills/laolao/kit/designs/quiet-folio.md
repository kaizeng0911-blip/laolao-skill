---
version: alpha
name: Quiet Folio
description: "安静的经典书阅读风：纯白（#FFFFFD）像书页，正文全用优雅的书籍衬线体（Garamond / 思源宋体），说明用意大利斜体；首字下沉成一个超大的衬线数字；装饰只有细线描的卡其金徽章插画（#C9BB92，盾形里一座小屋 + 放射光 + 水波）；强调色是灰湖蓝（#669BB2）——顶部章节选择、'Continue'、'See all'、今天的柱子；标注用小号湖蓝上标字母；划线高亮是淡米黄底（#F3ECD1）；全大写宽字距的小标题（'ON THE SHELF''THIS WEEK'）。"
colors:
  page: "#FFFFFD"
  field: "#F5F8F5"
  rule: "#E4E2D8"
  ink: "#2A2A28"
  secondary: "#6E6E68"
  muted: "#A8A69E"
  lake: "#669BB2"
  lake-light: "#A2D0DC"
  khaki: "#C9BB92"
  khaki-deep: "#A49871"
  highlight: "#F3ECD1"
---

# Design System: Quiet Folio (iOS)

本文所有尺寸都是 iOS pt，按 402pt 宽的手机量取，阴影是目测；390–393pt 宽时数值不变，430–440pt 宽时只把正文字号放大一档。这份文件描述的是一种风格，参考截图里的内容、文案、数字和书名都只是例子，换成任何产品都照同样的方式处理。

## 1. Visual Theme & Atmosphere

Quiet Folio 像一本排得很讲究的老版书：纯白（`#FFFFFD`）就是书页，界面几乎没有"控件感"，只有字。

正文全用书籍衬线体（Garamond 一类），字号大（22pt）、行距松；段首首字下沉成一个超大的衬线数字（章节号）或字母；斜体用于日期、副标题、作者名和说明（"Thursday, the third of December""Economy · page 14 of 312"）。

装饰只有细线描插画：卡其金（`#C9BB92`）细线画的盾形徽章——里面一座小屋、树、放射的光、几道水波；书单里每本书一个小盾形图标。

强调色是灰湖蓝（`#669BB2`）：顶栏中间的章节选择"Walden 1 ⌄"、"Continue ›"、"See all 14"、"Book IV"、今天那根柱子、批注上标字母。划线的句子用淡米黄底（`#F3ECD1`）高亮。

小标题全大写宽字距（"ON THE SHELF""THIS WEEK""TWELVE CLASSICS IN A YEAR"），细线分隔。

**Key Characteristics:**
- 纯白书页，几乎没有控件感
- 书籍衬线正文 + 意大利斜体说明
- 超大衬线首字下沉
- 卡其金细线盾形徽章插画
- 灰湖蓝是唯一强调
- 淡米黄划线高亮 + 湖蓝上标批注
- 全大写宽字距小标题 + 细线

## 2. Color Palette & Roles

### Paper & Surfaces
- **Page** (`#FFFFFD`)：所有页面。
- **Field** (`#F5F8F5`)：Tab 栏底（极淡）。
- **Rule** (`#E4E2D8`)：细分隔线、卡片细描边。

### Ink & Text
- **Ink** (`#2A2A28`)：正文、书名、数字。
- **Secondary** (`#6E6E68`)：斜体说明、作者。
- **Muted** (`#A8A69E`)：未选中 Tab、坐标轴。

### Spot Colours
- **Lake** (`#669BB2`)：顶栏章节选择、链接、今天的柱子、批注上标、"6 of 12"。
- **Lake Light** (`#A2D0DC`)：进度条已读部分（推断）。
- **Khaki** (`#C9BB92`，深 `#A49871`)：徽章线描、普通柱子、"Swipe to see more ›"、进度条、首页小 Logo（参考图里是品牌，已打码）。
- **Highlight** (`#F3ECD1`)：划线高亮底。

### Plate Grounds (content colour, not UI colour)
徽章：1pt 卡其金细线，盾形外框 + 内部小屋 / 树 / 放射线 / 水波；只用这一种颜色。

### Semantic
- 没有成功 / 错误色。
- **深色外观**（推断，参考图里没有）：底 `#1A1916`，字 `#E8E4D8`，湖蓝提亮到 `#8DBCD0`，高亮换 `#3A3426`。

## 3. Typography Rules

### Font Family
- **书籍衬线**：EB Garamond / Cormorant / 思源宋体，正文和标题。
- **意大利斜体**：同一家族的 Italic，说明、日期、副标题。
- **SF Pro Text**：Tab、顶栏章节选择、欢迎页。
- **中文**：思源宋体 / 霞鹜文楷。

### Hierarchy

| Role | Font | Size | Notes |
|------|------|------|-------|
| 首字下沉 | 衬线 400 | 3 行高（约 72pt） | |
| 大数字 | 衬线 400 | 34pt | "1,284" |
| 正文 | 衬线 400 | 22pt | 行高 1.6 |
| 书名大标题 | 衬线 400 | 22pt | 全大写，字距 0.08em |
| 斜体副标题 | 衬线斜体 | 22pt | |
| 日期 | 衬线斜体 | 22pt | |
| 书单名 | 衬线 400 | 17pt | 全大写，字距 0.1em |
| 小标题 | 衬线 400 | 15pt | 全大写，字距 0.15em |
| 说明 | 衬线斜体 | 15pt | 灰 |
| 欢迎页标题 | SF Pro 500 | 24pt | |

### Principles
- **正文就是界面**，字号要大到像读纸书。
- **斜体代替灰色小字**表达次要信息。

## 4. Component Stylings

### Buttons

**文字链接** — 湖蓝 17pt + ›（"Continue ›""See all 14"）；卡其金"Swipe to see more ›"。

**关闭 / 更多** — 近黑细线图标（×、···）。

### Core Atoms

**章节选择** — 顶栏中间湖蓝"Walden 1 ⌄"。

**首字下沉** — 超大衬线数字 / 字母，占 2–3 行，正文绕排。

**批注上标** — 湖蓝小号斜体字母 / 数字（ᵃ ² ³），放在句首。

**划线高亮** — 淡米黄底贴字，上下各 2pt，无圆角。

**进度细线** — 1.5pt 卡其金，底轨 `#E4E2D8`。

**分页点** — 浅灰全圆角胶囊里几个灰点，当前深灰。

### Navigation

**顶栏** — 左小 Logo（参考图里是品牌，已打码），中间湖蓝章节 / 视图选择 + 下箭头，右 ···；下面细线。

**底部 Tab 栏** — 极淡底，顶部细线；5 项：Home / Explore / Library / Listen / Search；细线图标 + 小字，选中近黑，其余灰。

### Cards & Surfaces

**今日段落** — 斜体日期 → 首字下沉的经典段落 → 湖蓝上标 + 灰色"Passage for today · 书名, chapter 2"。

**继续阅读卡** — 1pt 卡其金细描边，圆角 4：左边小盾形徽章；全大写书名 + 右边湖蓝"Continue ›"；斜体"Economy · page 14 of 312"；进度细线；灰色"About 9 minutes left"。

**书架列表** — 每行：小盾形图标 + 全大写书名 + 斜体作者 + 右边湖蓝卷号 + 灰色百分比；行间细线。

**阅读统计** — 居中全大写标题 → 斜体副标题 → 首字下沉的大数字段落（"27 days in a row…"）→ 小标题 + 斜体分钟数 → 七根细柱（卡其金，今天湖蓝，顶上数字）→ 三列大数字 + 斜体说明（竖线分隔）→ 小标题 + 湖蓝"6 of 12"+ 进度细线 → 带上标的斜体批注行。

**章节页** — 居中大徽章插画 → 全大写书名 → 斜体副标题 → 首字下沉正文 + 划线高亮 + 上标。

**欢迎页** — 右上 ×；居中小 Logo（已打码）+ 标题 + 灰色说明；平板 + 手机叠放的界面预览图；卡其金"Swipe to see more ›"；分页点。

### Lists
见"书架列表"。

### Data
柱子细、卡其金，今天湖蓝；数字用衬线。

### Input Fields (推断，参考图里没有)
无底，只有一条卡其金下划线；斜体衬线占位。

### Drawing Rules
- 徽章：1pt 卡其金细线，盾形外框，内部放射线（12–16 根）+ 小屋 + 两棵三角树 + 四五道水波；不填色。

## 5. Layout Principles

### Spacing System
- 基础单位 4；页边距 30（书页边距要宽）；段落之间 24；分区之间 32。

### How a Typical Home Screen Is Assembled
1. **顶栏**：Logo + 湖蓝"Home ⌄"+ ···。
2. **斜体日期。**
3. **今日段落**（首字下沉 + 上标 + 出处）。
4. **继续阅读卡。**
5. **"ON THE SHELF"+ See all，书架列表。**
6. **Tab 栏。**

### Whitespace Philosophy
- **页边距宽、行距松**，像纸书。
- **一屏一种强调色**，而且只在链接上。

### Border Radius Scale
- 0：高亮
- 4：继续阅读卡
- 全圆：分页点胶囊

## 6. Depth & Elevation

| Level | Treatment | Use |
|-------|-----------|-----|
| 页 (0) | 白 | 全部 |
| 线 (1) | 1pt 细线 | 分隔、卡片 |

**Shadow philosophy:** 完全不用投影。欢迎页的设备预览图例外（y12 blur30 黑 12%）。

## 7. Do's and Don'ts

### Do
- 正文用大号书籍衬线
- 次要信息用斜体
- 段首超大首字下沉
- 装饰只用卡其金细线徽章
- 强调只用灰湖蓝链接

### Don't
- 不用彩色按钮
- 不用卡片投影
- 正文不用无衬线
- 徽章不填色
- 不用粗体

## 8. Responsive Behavior

- **Widths:** 390–393pt 时数值不变；430–440pt 时正文放大一档；平板上正文限制在 640pt 宽居中。
- **Safe areas:** 顶栏在状态栏下；Tab 栏贴底。
- **Overflow:** 正文纵向滚动；欢迎页左右滑。

## 9. Agent Prompt Guide

### Quick Color Reference
- 白 `#FFFFFD` · 细线 `#E4E2D8`
- 字 `#2A2A28` · 灰 `#6E6E68` / `#A8A69E`
- 湖蓝 `#669BB2` · 卡其金 `#C9BB92` / `#A49871` · 高亮 `#F3ECD1`

### Example Component Prompts
- "做今日段落：白 #FFFFFD 底，页边距 30；22pt 衬线斜体'Thursday, the third of December'；下面正文 22pt EB Garamond 行高 1.6，段首一个占三行的超大衬线'2'首字下沉，句首一个湖蓝 #669BB2 小号斜体上标'a'；最后 15pt 灰色'ᵃ Passage for today · Walden, chapter 2'。"
- "做继续阅读卡：1pt 卡其金 #C9BB92 描边圆角 4；左边 64 宽的卡其金细线盾形徽章（小屋 + 放射线 + 水波）；17pt 全大写字距 0.1em'WALDEN' + 右边湖蓝'Continue ›'；斜体灰色'Economy · page 14 of 312'；1.5pt 卡其金进度细线；灰色'About 9 minutes left in this chapter'。"

### Iteration Guide
1. 不像书 → 正文换大号书籍衬线，页边距加宽到 30。
2. 层级太多 → 次要信息全换斜体，去掉灰色小字。
3. 太素 → 段首加超大首字下沉，配卡其金细线徽章。
4. 强调太多 → 只留灰湖蓝链接。
5. 划线不明显 → 淡米黄直角高亮。
6. 控件感太重 → 去掉投影和填色按钮，只留文字链接。
