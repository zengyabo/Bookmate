# Skills 清单

本项目的 AI 编程助手已安装以下 Skills（位于 `C:\Users\曾雅博\.claude\skills\`）。

## 本项目核心 Skills

### impeccable — UI/UX 设计框架（v3.0.7）

前端界面设计与迭代的一站式工具箱。覆盖网站、落地页、仪表盘、产品 UI、组件、表单、空状态等。提供 20+ 子命令：

| 类别 | 子命令 |
|------|--------|
| 构建 | `craft`（端到端构建）、`shape`（UX/UI 规划） |
| 评审 | `critique`（设计评审）、`audit`（技术质量检查） |
| 打磨 | `polish`（交付前）、`harden`（生产化）、`onboard`（首次体验） |
| 增强 | `animate`（动效）、`colorize`（配色）、`typeset`（排版）、`layout`（布局）、`delight`（趣味）、`overdrive`（极致） |
| 修正 | `clarify`（文案）、`adapt`（适配）、`optimize`（性能）、`distill`（精简） |
| 调节 | `bolder`（更大胆）、`quieter`（更低调） |
| 管理 | `teach`（初始化上下文）、`document`（生成 DESIGN.md）、`extract`（提取设计 token）、`live`（浏览器实时迭代） |

本项目用于：Bookmate Android app（Jetpack Compose + Material3）的界面设计与品质保证。

### chinese-thesis-workbench — 中文本科论文工作台

面向中文本科毕业论文/毕业设计的标准化写作流水线。从任务书、开题报告、范文、源代码、截图、数据库、文献 PDF、导师批注等材料出发，产出规范的论文 DOCX。核心模块：
- `intake_materials` — 材料摄入与缺口分析
- `init_workspace` — 初始化论文工作区
- `resolve_standards` — 解析学校模板标准
- `analyze_sample_and_template` — 范文与模板分析
- 全文撰写、AIGC 降重、图表管理、参考文献验证

本项目用于：本科毕业论文（Bookmate 社交阅读系统）的撰写。

---

## 开发流程 Skills

### planning-with-files（v2.37.0）
基于 Manus 风格的文件化规划系统。通过 `task_plan.md`、`findings.md`、`progress.md` 跟踪任务进度。支持 `/clear` 后自动恢复。多语言变体：`-zh`（中文）、`-zht`（繁体）、`-ar`（阿拉伯语）、`-de`（德语）、`-es`（西班牙语）。

### make-plan
制定分阶段详细实现计划。先部署子代理进行文档发现（搜索现有 API、模式、示例），再进行方案设计。常与 `do` 配合。

### do
按阶段执行实现计划。编排者通过子代理完成所有工作，自身只负责协调、传递上下文和验证。

### executing-plans / writing-plans
计划执行与撰写辅助。

### finishing-a-development-branch
开发分支收尾：检查未提交变更、测试覆盖、合并就绪状态。

---

## 代码理解 Skills

### learn-codebase
系统完整地读取仓库中每一个源文件，建立深度认知缓存。适用于新项目上手。

### explore-codebase
通过知识图谱导航代码库：社区发现、语义搜索、调用链追踪、流程分析。

### smart-explore
基于 Tree-sitter AST 的 token 高效结构化搜索。替代 Glob → Grep → Read 发现循环。

---

## 代码审查 Skills

### review-pr
对 PR/分支差异进行图谱增强全面审查，含影响范围分析。

### review-changes
变更检测 + 影响分析，按风险等级（高/中/低）输出。

### review-delta
增量审查，聚焦差异分析。

### receiving-code-review / requesting-code-review
协作审查流程中的接收与请求端。

---

## 调试与重构 Skills

### debug-issue
图谱驱动系统性调试：语义搜索 → 调用链追踪 → 变更检测 → 影响分析。

### refactor-safely
基于依赖分析的安全重构：重命名预览、死代码检测、重构建议。

### systematic-debugging
系统化调试方法论。

### test-driven-development
测试驱动开发。

---

## CI/CD 与运维 Skills

### version-bump
自动化语义版本管理：版本号更新、npm 发布、构建验证、git 标签、GitHub Release、Changelog 生成。

### babysit
盯 PR：持续监控评论、审查和 CI，直到所有问题解决、PR 可合并。

### timeline-report
生成 "Journey Into [Project]" 叙事化项目历史报告。

---

## 质量保障 Skills

### verification-before-completion
完成前验证清单，确保所有要求已满足。

### karpathy-guidelines
遵循 Andrej Karpathy 的编码指南。

---

## 工具 Skills

### wowerpoint
单文档 → kawaii NotebookLM 风幻灯片 PDF。

### how-it-works
解释 claude-mem 的工作原理。

### knowledge-agent / mem-search / pathfinder
知识管理、记忆搜索、路径查找。

### output-skill / skill / writing-skills
输出格式化、元技能、技能编写。

---

## Agent 架构 Skills

### dispatching-parallel-agents
并行 Agent 调度策略。

### subagent-driven-development
子 Agent 驱动开发模式。

### using-git-worktrees
Git worktree 隔离工作流。

### using-superpowers
高级能力扩展。

---

## 设计辅助 Skills

### brandkit
品牌设计系统生成。

### brutalist-skill / minimalist-skill / redesign-skill
不同设计风格的应用。

### image-to-code-skill / imagegen-frontend-mobile / imagegen-frontend-web
图片转代码、前端视觉生成。

---

## 学术 Skills（Nature 系列）

### nature-citation / nature-data / nature-figure
引文管理、数据处理、图表生成。

### nature-paper2ppt / nature-polishing / nature-reader / nature-response
论文转 PPT、论文润色、论文阅读、审稿回复。

---

## PUA/Motivation 系列 Skills（18 个）

旁白风格切换系列，不改变底层行为协议，只切换交互语气：

| Skill | 说明 |
|-------|------|
| `pua-on` / `pua-off` | 开启/关闭大厂 PUA 风格 |
| `pua-mama` / `mama` | 中国式妈妈唠叨模式 |
| `pua-p7` / `pua-p9` / `pua-p10` | 按职级设定（P7/P9/P10） |
| `pua-pro` / `pro` | 高级工程师模式 |
| `pua-kpi` | KPI 驱动模式 |
| `pua-flavor` | 风味微调 |
| `pua-yes` / `yes` | 无条件肯定模式 |
| `pua-en` / `pua-ja` | 英文/日文旁白 |
| `pua-survey` | 调查模式 |
| `pua-team-status` | 团队状态模式 |
| `pua-loop` / `pua-cancel-loop` | 循环/取消循环 |
| `pua-teardown-all` / `pua-reap-orphans` | 清理/回收 |
| `pua-offline` | 离线模式 |

---

## 其他 Skills

- **brainstorming** — 头脑风暴
- **prd** — 产品需求文档撰写
- **build-graph** — 构建/更新代码知识图谱
- **shot** / **ralph** / **gpt-tasteskill** / **taste-skill** / **soft-skill** / **stitch-skill** — 风格、品味、润色
- **p10** / **p7** / **p9** — PUA 职级别名
