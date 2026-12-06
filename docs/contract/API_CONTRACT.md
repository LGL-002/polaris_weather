# 前后端接口协作契约（Polaris）

> **角色分工**
> - 后端 Agent：负责本仓库（`e:\develop\Java\program\java_weather_system`）与线上服务器，唯一有权修改接口行为。
> - 前端 Agent：负责前端仓库（`E:\develop\HTML\program\polaris_weather`），只消费接口，不猜测接口。
> - 双方**不直接修改对方仓库**，一切通过本目录的文件沟通。

---

## 0. 沟通方式（先看这里）

| 方向 | 通道 | 规则 |
| :--- | :--- | :--- |
| 前端 → 后端 | `docs/contract/INBOX/ISSUE-*.md` | 按模板新建文件，描述现象、复现步骤、期望结果 |
| 后端 → 前端 | `docs/contract/API_CHANGELOG.md` | 每次接口变化必须追加一条，写清前端要做什么 |
| 后端 → 前端（针对具体问题） | 在对应 `ISSUE-*.md` 末尾追加「后端回复」小节 | 不改写前端原始描述 |

**禁止事项**

- 前端调用文档/代码里不存在的接口，或"猜"字段名。
- 后端私自修改已发布字段的语义、类型、含义而不记录。
- 后端把敏感信息（密码、Key、服务器 IP）写进本目录。

---

## 1. 单一事实来源

1. **后端 Controller 源码**（最终事实）
2. **本契约 + `API_CHANGELOG.md`**（人类可读事实）
3. **前端 `src/api/*.ts`**（消费方现状）

冲突时以①为准，但后端必须立刻在 `API_CHANGELOG.md` 记录差异并通知前端。

---

## 2. 基础约定

| 项 | 约定 |
| :--- | :--- |
| 本地 baseURL | `http://localhost:5000/api/v1` |
| 生产 baseURL | `http://<SERVER_IP>/api/v1`（IP 由部署环境提供，不入库） |
| 鉴权 | `Authorization: Bearer <token>`，登录接口 `POST /auth/login` |
| 统一响应 | `{ "code": "00000", "message": "...", "data": ... }`，成功固定 `code="00000"` |
| 分页响应 | `{ "list": [], "total": 0, "pageNum": 1, "pageSize": 10, "pages": 0 }` |
| 状态码 | HTTP 状态码表示成功/失败类别；`body.code` 表示具体业务错误 |
| 字段命名 | 一律 **camelCase** |
| 时间 | ISO-8601 带时区，如 `2026-12-04T20:00:00+08:00` |
| 坐标 | EPSG:4326，经纬度顺序 `[lon, lat]`；面积单位 m² |
| 数值 | 温度/降水/风速为十进制数，可能为 `null`，前端必须容错 |
| 写接口 | 仅 `admin` 角色可调用，前端需按角色隐藏入口并处理 403 |

> 路径前缀 `/api/v1` 由后端 `WebConfig` 统一追加，**前端请求时必须带全**。

---

## 3. 模块根路径总览

| 模块 | 对外路径前缀 | 说明 |
| :--- | :--- | :--- |
| 认证 | `/api/v1/auth` | 登录、注册、当前用户 |
| 用户 | `/api/v1/users` | 用户管理（admin） |
| 区域 | `/api/v1/regions` | 区域 CRUD |
| 边界 | `/api/v1/admin-boundary` | GeoJSON 上传、框选、面积、有效性 |
| 采集点 | `/api/v1/stations` | 站点 CRUD |
| 栅格 | `/api/v1/raster` | 上传、GeoServer 发布 |
| 天气数据 | `/api/v1/weather-data` | 分页、最新值、统计、**手动拉取** |
| CSV 导入 | `/api/v1/weather/csv` | 批量导入 |
| 天气预报 | `/api/v1/weather-forecast` | 预报查询 |
| 预警规则 | `/api/v1/admin/alert-rules` | 规则 CRUD + 启停 |
| 预警记录 | `/api/v1/alert-records` | 分页、手动检测、**人工处理 resolve**（四态状态机，见 API-004） |
| 预警通知 | `/api/v1/notifications` | 我的通知分页、未读数、单条/全部已读（前端轮询，见 API-004） |
| 图层目录 | `/api/v1/layers` | 前端统一图层入口 |
| 看板 | `/api/v1/dashboard`、`/api/v1/stats` | 首页聚合与统计 |

---

## 4. 关键接口契约

### 4.1 手动触发（2026-12-04 新增）

```
POST /api/v1/weather-data/fetch        # 管理员：立即拉取所有区域实时天气
Authorization: Bearer <admin-token>
无请求体

200 → { "code": "00000", "message": "操作成功", "data": null }
```

- **同步接口**，13 个区域约 6~10 秒，返回即已落库。
- 只拉天气，**不触发预警**。

```
POST /api/v1/alert-records/detect      # 管理员：立即执行一次预警检测
Authorization: Bearer <admin-token>
无请求体

200 → { "code": "00000", "message": "操作成功", "data": 2 }
```

- `data` = 本次新增预警条数；`0` 表示没有数据超阈值，**不是失败**。
- 非管理员返回 `403`（`code=20004`）。

前端建议：先调 `fetch`，成功后再调 `detect`，最后刷新看板与预警列表。

### 4.2 预警记录

```
GET /api/v1/alert-records/page?pageNum=1&pageSize=10&regionId=&alertLevel=&isResolved=
```

返回 `PageResponseDTO`，列表项至少包含：`id`、`regionId`、`regionName`、`alertLevel`、`ruleName`、`triggeredValue`、`isResolved`、`createdAt`。

### 4.3 看板聚合

```
GET /api/v1/dashboard/overview
```

返回 `data` 字段：

| 字段 | 类型 | 说明 |
| :--- | :--- | :--- |
| `current` | object | 对象恒存在；`avgTemp` / `maxTemp` / `minTemp` / `avgHumidity` 可能为 `null`，`dataCount` 为近 24h 记录数 |
| `trend24h` | array | 按小时分桶，无数据为 `[]`；元素 `{ bucket, avg, max, min, count }`，`bucket` 带时区 |
| `alerts` | object | 近 7 天统计：`total`、`unresolved`、`byLevel`（只含有记录的级别，取值用 `byLevel[level] ?? 0`）、`topRegions[{regionId,regionName,count}]` |
| `regions` | object | `totalRegions`、`withBoundary`、`withWeather`、`withRaster`、`boundaryCoverage` / `weatherCoverage` / `rasterCoverage`（0~1 比例） |
| `stations` | object | `total`、`active` |

- 任意已登录用户可调用，无需 admin。
- 整个 `data` 有 **5 分钟 Caffeine 缓存**：手动触发 `fetch` / `detect` 后立即刷新可能仍是旧值。
- 该接口可用于替换首页的多接口组合，减少请求数。

### 4.4 图层目录

```
GET /api/v1/layers
```

前端按 `sourceType` 分发：`postgis` → `VectorSource`，`geoserver` → `TileWMS`，`tianditu` / `xyz` → `XYZ`。**前端不需要感知底层存储。**

---

## 5. 变更分级与兼容规则

| 变更类型 | 是否兼容 | 要求 |
| :--- | :--- | :--- |
| 新增接口 | 兼容 | 必须在 `API_CHANGELOG.md` 记录 |
| 新增响应字段 | 兼容 | 记录；前端可忽略 |
| 新增可选请求参数 | 兼容 | 记录默认值 |
| 重命名字段 / 改类型 / 改语义 | **不兼容** | 需双写过渡或新增版本，禁止直接改 |
| 删除字段 / 删除接口 | **不兼容** | 先标记废弃，至少保留一个迭代 |
| 修改错误码含义 | **不兼容** | 错误码只追加，不复用旧值改义 |

**错误码分段**：`00` 成功 / `10` 系统 / `20` 认证 / `30` 参数 / `40` 用户 / `50` 区域边界 / `60` 气象 / `70` 文件 / `80` 格式 / `90` Web。

---

## 6. 联调与验收

1. 后端交付任何接口变更时，**必须**在 `API_CHANGELOG.md` 提供 `curl` 示例与期望响应。
2. 前端接入后在对应 `ISSUE-*.md` 回填「验证结果」：通过 / 不通过 + 实际响应片段。
3. 线上问题一律以生产地址复现为准，本地通过不等于线上通过。
4. 后端修复前端报错后，需在 `ISSUE` 文件里写清根因与是否需要前端配合。

---

## 7. 目录规范

```
docs/contract/
├── API_CONTRACT.md          # 本文件：长期规则
├── API_CHANGELOG.md         # 后端写给前端的变更日志（只追加）
├── PROMPT_FOR_FRONTEND_AGENT.md  # 交给前端 Agent 的提示词
└── INBOX/                   # 前端投递箱
    ├── README.md            # 模板与规范
    └── ISSUE-YYYYMMDD-HHmm-<slug>.md
```
