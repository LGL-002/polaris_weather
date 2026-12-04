# 前端仓库 AGENTS.md 建设指南

> 背景：后端仓库已有 `AGENTS.md` + `.trae/rules/project_rules.md`，AI 每次动手前必须先读。
> 前端仓库 `E:\develop\HTML\program\polaris_weather` 目前缺少同类文件，导致 AI 每次都要重新摸索约定。
> 本文说明「前端 AGENTS.md 该写什么」，并附一份可直接发给前端 Agent 的生成提示词。

---

## 1. 原则

1. **先勘察、后落笔**：所有技术栈、命令、目录必须从前端仓库真实文件读取，**禁止凭印象编造**。
2. **一页纸优先**：`AGENTS.md` 控制在 100~150 行，超过就拆到 `docs/`。
3. **只写约束与事实**，不写教程。
4. **与后端契约对齐**：必须指向 `docs/contract/` 的四个文件，避免两套规则。
5. 写完后 AI 每次任务前都应先读，冲突时以项目规则为准。

---

## 2. 前端 AGENTS.md 必须包含的 10 个部分

| # | 部分 | 内容要求 | 为什么必须 |
| :--- | :--- | :--- | :--- |
| 1 | 项目定位与边界 | 前端仓库路径、职责；**禁止修改后端仓库** | 防止 AI 跨仓库乱改 |
| 2 | 技术栈与版本 | 从 `package.json` 读取真实依赖与版本 | 避免 AI 引入不兼容写法 |
| 3 | 常用命令 | `dev / build / preview / lint / test`，从 `scripts` 读取 | 保证 AI 验证方式可执行 |
| 4 | 目录职责表 | `src/api`、`views`、`components`、`store`、`router`、`utils`、地图相关目录 | 定位文件不靠猜 |
| 5 | 环境变量与 baseURL | `.env.*` 文件名、变量名、本地/生产地址规则 | 防止硬编码 IP |
| 6 | API 层规范 | 统一 request 封装、`code === "00000"` 判定、错误提示、loading | 避免每处各写一套 |
| 7 | 权限与角色 | admin 隐藏写入口、403 统一提示 | 与后端 `@PreAuthorize` 对齐 |
| 8 | 地图图层规范 | 统一走 `GET /api/v1/layers`，按 `sourceType` 分发 | 架构铁律 |
| 9 | 与后端协作 | 契约文件路径、INBOX 提 ISSUE、读 `API_CHANGELOG` | 闭环沟通 |
| 10 | 交付与验收 | 交付必答三件事、禁止擅自加依赖、自测要求 | 让输出可验收 |

---

## 3. 建议的目录结构（写入后）

```
E:\develop\HTML\program\polaris_weather\
├── AGENTS.md               # 给 AI 的协作规则（本文档指导生成）
├── docs\
│   ├── FRONTEND_MAP.md     # 目录/组件地图（可选，与后端 CODE_MAP 对应）
│   └── DECISIONS.md        # 前端关键决策记录（可选）
└── src\...
```

> 如果前端项目已有自己的 README，不要把 README 改写成 AGENTS.md；两者职责不同：README 给人看，AGENTS.md 给 AI 看。

---

## 4. 给前端 Agent 的生成提示词（复制即用）

```text
你的任务是给当前前端仓库创建一份 AGENTS.md（给 AI 的协作规则），不要写业务代码。

前端仓库：E:\develop\HTML\program\polaris_weather
后端仓库：e:\develop\Java\program\java_weather_system（只读，禁止修改）

第一步：先勘察，不允许凭印象编造。必须实际读取：
1. package.json（scripts、dependencies、devDependencies、包管理器 lock 文件）
2. 目录结构（src 下的一级/二级目录）
3. 环境变量文件（.env / .env.development / .env.production）及变量名
4. API 请求封装文件（如 src/api/request.ts、src/utils/request.ts）
5. 路由文件与页面目录
6. 地图/图层相关代码（OpenLayers 初始化、/layers 的使用位置）
7. 若存在 .eslintrc / .prettierrc / tsconfig.json，读取关键规则

第二步：阅读后端契约（只读）：
- docs/contract/API_CONTRACT.md
- docs/contract/API_CHANGELOG.md
- docs/contract/INBOX/README.md

第三步：在仓库根目录创建 AGENTS.md，必须包含以下 10 个部分，且全部基于第一步的真实勘察结果：
1. 项目定位与边界（明确禁止修改后端仓库）
2. 技术栈与版本（照抄 package.json，不猜版本）
3. 常用命令（照抄 scripts，写清作用）
4. 目录职责表（每个一级目录一行：职责 + 什么时候改它）
5. 环境变量与 baseURL（变量名、本地/生产取值来源，禁止硬编码 IP）
6. API 层规范（统一封装位置、响应 code 判定、错误提示、loading 约定）
7. 权限与角色（admin 隐藏写操作入口、403 处理）
8. 地图图层规范（统一调用 GET /api/v1/layers，按 sourceType 分发到 Vector/TileWMS/XYZ）
9. 与后端协作（契约文件绝对路径、写 ISSUE 的目录与命名、读 API_CHANGELOG）
10. 交付与验收（每次交付必须回答：改了哪些文件、对应哪个 API/ISSUE 编号、如何验证）

写作要求：
- 不超过 150 行，用中文，命令用代码块
- 只写约束和事实，不写教学
- 每条规则尽量给出「违反后的后果」或「正确做法」
- 不确定的内容标注「待确认」，不要编造
- 不要创建 README、不要再生成其他文档

第四步：自检后向我汇报：
- 你实际读了哪些文件（列路径）
- AGENTS.md 每一部分的数据来源（例如「命令来自 package.json scripts」）
- 有哪些内容标了「待确认」
- 是否存在与后端契约冲突的地方
```

---

## 5. 生成后的验收清单

- [ ] 命令可执行：按 AGENTS.md 里写的 `dev` / `build` 命令能跑起来
- [ ] 环境变量名与 `.env.*` 完全一致
- [ ] baseURL 没有硬编码 IP
- [ ] 目录表覆盖 `src` 下所有一级目录
- [ ] API 封装位置真实存在（不是编的路径）
- [ ] `/layers` 分发规则与后端 `API_CONTRACT.md` 一致
- [ ] 明确写了「禁止修改后端仓库」
- [ ] 行数 ≤ 150，没有空话

---

## 6. 后续维护

| 触发 | 动作 |
| :--- | :--- |
| 前端新增依赖 / 改构建命令 | 更新 AGENTS.md 第 2、3 部分 |
| 目录结构调整 | 更新第 4 部分 |
| 后端接口变更 | 前端只需更新 `API_CHANGELOG` 的接入状态，不改 AGENTS.md |
| 新增协作规则 | 先改 AGENTS.md，再执行；不要只存在于某次对话里 |
