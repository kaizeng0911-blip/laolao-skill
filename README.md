# 姥姥都能学 skill

给 AI 编程工具用的 skill，做 App 时帮三件事：

- **写的时候：素材库**。57 个交互组件（iOS / 安卓 / 小程序三端代码）、63 个界面音效、225 种震动反馈、97 份 App 设计风格。说一句「点赞的时候震一下」，AI 会挑现成的放进你的项目。
- **提审前：过审体检**。App Store / Google Play 提审前自查，iOS、安卓、Flutter、Expo 都能查；被拒了帮你对号入座、写申诉。扫描器只读、离线，不改文件、不联网。
- **要做大活时：姥姥的 skill 库**。收了 45 个别人做的好用 skill（滚动品牌页、宣传片、动画、PPT、图表、写代码流程、安全检查、SEO……）。你要做这类东西时，AI 会推荐合适的，问你要不要装，你点头了才装；要花钱的会先说清楚。

完全免费。网站：姥姥都能学。

## 安装

**最简单：让 AI 自己装。** 把下面这句话发给你的 AI 编程工具（Claude Code、Cursor、Codex、Trae 都行）：

> 请帮我安装「姥姥都能学」skill：仓库在 https://github.com/kaizeng0911-blip/laolao-skill。把仓库里的 skills/laolao 文件夹放到你读取 skill 的位置（例如 Claude Code 是 ~/.claude/skills/laolao）。如果你不支持 skill，就把它放进当前项目，并在项目的 AI 说明文件（AGENTS.md、CLAUDE.md 或 .cursor/rules）里加一句：做 App 要加音效、震动、交互组件、设计风格，提审前检查，或者要做滚动品牌页、宣传片、PPT、文章配图这类大活、想找好用的 skill 时，先读 laolao/SKILL.md。装好后读一遍 SKILL.md，告诉我装在哪了、能帮我做什么。

**用命令装**（需要 Node.js）：

```bash
npx skills add kaizeng0911-blip/laolao-skill
```

**手动装**：下载这个仓库，把 `skills/laolao` 文件夹放进你的 AI 工具读取 skill 的位置，例如 Claude Code 是 `~/.claude/skills/laolao`。

## 怎么用

装好后在你的 App 项目里直接说：

- 「点赞的时候震一下」「保存成功配个音效」「加一个刮刮卡抽奖」
- 「按 Pen & Plate 的风格做首页」
- 「提审前帮我检查一下，会不会被拒」「被拒了，帮我看看这封拒审信」
- 「给我的咖啡店做一个滚动讲故事的首页」「做个 30 秒的产品宣传片」「有没有好用的画架构图的 skill」

不用 AI 也能跑过审体检（需要 Python 3）：

```bash
python3 skills/laolao/review/scripts/review_check.py 你的项目文件夹
```

## 出处

部分交互组件移植自 Lucian UX/UI Prompt、React Bits、Transitions.dev，进阶震动来自 SwiftfulHaptics，都是 MIT 协议，详见 `skills/laolao/kit/CREDITS.md`。谢谢原作者。「姥姥的 skill 库」只是推荐清单，每个 skill 的版权和协议归各自的作者，见 `skills/laolao/picks/catalog.md`。
