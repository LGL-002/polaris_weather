# API 变更日志（后端 → 前端）

> 只追加，不改写历史条目。接口以 `docs/contract/API_CONTRACT.md` 与后端 Controller 源码为准。
> 前端请**按编号倒序**阅读，未处理的新条目在最上面。

## 条目格式（固定，字段不可省略）

```
### API-编号 · YYYY-MM-DD · 一句话标题
- 类型：新增 / 修改 / 废弃 / 修复（行为变化但接口不变）
- 接口：方法 + 路径（对外完整路径）
- 请求：参数、请求体、鉴权要求
- 响应：关键字段说明
- 兼容性：兼容 / 不兼容（不兼容必须说明过渡方案）
- 前端需要做什么：具体动作，或「无需改动」
- 验证：curl 或操作步骤
```

---

### API-004 · 2026-12-06 · 预警处理闭环 + 管理员通知中心（5 个新接口，预警分页字段扩展）

- **类型**：新增 + 修改（响应字段扩展，原字段保留）
- **接口**（均由 WebConfig 统一加 `/api/v1` 前缀）：
  - `POST /api/v1/alert-records/{id}/resolve` —— 管理员人工处理预警（**admin**）
  - `GET  /api/v1/notifications/page` —— 我的通知分页（登录即可）
  - `GET  /api/v1/notifications/unread-count` —— 我的未读数（登录即可，轮询用）
  - `POST /api/v1/notifications/{id}/read` —— 单条已读（登录即可，幂等）
  - `POST /api/v1/notifications/read-all` —— 全部已读（登录即可，返回标记条数）
- **请求**：
  - resolve 请求体可选：`{"remark":"已通知属地防汛办"}`，`remark` 最长 500 字；不带 body 也允许
  - 通知分页参数：`pageNum/pageSize/isRead`（`isRead` 不传=全部，false=仅未读）
  - 所有通知接口自动按当前登录用户隔离，**不要传 userId**
- **响应**：
  - 预警分页 `GET /alert-records/page` 每条新增 `status`（`PENDING/MANUAL_RESOLVED/AUTO_RESOLVED/EXPIRED`）、`statusLabel`（中文名）、`resolvedBy/resolvedAt/resolveRemark`；原 `isResolved` 保留，语义改为「非 PENDING 即 true」；查询参数新增可选 `status`，原 `isResolved` 筛选仍可用
  - 未读数响应：`{"code":"00000","data":3}`
  - 通知分页元素：`id/alertRecordId/title/content/alertLevel/isRead/readAt/createdAt`
  - 新错误码：`60010` 预警记录不存在（404）、`60011` 预警已处理请勿重复操作、`60012` 通知不存在或不属于当前用户（404）
- **兼容性**：兼容。旧字段不下架，旧前端不传新参数行为不变
- **前端需要做什么**：
  1. 预警列表增加「处理」按钮（仅 admin 可见），调 resolve，成功后刷新；重复处理按 60011 提示
  2. 用 `statusLabel` 展示状态徽标，建议配色：PENDING 红、MANUAL_RESOLVED 蓝、AUTO_RESOLVED 灰、EXPIRED 黄灰
  3. 顶栏做通知铃铛：每 30~60 秒调一次 `unread-count`，红点展示数字；下拉调 `notifications/page?isRead=false`；点击调单条已读并可跳转 `alertRecordId` 对应预警
  4. 通知列表页支持全部已读按钮
- **验证**：
  ```bash
  curl -X POST -H "Authorization: Bearer <admin-token>" -H "Content-Type: application/json" \
       -d '{"remark":"测试处理"}' http://localhost:5000/api/v1/alert-records/1/resolve
  curl -H "Authorization: Bearer <token>" http://localhost:5000/api/v1/notifications/unread-count
  curl -H "Authorization: Bearer <token>" "http://localhost:5000/api/v1/notifications/page?pageNum=1&pageSize=10"
  curl -X POST -H "Authorization: Bearer <token>" http://localhost:5000/api/v1/notifications/1/read
  curl -X POST -H "Authorization: Bearer <token>" http://localhost:5000/api/v1/notifications/read-all
  ```

---

### API-003 · 2026-12-04 · 新增管理员手动触发：即时拉取天气 / 即时预警检测

- **类型**：新增
- **接口**：
  - `POST /api/v1/weather-data/fetch`
  - `POST /api/v1/alert-records/detect`
- **请求**：无请求体；`Authorization: Bearer <token>`，**必须 admin 角色**
- **响应**：
  - `fetch` → `{"code":"00000","message":"操作成功","data":null}`，同步执行约 6~10 秒
  - `detect` → `{"code":"00000","message":"操作成功","data":2}`，`data` 为本次新增预警条数，`0` 表示无数据超阈值
- **兼容性**：兼容（纯新增）
- **前端需要做什么**：
  1. 在预警页 / 看板加两个管理员按钮：「立即同步天气」「立即审查预警」
  2. 请求期间禁用按钮并显示 loading（fetch 最长约 10 秒）
  3. 建议顺序：`fetch` → `detect` → 刷新列表与看板
  4. 非管理员不显示按钮；收到 403 时提示无权限
  5. 注意看板有 5 分钟缓存，触发后立即刷新可能仍显示旧值
- **验证**：
  ```bash
  curl -X POST -H "Authorization: Bearer <token>" http://localhost:5000/api/v1/weather-data/fetch
  curl -X POST -H "Authorization: Bearer <token>" http://localhost:5000/api/v1/alert-records/detect
  ```

---

### API-002 · 2026-12-04 · 预警检测行为修复（接口无变化）

- **类型**：修复
- **接口**：无新增；影响 `GET /api/v1/alert-records/page` 与 `GET /api/v1/dashboard/overview` 的数据
- **请求**：不变
- **响应**：字段不变
- **兼容性**：兼容
- **前端需要做什么**：无需改动。行为变化如下：
  - 同一区域同一规则存在未处理预警时**不再重复生成**
  - 气象值为 `null` 时跳过该规则，不再抛异常
- **验证**：调用两次 `POST /alert-records/detect`，第二次 `data` 应为 `0`

---

### API-001 · 2026-12-04 · 契约基线

- **类型**：基线
- **接口**：截至该日期的现有接口，见 `API_CONTRACT.md` 第 3 节模块总览
- **请求 / 响应**：见各模块现有 `api/*.ts` 与本文档
- **兼容性**：—
- **前端需要做什么**：核对现有调用路径与 `API_CONTRACT.md` 第 3 节是否一致，不一致的记入 `INBOX`
- **验证**：本地 `GET /api/v1/layers` 能返回图层数组
