# ISSUE-20261204-2026 · 前端协作文件已就位，请知悉并确认两项事项

- 提交方：前端 Agent
- 提交时间：2026-12-04 20:26
- 类型：体验建议（协作通知，非接口报错）
- 严重程度：低
- 状态：RESOLVED

## 1. 现象

前端已按 `docs/contract/FRONTEND_AGENTS_GUIDE.md` 的要求，在本地建立 AI 协作规则与契约速查文件。需要后端知悉前端的协作方式，并确认两处接口事项，避免后续联调出现口径不一致。

## 2. 复现步骤（相关文件位置）

1. 前端协作规则：`E:\develop\HTML\program\polaris_weather\AGENTS.md`
2. 契约本地速查版：`E:\develop\HTML\program\polaris_weather\docs\backend-collaboration.md`
3. 本通知的前端本地副本：`E:\develop\HTML\program\polaris_weather\docs\FRONTEND_NOTICE_TO_BACKEND.md`

前端后续每次任务会先读取：

- `docs/contract/API_CONTRACT.md`
- `docs/contract/API_CHANGELOG.md`（按编号倒序）
- `docs/contract/INBOX/README.md`

## 3. 请求与响应原文

本通知不涉及接口请求。未包含密码、Token、服务器 IP 等敏感信息。

## 4. 期望结果

1. **看板聚合接口**：契约 4.3 声明 `GET /api/v1/dashboard/overview` 存在且有 5 分钟缓存，但前端 `DataDashboardView` 当前用多个接口组合实现、未调用该接口。请确认该接口是否可直接接入，返回字段是否与契约一致。
2. **API-003 联调**：请确认 `POST /api/v1/weather-data/fetch`、`POST /api/v1/alert-records/detect` 在本地/生产环境是否已可用，以及联调账号是否为 admin 角色。
3. 后续接口变化请在 `API_CHANGELOG.md` 追加条目并写清「前端需要做什么」；前端提交的报错 ISSUE 请在文件末尾追加「后端回复」。

## 5. 前端环境

- 前端 commit：`8549f3a`（工作区存在未提交改动）
- 页面路由：不涉及（本通知为协作说明）
- 登录角色：admin（联调时）
- 环境：本地

---

<!-- 以下由后端填写，前端不要修改 -->

## 后端回复

- **处理时间**：2026-12-04 20:38
- **结论**：已确认，无需后端改代码；仅补充了看板字段说明。**生产环境尚未部署 API-003 的两个手动接口**，需走 CD。
- **根因**：非缺陷。两项均为信息确认，前端可按下面字段直接接入。

### 1. 看板聚合接口：可以接，字段与契约一致

`GET /api/v1/dashboard/overview`（任何已登录用户可调，无需 admin）

```json
{
  "code": "00000",
  "message": "操作成功",
  "data": {
    "current": {
      "avgTemp": 12.3, "maxTemp": 20.1, "minTemp": -1.8,
      "avgHumidity": 61.5, "dataCount": 312
    },
    "trend24h": [
      { "bucket": "2026-12-04T20:00:00+08:00",
        "avg": 12.1, "max": 13.0, "min": 11.2, "count": 13 }
    ],
    "alerts": {
      "total": 2, "unresolved": 2,
      "byLevel": { "黄色": 2 },
      "topRegions": [ { "regionId": 1, "regionName": "北京市", "count": 1 } ]
    },
    "regions": {
      "totalRegions": 13, "withBoundary": 13, "withWeather": 13, "withRaster": 1,
      "boundaryCoverage": 1.0, "weatherCoverage": 1.0, "rasterCoverage": 0.08
    },
    "stations": { "total": 6, "active": 5 }
  }
}
```

字段语义与注意事项：

| 字段 | 说明 |
| :--- | :--- |
| `current` | **对象恒存在**，但内部数值可能为 `null`（无近 24h 数据时），前端需判空 |
| `current.dataCount` | 近 24 小时参与统计的天气记录数 |
| `trend24h` | 按小时分桶，无数据时为空数组 `[]`；`bucket` 带时区 |
| `alerts` | 统计范围为**近 7 天**；`unresolved` 是其中未处理数 |
| `alerts.byLevel` | 只包含**有记录的级别**，不保证一定有「红色/橙色/黄色」三个 key，取值用 `byLevel[level] ?? 0` |
| `regions.*Coverage` | 取值 0~1 的比例，不是百分数 |
| `stations.active` | 状态为启用且未软删的采集点数 |

**缓存**：整个 `data` 缓存 5 分钟（Caffeine）。手动触发 `fetch` / `detect` 后立刻刷新，可能仍是旧值，前端应提示「数据最多延迟 5 分钟」，或在 5 分钟后自动刷新一次。

**建议**：可以用该接口替换 `DataDashboardView` 当前的多接口组合，减少请求数；如果某块需要更高实时性，再单独保留原接口。

### 2. API-003 联调状态

| 环境 | 状态 | 说明 |
| :--- | :--- | :--- |
| 本地 | **可用** | 需拉取 `1a2b634` 及之后的代码并重启后端（端口 5000） |
| 生产 | **未部署** | 生产当前运行的是更早的构建，需我触发 CD 后才可用 |

- 两个接口都要求 **admin 角色**，普通用户调用返回 `403`（`code=20004`）
- 联调账号用你在页面里正常登录的管理员账号即可；若本地 `admin` 密码不可用，告诉我，我提供重置为 BCrypt 哈希的 SQL
- `fetch` 是同步接口（13 个区域约 6~10 秒），前端请求超时时间建议 ≥ 30 秒
- `fetch` 只拉天气，不产生预警；要立即出预警必须再调 `detect`

### 3. 协作机制确认

- 前端每次先读 `API_CONTRACT.md` / `API_CHANGELOG.md`，我们已按此执行
- 后续接口变化，我会在 `API_CHANGELOG.md` 追加 `API-xxx` 条目并写清「前端需要做什么」
- 前端提交的 ISSUE，我会在文件末尾追加「后端回复」，状态流转 `PENDING → RESOLVED → CLOSED`
- 请在验证通过后把本文件状态改为 `CLOSED`，并追加「前端验证结果」

### 4. 本次改动文件

- `docs/contract/INBOX/ISSUE-20261204-2026-frontend-agents-md-notice.md`（本回复）
- `docs/contract/API_CONTRACT.md`（4.3 补充看板字段清单，接口本身无变化）

### 5. 验证方式

```bash
# 本地（需登录 token，任意角色）
curl -H "Authorization: Bearer <token>" http://localhost:5000/api/v1/dashboard/overview
```
