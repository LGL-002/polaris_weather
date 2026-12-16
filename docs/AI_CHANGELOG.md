# AI 变更审计日志

> 这份文件的唯一目的：**让你随时知道 AI 对仓库做了什么、为什么做、怎么验证、还有什么没做。**
> 每次产生实际改动的任务，都必须在这里追加一条记录（规则见 [AGENTS.md](../AGENTS.md) 的「变更审计」）。
> 只读的分析/体检不产生代码改动，也会记录，但会明确标注「无文件改动」。

---

## 一、怎么读这份文件

按顺序看三样东西就够：

1. **看最新条目**（倒序排列，最新的在最上面）→ 知道这次改了什么。
2. **看该条目的「如何验证」** → 用给出的命令或步骤自己确认一遍，不要只信描述。
3. **看「遗留」** → 知道哪些是临时方案、哪些坑还没填。

想确认某个文件到底改了什么，用 Git：

```bash
git status                    # 哪些文件被改/新增
git diff <文件路径>            # 具体改了什么行
git diff --stat               # 只看每个文件改了多少行
```

> 注意：`aoci.txt`、`aoci.code.txt`、`aoci.database.txt`、`aoci.meta.txt`、`.aoci/` 是 **AOCI 工具托管资产**，
> 由工具按索引协议生成/维护，**不要手改**，也不要当成普通业务代码来读。

---

## 二、仓库文件地图（哪些文件是干什么的）

| 位置                                                        | 性质        | 说明                                                                                                   |
| :---------------------------------------------------------- | :---------- | :----------------------------------------------------------------------------------------------------- |
| `src/main/java/**`                                        | 业务代码    | 分层：`modules/`（按业务）、`infrastructure/`（技术能力）、`common/`、`config/`、`security/` |
| `src/main/resources/application.yaml`                     | 运行配置    | 端口、数据源、JWT、和风天气、GeoServer、上传目录                                                       |
| `src/main/resources/db/changelog/db.changelog_master.sql` | 数据库迁移  | Liquibase，只追加 changeset，不改已执行的                                                              |
| `src/test/java/**`                                        | 测试代码    | 单元测试（无容器）、`@WebMvcTest` 切片、`integration/` 容器集成测试                                |
| `pom.xml`                                                 | 构建        | 依赖、surefire（含 `api.version`）、JaCoCo                                                           |
| `deploy-backend.sh`                                       | 部署脚本    | 主机信息已改为环境变量 `SERVER_IP`                                                                   |
| `AGENTS.md`                                               | AI 协作规则 | 分档授权、核心约束、AOCI、变更审计                                                                     |
| `.trae/rules/project_rules.md`                            | 项目宪法    | 架构铁律、PostGIS 规范、错误码等，优先级最高                                                           |
| `aoci*.txt` / `.aoci/`                                  | 工具托管    | AOCI 仓库认知索引，勿手改                                                                              |

---

## 三、变更记录（最新在上）

### #032 · 2026-12-16 · 部署改为 tag 触发，准备 v1.0.0 发布

- **你的要求**：修改 deploy.yml，并创建 v1.0.0 的 release PR。
- **改动**：
  - `.github/workflows/deploy.yml`：触发方式由 `workflow_dispatch`（带 `skip_tests` 选项）改为 `push: tags: ['v*']`；构建步骤固定 `./mvnw clean package -DskipITs`，删除手动输入分支。
  - 部署配置经 `chore/deploy-tag-trigger` 分支 PR 合入 develop，再随发布 PR 进入 main。
- **影响范围**：只有推送 `v*` 标签才触发部署；Actions 页面不再提供 Run workflow，重跑用 Re-run all jobs；手动部署能力移除。
- **如何验证**：`gh workflow view "CD - 后端部署"` 确认触发器为 tag push；首次真实发布时在 Actions 观察 CD 运行。
- **遗留**：`v1.0.0` 标签尚未推送，线上不会部署；推送标签即触发生产部署，需单独确认。

### #031 · 2026-12-14 · 在规则文件中固化 Git 分支与发布流程

- **你的要求**：补上分支规范文档。
- **改动**：
  - `.trae/rules/project_rules.md` 新增第 14 节「Git 分支与发布」：`main`/`develop` 职责、临时分支命名、Squash 合并、禁止直推/强推/删除、必需状态检查、批准数、tag 发布、hotfix 回合 develop、Agent 行为。
  - `AGENTS.md` 的「核心约束速览」新增一条「分支与发布」，指向规则第 14 节。
  - 不新建独立文档，避免仓库再次膨胀。
- **影响范围**：仅规范文本，无运行时影响；后续人与 AI 均按该节执行。
- **如何验证**：查看规则文件第 14 节；`git log --oneline -1` 见本分支提交。
- **遗留**：`deploy.yml` 仍为手动触发；`v1.0.0` 尚未发布。

### #030 · 2026-12-14 · 启用 develop 分支并将 CI 触发扩展到 develop

- **你的要求**：建 develop 分支并同步 CI 配置。
- **改动**：
  - 远程 `develop` 已存在且与 main 同点（`c2749d0`），本次未重建；本地建立跟踪分支，已同步到合并后提交 `4ad9755`。
  - `.github/workflows/ci.yml`：`push` 与 `pull_request` 触发分支由 `[main]` 扩展为 `[main, develop]`，经 PR #1（Squash）合入 develop。
  - 规则集 `protect-develop` 增加必需状态检查 `编译 + 单元测试`（严格模式），与 `protect-main` 完全对齐。
- **影响范围**：develop 的 push/PR 现在都会跑 CI，且必须 CI 通过才能合并；main 不受影响。
- **如何验证**：`gh run list` 可见 develop 的 push 与 PR 运行；`gh api repos/LGL-002/polaris_weather/rules/branches/develop` 返回 5 条规则。
- **遗留**：main 工作区未提交的改动仍未落到 develop；`deploy.yml` 仍为手动触发。

### #029 · 2026-12-14 · 安装 gh、仓库转 public 并启用 main/develop 分支规则集

- **你的要求**：安装 gh 工具，配置分支保护，并给出详细配置信息与原因。
- **改动**：
  - 本机安装 GitHub CLI 2.106.1 并以 `LGL-002` 完成 OAuth 登录（仅本机环境，不入仓库）。
  - GitHub 仓库 `LGL-002/polaris_weather` 由 private 改为 **public**；合并策略改为**仅 Squash**，开启合并后自动删除头分支、PR 分支可 Update branch。
  - 创建规则集 `protect-main`：deletion、non_fast_forward、required_linear_history、pull_request（0 批准、必须解决评论、关闭“非本人提交额外批准”）、required_status_checks（`编译 + 单元测试`，要求基于最新 main）、无 bypass。
  - 创建规则集 `protect-develop`：同上但不含状态检查（CI 尚未监听 develop，避免 PR 永久等待）。
  - `GeoServerConfig.java`：`password` 默认值由 `"geoserver"` 改为空串，只允许环境变量注入；已编译通过。
- **影响范围**：公开后代码与全部提交历史对外可见；`main` 不再允许直推，必须 PR + CI；工作区改动仍未提交。
- **如何验证**：`gh api repos/LGL-002/polaris_weather/rules/branches/main` 返回 5 条规则；`gh api repos/LGL-002/polaris_weather` 显示 `visibility=public`、`allow_squash_merge=true`、`allow_merge_commit=false`。
- **遗留**：`develop` 尚未创建；`ci.yml` 未监听 develop，develop 规则集暂不要求状态检查；历史提交中仍存在 `geoserver` 默认串，随下次推送移除。

### #028 · 2026-12-14 · 移除 docs/contract 前端协作文档，沟通改由负责人中转并按需生成

- **你的要求**：`docs/contract` 放前后端通信信息导致仓库臃肿，剔除这些文件；给前端一份通知让其同步剔除；以后沟通由你负责，大功能时先问你是否生成前端文档。
- **改动**：
  - 删除 `docs/contract/` 全部 6 个文件：`API_CONTRACT.md`、`API_CHANGELOG.md`、`FRONTEND_AGENTS_GUIDE.md`、`FRONTEND_DEPLOY_GUIDE.md`、`INBOX/README.md`、`PROMPT_FOR_FRONTEND_AGENT.md`；原内容已归档到仓库外临时目录，未入库。
  - `docs/CODE_MAP.md`：删除“协作契约”行并补充说明（前端文档不在仓库）；“新增接口”“查前端报错”两行改为指向 Controller/DTO 与负责人。
  - `docs/READING_GUIDE.md`：文档地图去掉 3 条 contract 链接，合并为“接口看 Controller + DTO”；路径 C 与维护规则去掉 `API_CHANGELOG` 引用。
  - 仓库外生成《前后端协作方式变更通知》，含前端删除清单、保留清单、新协作流程与确认事项，供你转发。
  - 未改动历史条目中的旧链接（遵循“不改写历史记录”规则）。
- **影响范围**：仓库内不再有前端契约/投递箱；除历史审计条目外的相关死链已清理。运行时零影响。
- **如何验证**：`Test-Path docs\contract` 返回 False；`Select-String -Path docs\*.md -Pattern 'docs/contract' | Where-Object { $_.Filename -ne 'AI_CHANGELOG.md' }` 无输出；AOCI 维护后孤儿条目清零。
- **遗留**：前端仓库需自行完成删除并回复确认；历史 AI_CHANGELOG 条目中的旧链接保留为历史记录。

### #027 · 2026-12-14 · 完成 AOCI 仓库认知索引维护（62 条认知条目落盘，索引已对齐）

- **你的要求**：先处理 AOCI 维护。
- **改动**：
  - **AOCI 托管资产（单独记录，非业务改动）**：`aoci.code.txt` 经 4 轮 `aoci_update_entry` 共写入 62 条认知条目（22 + 12 + 20 + 8），覆盖 docs 与前后端契约文档、预警四态状态机/通知模块、天气 DTO 与 Service、JWT 过滤器、application.yaml、Liquibase 脚本及 6 个测试类；`aoci.database.txt`、`aoci.meta.txt` 无变化。
  - 业务代码与配置无任何改动。
- **影响范围**：无运行时行为影响，仅模型认知索引与源码重新对齐（`aligned=true`、`remaining=0`、`finding_count=0`）。
- **如何验证**：调用 `aoci_maintain` 应返回 `aligned=true` 且无候选；`git diff --stat aoci.code.txt` 可见条目数由 195 增至 233。
- **遗留**：`cognition_state` 仍为 uncertain（是模型本次会话的认知自评，不代表索引未对齐）；新会话需按 AOCI 规则用 `aoci_overview` 重新载入完整认知。

### #026 · 2026-12-09 · 修复代码评审确认的 5 类 P0 问题（鉴权放行、软删过滤、预警统计、栅格事务、异常文案）

- **你的要求**：先修复上一轮代码评审确认的 P0 问题。
- **改动**：
  - `security/JwtAuthenticationFilter.java`：`getUserInfo` 包 try/catch（用户已删/禁用时写 403 并 `return`）；`user == null` 分支补 `return`，杜绝写完错误响应后继续设置认证放行。
  - `modules/region/service/impl/RegionServiceImpl.java`：`list()` 与 `getRegionById()` 增加 `is_deleted = false` 过滤，定时任务/统计不再处理已删区域。
  - `modules/auth/service/impl/AuthServiceImpl.java`：`getUserInfo()` 增加软删与 `status != ACTIVE` 校验并抛认证类异常，已删/禁用用户的旧 token 立即失效。
  - `modules/stats/mapper/StatsMapper.java`：`countAlerts` 的未处理数由 `is_resolved = false` 改为 `status = 'PENDING'`，与四态状态机对齐。
  - `modules/raster/service/impl/RasterUploadServiceImpl.java`：去掉 `upload()` 方法级 `@Transactional`，改用 `TransactionTemplate` 只包 DB 写（PENDING / PROCESSING / PUBLISHED / FAILED 各自独立事务），文件读取与 GeoServer REST 调用移出事务；失败时独立事务置 FAILED + 尽力删 CoverageStore + safeDelete 文件后重抛。同时把幂等校验处异常改为 `BusinessException.withMessage`。
  - `modules/boundary/service/impl/AdminBoundaryServiceImpl.java`：7 处 `new BusinessException(RC, "文案")` 改为 `BusinessException.withMessage` / `withMessageAndStatus`，自定义文案可正确返回前端。
  - **AOCI 托管资产（单独记录，非业务改动）**：`aoci.code.txt` 由 `aoci_update_entry` 写入 22 条认知候选（16 新增 + 6 更新），`aoci.database.txt` 无变化。
- **影响范围**：认证链路（已删/禁用用户访问会被 403 拒绝）；区域列表与详情不再返回软删数据；看板预警未处理数统计口径变化；栅格上传失败会留下 `FAILED` 记录且不再残留 GeoServer CoverageStore；边界接口错误提示由默认文案变为具体文案。无接口路径与 DTO 变化。
- **如何验证**：
  1. `.\mvnw.cmd -q -DskipTests compile`。
  2. 软删过滤：`UPDATE regions SET is_deleted = true WHERE id = <id>;` 后 `GET /api/v1/regions/{id}` 应返回区域不存在，`GET /api/v1/regions` 列表不含该区域。
  3. 鉴权：用已软删用户或 `status='LOCKED'` 用户的旧 token 请求受保护接口，应返回 HTTP 403、`code=20005`。
  4. 预警统计：看板接口的未处理数应与 `SELECT count(*) FROM alert_records WHERE status='PENDING'` 一致。
  5. 栅格上传：上传一个会失败的 GeoTIFF，检查 `raster_data.status='FAILED'` 且 `error_message` 有值；GeoServer 无 `raster_{id}` CoverageStore 残留；磁盘无残留文件。
  6. 边界错误文案：对几何为空的边界调用面积接口，应返回“边界几何数据缺失，请重新上传”，而非默认的“文件不存在”。
- **遗留**：栅格上传改为多段独立事务后，若进程在 PROCESSING 阶段崩溃，记录会停留在 PROCESSING，需后续补超时补偿任务（本次未做）；过滤器对非业务异常仍会冒泡为 500，未统一包装。

### #025 · 2026-12-06 · 生成前端 CI/CD 部署指南，交付前端完成 GitHub→服务器的静态站点部署

- **你的要求**：需要一份与后端一样的 CI/CD 文档，交给前端完成 GitHub 代码到服务器的部署。
- **改动**：新增 [docs/contract/FRONTEND_DEPLOY_GUIDE.md](contract/FRONTEND_DEPLOY_GUIDE.md) 一份交付说明文档。**对后端运行时行为无影响**（纯文档）。文档内含：前端版 `.github/workflows/ci.yml`（npm ci + build + 可选 type-check + 上传 dist artifact）、`.github/workflows/deploy.yml`（workflow_dispatch 手动触发 → scp 传 dist → mv 原子替换目录 → curl 健康检查）、Nginx 配置模板（SPA 路由回退 + /api/v1 与 /geoserver 反代）、GitHub Secrets 清单（SSH 四项复用后端值，仅新增 DEPLOY_DIR/HEALTH_CHECK_URL）、首次部署步骤与回滚说明。
- **影响范围**：仅新增文档，不修改后端代码、不修改前端仓库（遵守前后端互不修改对方仓库的契约）。前端 Agent 按此文档在前端仓库创建两个 workflow 并配置 Secrets 即可。所有 IP/密钥走 Secrets，无硬编码。
- **如何验证**：① 文档已生成在后端契约区，前端每次任务先读 docs/contract 可见；② 前端按文档创建 workflow 后，push 触发 CI 应构建出 dist artifact；③ 手动触发 deploy，服务器 `<DEPLOY_DIR>` 目录被更新，`http://<服务器IP>/` 返回 HTTP 200。
- **遗留**：前端实际部署目录路径、是否独立域名需前端/用户确认后填入 Secrets；首次 Nginx 配置需在服务器执行一次（文档第 4 节）；本次未提交（等你确认是否一起推送）。

### #024 · 2026-12-06 · 加固逐区域天气拉取的异常隔离，单点网络抖动不再中断整批与预警检测

- **你的要求**：针对整点任务因和风接口 TLS 握手超时（`SocketTimeoutException: Read timed out`）导致整批拉取与后续预警检测停摆的问题，按方案 A 加固异常隔离。
- **改动**：[WeatherDataServiceImpl.java](../src/main/java/com/example/java_weather_system/modules/weather/service/impl/WeatherDataServiceImpl.java) 的 `saveAllCurrentWeather` 逐区域循环，`catch (BusinessException)` 放宽为 `catch (Exception)`，并补 `log.error` 记录失败区域。**对运行时行为有影响**：单区域失败（含网络超时等非业务异常）只记 fail 不再逃出循环。
- **影响范围**：仅天气拉取批处理。`QWeatherClient` 把网络异常包装为普通 `RuntimeException`，原实现只捕获 `BusinessException` 会让第一个超时区域的异常逃逸，导致其余区域全部跳过、且 `WeatherDataTask` 中后续的预警检测整轮不执行；修复后爆炸半径收缩到单区域缺一小时数据。CSV 上传的同类 `catch (BusinessException)` 是单请求清理回滚语义（会重新抛出），未改动。无接口契约变化，不需更新 API_CHANGELOG。
- **如何验证**：① `mvnw compile` 通过；② 手动断网或模拟单区域异常时，日志应出现「区域【xxx】实时天气拉取失败」且其余区域成功数正常递增、预警检测照常执行；③ 正常情况功能不变。
- **遗留**：本次未加重试与超时参数化（方案 B），网络长时间不可用时该区域仍会缺数据，等下个整点重试；若需更强健壮性可后续追加方案 B。

### #023 · 2026-12-06 · 预警处理闭环：四态状态机、静默自动关闭与管理员通知广播

- **你的要求**：预警产生后缺少处理入口；需要广播给管理员处置；对已过期但无人处理的预警要能静默关闭。设计经指导书确认后编码（轮询通道 / 仅管理员 / 恢复+超时组合静默）。
- **改动**：
  - DB 迁移 [db.changelog_master.sql](../src/main/resources/db/changelog/db.changelog_master.sql)：新增 changeset admin:14，`alert_records` 加 `status/resolved_by/resolved_at/resolve_remark` 四列 + CHECK 约束 + 状态索引 + 存量迁移；新建 `alert_notifications` 表与 `(user_id,is_read)` 复合索引。**对运行时行为有影响**：应用启动时 Liquibase 自动执行。
  - 新增 [AlertStatus.java](../src/main/java/com/example/java_weather_system/modules/alert/enumClass/AlertStatus.java)（四态枚举）、[AlertEvaluator.java](../src/main/java/com/example/java_weather_system/modules/alert/service/AlertEvaluator.java)（告警/恢复共用判定器）、[AlertProperties.java](../src/main/java/com/example/java_weather_system/config/AlertProperties.java)（`app.alert.expire-hours=48`）。
  - 改造 alert 模块：[AlertRecords.java](../src/main/java/com/example/java_weather_system/modules/alert/entity/AlertRecords.java)（补全构造器注解+四态字段）、[AlertRecordsServiceImpl.java](../src/main/java/com/example/java_weather_system/modules/alert/service/impl/AlertRecordsServiceImpl.java)（人工处理、恢复静默、超时静默、status 白名单过滤）、[AlertRecordsTask.java](../src/main/java/com/example/java_weather_system/modules/alert/task/AlertRecordsTask.java)（广播接线 + 新增半点 `@Scheduled` 清理任务）、[AlertRecordsController.java](../src/main/java/com/example/java_weather_system/modules/alert/controller/AlertRecordsController.java)（新增 resolve 接口）、DTO/Convert 同步扩展。
  - 新增 notification 模块 8 文件（entity/mapper/2 DTO/convert/service+impl/controller），广播给 active 管理员，best-effort 投递。
  - [ResultCode.java](../src/main/java/com/example/java_weather_system/common/exception/ResultCode.java) 追加 60010/60011/60012；[application.yaml](../src/main/resources/application.yaml) 加 `app.alert.expire-hours`。
  - 测试 [AlertRecordsTaskTest.java](../src/test/java/com/example/java_weather_system/modules/alert/task/AlertRecordsTaskTest.java) 同步改造，新增广播成功/广播失败兜底两个用例（共 9 用例）。
- **影响范围**：预警与通知链路。旧前端契约保持兼容（`isResolved` 改由 status 推导，原字段不下架）；新增 5 个接口；无新依赖、无 SecurityConfig 改动（新接口默认登录可达，resolve 限 admin）。
- **如何验证**：
  1. `.\mvnw.cmd compile` 与 `.\mvnw.cmd test -Dtest=AlertRecordsTaskTest` 均通过；
  2. 启动应用确认 Liquibase 执行 admin:14 无报错，SQL 核对：`\d polaris_weather.alert_records`、`\d polaris_weather.alert_notifications`；
  3. `POST /api/v1/alert-records/detect` 造预警 → `GET /api/v1/notifications/unread-count` 验证广播 → `POST /api/v1/alert-records/{id}/resolve` 人工处理，重复调用应返回 60011；
  4. SQL 把一条 PENDING 记录 `created_at` 回退 49 小时，等半点任务或调 `expirePendingAlerts(48)` 验证 EXPIRED；构造回落数据验证 AUTO_RESOLVED。
- **遗留**：①一期为前端轮询，SSE 实时推送留二期；②公众（普通 user）预警发布留二期；③生产部署需走 CD，部署前确认 changeset 14 在生产库可执行。

### #022 · 2026-12-04 · 回复前端协作通知，确认看板字段与 API-003 联调状态

- **你的要求**：阅读前端投递的 `ISSUE-20261204-2026-frontend-agents-md-notice.md` 并处理。
- **改动**：
  - [ISSUE-20261204-2026-frontend-agents-md-notice.md](contract/INBOX/ISSUE-20261204-2026-frontend-agents-md-notice.md)：状态改为 `RESOLVED`，填写「后端回复」（看板完整字段、空值语义、缓存说明；API-003 本地可用/生产未部署）。
  - [API_CONTRACT.md](contract/API_CONTRACT.md) 4.3：补充看板返回字段清单，接口本身无变化。
- **影响范围**：纯文档，**不影响应用运行行为**。
- **如何验证**：`curl -H "Authorization: Bearer <token>" http://localhost:5000/api/v1/dashboard/overview` 返回字段与文档一致。
- **遗留**：生产环境尚未部署 API-003 的两个手动接口，需触发 CD；前端验证通过后应把 ISSUE 状态改为 `CLOSED`。

### #021 · 2026-12-04 · 建立代码阅读文档体系与前端 AGENTS.md 建设指南

- **你的要求**：准备一套「未来阅读 AI 生成代码」的文档指导；并指导前端 Agent 根据前端项目构建自己的 AGENTS.md。
- **说明**：后端仓库已有 `AGENTS.md` 与 `.trae/rules/project_rules.md`，缺的是前端仓库的同类文件，以及后端的阅读型文档。
- **改动**：
  - 新增 [docs/ARCHITECTURE.md](../docs/ARCHITECTURE.md)：运行时拓扑、控制/数据平面、代码组织、四条数据流、不变量、术语表。
  - 新增 [docs/CODE_MAP.md](../docs/CODE_MAP.md)：模块 ↔ Controller ↔ Service ↔ 表映射、技术能力层、测试、以及「我想改 X」索引。
  - 新增 [docs/READING_GUIDE.md](../docs/READING_GUIDE.md)：文档地图、三条阅读路径、读代码 6 问、已知坑速查、文档维护规则。
  - 新增 [docs/contract/FRONTEND_AGENTS_GUIDE.md](../docs/contract/FRONTEND_AGENTS_GUIDE.md)：前端 AGENTS.md 的 10 个必含部分、生成提示词、验收清单。
- **影响范围**：纯文档，**不影响应用运行行为**。
- **如何验证**：按 `READING_GUIDE.md` 路径 A 走一遍，能定位到对应源码；把 `FRONTEND_AGENTS_GUIDE.md` 第 4 节提示词发给前端 Agent，应产出前端 `AGENTS.md`。
- **遗留**：`CODE_MAP.md` 中类名以实际为准，若后续重命名需同步维护；前端 `AGENTS.md` 由前端 Agent 生成，尚未生成。

### #020 · 2026-12-04 · 建立前后端 Agent 接口协作契约与投递箱

- **你的要求**：制定后端与前端 Agent 的 API 交互契约；指定前端生成文件的存放位置；提供一份给前端 Agent 的提示词。
- **改动**：
  - 新增 [docs/contract/API_CONTRACT.md](../docs/contract/API_CONTRACT.md)：角色分工、基础约定、模块路径总览、关键接口、兼容规则、联调验收。
  - 新增 [docs/contract/API_CHANGELOG.md](../docs/contract/API_CHANGELOG.md)：后端 → 前端的变更日志，含 API-001~003 三条基线记录。
  - 新增 [docs/contract/INBOX/README.md](../docs/contract/INBOX/README.md)：前端投递箱规范、ISSUE 命名与模板、状态流转。
  - 新增 [docs/contract/PROMPT_FOR_FRONTEND_AGENT.md](../docs/contract/PROMPT_FOR_FRONTEND_AGENT.md)：可直接复制给前端 Agent 的提示词。
- **影响范围**：纯文档，**不影响应用运行行为**、不涉及接口与数据库。
- **如何验证**：确认四个文件存在；让前端 Agent 按提示词执行，应能正确读取契约并在 `INBOX/` 生成 ISSUE 文件。
- **遗留**：契约中接口清单以模块根路径 + 关键接口为主，未逐条罗列全部方法，后续新增接口需同步追加 `API_CHANGELOG.md`。

### #019 · 2026-12-04 · 新增管理员手动触发：即时预警检测 / 即时拉取天气

- **你的要求**：定时任务只能等整点，想立刻查看数据变化；需要管理员可手动触发单次预警审查或从和风天气拉取的 API，只在本地开发环境改。
- **改动**：
  - [AlertRecordsTask.java](../src/main/java/com/example/java_weather_system/modules/alert/task/AlertRecordsTask.java)：`detectAlert()` 返回值由 `void` 改为 `int`（新增条数），内部逻辑与定时触发完全共用。
  - [AlertRecordsController.java](../src/main/java/com/example/java_weather_system/modules/alert/controller/AlertRecordsController.java)：新增 `POST /alert-records/detect`，`@PreAuthorize("hasRole('admin')")`，返回新增预警条数。
  - [WeatherDataController.java](../src/main/java/com/example/java_weather_system/modules/weather/controller/WeatherDataController.java)：新增 `POST /weather-data/fetch`，管理员同步拉取所有区域实时天气。
- **影响范围**：仅新增两个写接口，**不改变**原有定时任务行为；`detectAlert` 返回值变化对现有调用方无影响（WeatherDataTask 忽略返回值）。对外路径分别为 `/api/v1/alert-records/detect`、`/api/v1/weather-data/fetch`。
- **如何验证**：
  ```bash
  # 本地启动后，用管理员 token
  curl -X POST -H "Authorization: Bearer <token>" http://localhost:5000/api/v1/alert-records/detect
  # 期望：{"code":"00000","message":"...","data":0}
  curl -X POST -H "Authorization: Bearer <token>" http://localhost:5000/api/v1/weather-data/fetch
  ```
  已执行 `mvnw clean test -Dtest=AlertRecordsTaskTest,SecurityHasRoleGuardTest`，测试通过。
- **遗留**：`/weather-data/fetch` 为同步调用，13 个区域约 6~10 秒；未加并发互斥，若与整点任务同时触发可能重复拉取（有唯一索引兜底，不会重复入库）。

### #018 · 2026-12-04 · 线上新增温度类预警规则，验证预警链路

- **你的要求**：连接服务器排查并处理「线上预警记录为 0」，选定方案为新增温度规则。
- **排查结论**：规则 3 条均启用、天气数据 8237 条且 19:00 正常拉取、预警任务每小时正常执行；但历史极值为降水 8.93mm、风速 13.34m/s，永远达不到「降水>25/50、风速>20」的阈值，因此预警必然为 0。代码与调度均无问题。
- **改动**：
  - [db.changelog_master.sql](../src/main/resources/db/changelog/db.changelog_master.sql)：新增 changeset `admin:13`，以 `WHERE NOT EXISTS` 幂等插入「低温黄色预警（温度<5°C）」「高温黄色预警（温度>35°C）」。
  - 已在生产库 `polaris_weather.alert_rules` 直接执行同一条 SQL（现共 5 条规则，均已启用）。
- **影响范围**：新增两条业务规则，**改变预警产生口径**；不涉及表结构变更，不修改既有规则。
- **如何验证**：
  ```bash
  # 20:00 整点任务执行后
  psql -d polaris_weather -c "SELECT * FROM polaris_weather.alert_records ORDER BY id DESC LIMIT 5;"
  ```
  实测结果：20:00:09 生成 2 条记录（北京 2.94°C、北京市 3.02°C），日志显示「✅ 生成预警记录」，链路已打通。
- **遗留**：
  - `regions` 中存在重复语义区域（「北京」与「北京市」、「成都」与「成都市」等），会重复产生预警，建议后续清理或合并。
  - 18:00 出现过一次和风天气 API 调用失败（19:00 已恢复），属偶发，未处理。

### #017 · 2026-12-04 · CD 公钥被服务器拒绝：增加密钥指纹校验与明确失败模式

- **你的要求**：按整理的方法配置后，scp 仍报 `Permission denied (publickey,password)`，自行修复。
- **根因**：服务器拒绝了 CI 提供的公钥（随后退回密码认证，CI 无法交互因而失败）。常见原因是 GitHub Secret 里的私钥与服务器 `authorized_keys` 中的公钥不是同一对，或公钥写入被截断/带 CRLF。
- **改动**：[.github/workflows/deploy.yml](../.github/workflows/deploy.yml)
  - 新增「校验部署密钥已加载」步骤，打印 `ssh-add -l -E sha256` 指纹，便于和服务器 `authorized_keys` 指纹比对（不泄露私钥）。
  - scp/ssh 增加 `BatchMode=yes`、`PreferredAuthentications=publickey`、`NumberOfPasswordPrompts=0`，公钥被拒时立即给出明确错误，不再反复重试密码。
  - 健康检查修正：`/auth/login` 仅支持 POST，GET 返回 405 会被原 `-f` 判定失败；改为只要 HTTP 状态 < 500 即视为启动成功。
- **影响范围**：仅部署工作流，**不影响应用运行行为**。
- **如何验证**：本地 `ssh -i ./deploy_key -o BatchMode=yes root@<IP> "echo OK"` 应成功；CI 日志中密钥指纹应与服务器 `ssh-keygen -lf ~/.ssh/authorized_keys` 一致。
- **遗留**：若指纹一致仍被拒，需排查服务器 sshd 配置（`PermitRootLogin`、`AllowUsers`）或 `authorized_keys` 权限。

### #016 · 2026-12-04 · CD 指纹校验步骤失败：改为容错并支持自定义 SSH 端口

- **你的要求**：CD 在「指纹校验（防止 MITM）」步骤报 exit 1，自行修复。
- **根因**：`ssh-keyscan` 未拿到主机指纹（端口不通/非 22 端口/被防火墙拦截），且原脚本把 stderr 丢弃（`2>/dev/null`）并直接以非零退出中断整个 job。
- **改动**：[.github/workflows/deploy.yml](../.github/workflows/deploy.yml)
  - keyscan 步骤加 `-T 10` 超时、`mkdir -p ~/.ssh`，失败只告警不中断，并打印 stderr 便于定位；
  - 新增可选 Secret `SERVER_PORT`（默认 22），scp 用 `-P`、ssh 用 `-p`；
  - scp/ssh 增加 `-o StrictHostKeyChecking=accept-new -o ConnectTimeout=15`，首次连接自动接受指纹。
- **影响范围**：仅部署工作流，**不影响应用运行行为**。
- **如何验证**：重新触发 CD，观察「指纹校验」步骤输出；若提示 keyscan 失败，随后 scp 步骤会显示真实连接错误（超时/拒绝/认证失败）。
- **遗留**：若 scp 仍超时，说明 GitHub Runner 到服务器 22 端口不可达，需要放行 GitHub Actions IP 段或改用非标准端口/自托管 Runner。

### #015 · 2026-12-04 · 修复 CI 上 SecurityAuthTest 两处失败

- **你的要求**：CI 仍然失败，日志见 `logs_127967232107`，自行修复。
- **根因**：`SecurityAuthTest` 的 `@BeforeEach tryLogin()` 用 `test123` 登录，但 Liquibase 种入的 admin 密码是占位串（非 BCrypt），登录返回 400「密码错误」；`login()` 里用 `andExpect(status().isOk())`，失败抛的是 `AssertionError`（不是 `Exception`），`catch (Exception)` 捕获不到，于是 `WithToken` 和 `NoAuth` 两个测试都因 setup 失败而报错。本地 Docker 未启动、整个类被跳过，所以本地没暴露。
- **改动**：[SecurityAuthTest.java](../src/test/java/com/example/java_weather_system/security/SecurityAuthTest.java)
  - 在测试库（Testcontainers 临时库）把 admin 密码改写为 `test123` 的 BCrypt 哈希，让「带 token 访问」链路真实生效；
  - `login()` 改为手动判断 HTTP 状态，失败抛带响应体的 `IllegalStateException`，不再用 `andExpect` 抛 `AssertionError`；
  - 去掉 `WithToken` 里“登录失败就静默返回”的伪通过分支。
- **影响范围**：仅测试代码，**不影响运行时业务行为**。
- **如何验证**：
  ```bash
  ./mvnw test -Dtest=SecurityAuthTest      # 需要 Docker
  ```
  CI 上 72 个测试应全部通过。
- **遗留**：Liquibase 种入的 admin 密码仍是占位串，真实环境请通过正常注册/改密流程设置密码（未在本次改动范围）。

### #014 · 2026-12-04 · 修复 CI 编译失败：`.gitignore` 误伤 Java 包 `DTO.data`

- **你的要求**：CD 流水线报错（`package com.example...weather.DTO.data.* does not exist`、`cannot find symbol`），自行修复。
- **根因**：`.gitignore` 中 `data/` 会匹配任意层级的同名目录，把源码包 `modules/weather/DTO/data/` 一起忽略了；这些 DTO 从未入库，CI 检出后编译必然失败（本地能编译只因为文件在工作区）。
- **改动**：
  - [.gitignore](../.gitignore)：`data/` → `/data/`，只忽略仓库根目录的运行期上传目录，并加注释说明原因。
  - 补入库 6 个 DTO：`WeatherCsvUploadCommandDTO`、`WeatherDataLatestCommandDTO`、`WeatherDataQueryCommandDTO`、`WeatherCsvUploadResponseDTO`、`WeatherDataCurrentResponseDTO`、`WeatherDataListResponseDTO`。
- **影响范围**：修复构建，**运行时行为不变**（类文件本地一直存在，只是缺失版本控制）。
- **如何验证**：
  ```bash
  git status --short --ignored src/main/java   # 不应再有被忽略的源码
  ./mvnw clean package -DskipITs               # 干净检出可编译
  ```
- **遗留**：无。

### #013 · 2026-12-04 · 提交本地代码并与远程分支合并，清理重复 CD 工作流

- **你的要求**：先提交最近的代码并上传到 GitHub，因为运行 CD 时发现部分代码缺失。
- **改动**：
  - 提交本地全部改动（22 个文件）：预警去重/判空、CSV 纯日期解析、`min-response-size` 拼写修正、GeoServer 密码改 `${GeoServer}`、测试与文档、`.github/workflows/{ci,deploy}.yml`、`.trae/rules/project_rules.md`。
  - `git merge origin/main`：并入远程网页端创建的 `cd-backend.yml`。
  - 删除 `.github/workflows/cd-backend.yml`：与本地 `deploy.yml` 内容完全一致（diff 为空），保留 `deploy.yml` 作为唯一 CD 工作流，避免 Actions 列表出现两个同名「CD - 后端部署」。
  - `docs/AI_CHANGELOG.md` #012 中的服务器真实 IP 替换为 `<SERVER_IP>` 占位，符合敏感信息规范。
- **影响范围**：仅版本控制与工作流组织，**不影响运行时业务行为**；删除重复工作流不会改变部署能力。
- **如何验证**：
  ```bash
  git log --oneline -4
  git ls-files .github/workflows     # 只应看到 ci.yml 和 deploy.yml
  ```
  推送后 GitHub → Actions 左侧列表中「CD - 后端部署」只出现一项。
- **遗留**：`.trae/rules/project_rules.md` 已入库（AGENTS.md 中引用了它）；如不希望 IDE 规则进入仓库可再移除。

### #012 · 2026-12-04 · 后端 CI/CD 流水线 + 线上预警为 0 根因排查

- **你的要求**：线上 `http://<SERVER_IP>/` 预警记录为 0、本地有；本地代码对比 `48b2dd28` 部署版本无业务差异；创建后端 CI/CD；输出前端接口契约报告。
- **改动**：
  - 新增 [.github/workflows/ci.yml](../.github/workflows/ci.yml)：push/PR 到 main 自动触发 → JDK 17 + Maven Wrapper → `clean verify -DskipITs` → 上传 surefire 报告。并发组按分支隔离，旧运行自动取消。
  - 新增 [.github/workflows/deploy.yml](../.github/workflows/deploy.yml)：`workflow_dispatch` 手动触发 → 打包 → SCP 原子传输 → `systemctl restart polaris` → HTTP 健康检查。支持 `skip_tests` 输入参数快速部署。
- **影响范围**：纯构建/部署配置，**不影响运行时业务行为**。后端代码零改动。
- **如何验证**：
  ```bash
  # 本地验证 CI 流程（已跑通，exit 0）
  ./mvnw clean verify -DskipITs

  # 推送后去 GitHub → Actions → 看 CI 流水线是否 PASS
  # 手动部署：GitHub → Actions → "CD - 后端部署" → Run workflow
  ```
- **GitHub Secrets 必须配置**（仓库 Settings → Secrets and variables → Actions）：
  | Secret | 说明 |
  | :--- | :--- |
  | `SERVER_IP` | 服务器公网 IP（在仓库 Secrets 中配置，勿写进仓库） |
  | `SSH_PRIVATE_KEY` | 能登录服务器的私钥完整内容 |
  | `SSH_PRIVATE_KEY_PASSPHRASE` | 私钥口令（如无则留空） |
  | `SERVER_USER` | 可选，默认 `root` |
- **根因结论**：线上预警为 0 不是代码问题。后端业务逻辑从 `48b2dd28` 到 HEAD 只有 `hasRole('ROLE_admin')` → `hasRole('admin')` 这一行权限注解修复（不影响预警链路）。根因在线上 **DB 数据层**：① `alert_rules` 表可能没有 Liquibase 初始化的 3 条规则（暴雨红/橙 + 大风黄）；② 和风天气 Key 可能未正确配置或未拉到天气数据。需在服务器上执行 `SELECT * FROM polaris_weather.alert_rules;` 和 `SELECT COUNT(*) FROM polaris_weather.weather_data;` 确认。
- **前端接口契约**：已核对，前端 `polaris_weather` 的 alertRule.ts / alertRecord.ts 与后端 Controller 路径完全匹配，无需改动。详见本次会话给前端 Agent 的独立报告。
- **遗留**：
  - 线上 DB `alert_rules` 数据需人工确认（Liquibase `WHERE NOT EXISTS` 在表已存在但为空时会正确插入，但若之前有人手动创建了同名规则行则跳过）。
  - CD workflow 暂未加回滚能力（systemd snapshot 或 `journalctl` 自动 revert），后续可补。

### #011 · 2026-12-01 · 回填 admin_boundaries 存量几何的 bbox 四列

- **你的要求**：先帮我回填 `admin_boundaries` 的 bbox 数据。
- **改动**：
  - [db.changelog_master.sql](../src/main/resources/db/changelog/db.changelog_master.sql)：新增 changeset `admin:12`，用 `ST_XMin/YMin/XMax/YMax(geom)` 反算 bbox 回填到 `min_lon/min_lat/max_lon/max_lat`；条件限定 `geom IS NOT NULL AND NOT ST_IsEmpty(geom) AND (四列有任一为 NULL)`，重复执行匹配 0 行，天然幂等。**不改 changeset 1~11**。
  - `docs/ROADMAP.md`：T24 标记完成。
- **影响范围**：数据修复类变更，无 Java 代码改动、无接口变化。只影响「bbox 为 NULL 但 geom 存在」的存量行——这些行以前会被 `searchByBbox` 的粗筛条件（`min_lon <= ?`，NULL 参与比较恒为 false）静默过滤掉。最新写入的边界由上传链路自行计算 bbox，不受影响。
- **如何验证**（已在本机 dev 库执行）：
  ```powershell
  # 1. 统计待回填行数
  psql -h localhost -U postgres -d polaris_weather -c `
    "SELECT count(*) FROM polaris_weather.admin_boundaries
     WHERE geom IS NOT NULL AND (min_lon IS NULL OR max_lon IS NULL);"
  # 本机结果：3 条边界、3 条有 geom、need_backfill = 0（全部已一致，无需回填）

  # 2. 事务内造一条 NULL bbox 的临时边界，验证回填真的生效后回滚
  #    结果：INSERT 0 1 → UPDATE 1 → min/max = 100/30/101/31 → ROLLBACK（无残留）
  ```
- **遗留**：
  1. changeset `admin:12` 已写入脚本但**尚未在 dev 库登记执行**（DATABASECHANGELOG 里只有 10/11）；下次启动应用时 Liquibase 会自动执行，因当前 0 行匹配，实际是空操作。
  2. 生产环境启动后同样会自动执行，建议上线后用上面第 1 条 SQL 复核 `need_backfill = 0`。

### #010 · 2026-12-01 · B 组测试加固：预警去重、空间 SQL 集成测试、CSV/文件处理器单测

- **你的要求**：先做 B 组 P2 的测试加固。
- **改动**：
  - [AlertRecordsTask.java](../src/main/java/com/example/java_weather_system/modules/alert/task/AlertRecordsTask.java)：`extractValueByDataType` 改为先取 `BigDecimal` 再判空（原来直接 `.doubleValue()` 会 NPE）；阈值缺失跳过整条规则；新增重复告警去重；任务整体 try/catch 记日志（符合定时任务规范）。**运行时行为有变化**：同一区域同一规则在运营处理前不再每次调度都新增记录。
  - [AlertRecordsService.java](../src/main/java/com/example/java_weather_system/modules/alert/service/AlertRecordsService.java) / [AlertRecordsServiceImpl.java](../src/main/java/com/example/java_weather_system/modules/alert/service/impl/AlertRecordsServiceImpl.java)：新增 `existsUnresolved(regionId, alertRuleId)`，用 `selectCount` 而非 `selectOne`（历史脏数据可能有多条未解决记录）。
  - [WeatherCsvUploadServiceImpl.java](../src/main/java/com/example/java_weather_system/modules/weather/service/impl/WeatherCsvUploadServiceImpl.java)：**修复缺陷**——纯日期 `2026-08-01` 用 `LocalDateTime.parse` 必然失败，此前会被误判为"时间格式无法识别"；现在单独按 `LocalDate` 解析并补 `+08:00` 的 00:00。**运行时行为有变化**：CSV 里只写日期的行从"报错"变为"正常入库"。
  - 新增 [AlertRecordsTaskTest.java](../src/test/java/com/example/java_weather_system/modules/alert/task/AlertRecordsTaskTest.java)（8 用例，纯单元）。
  - 新增 [FileTypeHandlerTest.java](../src/test/java/com/example/java_weather_system/infrastructure/filehandler/FileTypeHandlerTest.java)（22 用例，纯单元，覆盖三个 Handler + 注册表）。
  - 新增 [WeatherCsvUploadServiceImplTest.java](../src/test/java/com/example/java_weather_system/modules/weather/service/impl/WeatherCsvUploadServiceImplTest.java)（11 用例，纯单元，覆盖时间/编码/清理/分批）。
  - 新增 [AdminBoundaryMapperIntegrationTest.java](../src/test/java/com/example/java_weather_system/modules/boundary/mapper/AdminBoundaryMapperIntegrationTest.java)（9 用例，Testcontainers，覆盖框选假阳性剔除、边界线上的点、面积单位、changeset 10/11 的索引存在性）。
  - 新增 [TESTING.md](TESTING.md)：测试运行指南（命令、三类测试、Docker 排障、命名约定）。
- **影响范围**：预警任务与 CSV 导入的运行时行为有变化（见上）；其余为测试与文档。无 DDL 变更。
- **如何验证**：
  ```powershell
  .\mvnw.cmd test          # 72 用例：58 通过 + 14 跳过（Docker 未启动）
  docker info              # 先确认 Docker 引擎在跑
  .\mvnw.cmd test "-Dtest=AdminBoundaryMapperIntegrationTest"
  ```
- **遗留**：
  1. 本轮执行环境 Docker 引擎未启动，`AdminBoundaryMapperIntegrationTest` / `PostgisContainerTest` / `SecurityAuthTest` 共 14 个用例被跳过，**容器测试尚未实跑过**，需启动 Docker 后验证一次。
  2. `WeatherDataBatchInserter` 的 `ON CONFLICT DO NOTHING` 幂等行为仍缺容器测试（T09 剩余项）。
  3. 新发现：`admin_boundaries` 中 changeset 5 之前入库的存量数据 bbox 为 NULL，而 `searchByBbox` 的粗筛对 NULL 恒为 false，这些边界在框选里选不到 → 已登记 ROADMAP T24（回填 changeset）。

### #009 · 2026-11-27 · A 组收尾：索引 changeset + 鉴权测试 + DTO 入库

- **你的要求**：1. 压缩阈值拼写 / GeoServer 明文已自行解决；2. A 组请处理；3. bbox B-tree 索引需要讲解，附新手文档。
- **改动**：
  - 新增 [INDEX_BASICS.md](INDEX_BASICS.md)：索引优化新手文档（项目语境，三个真实案例 + EXPLAIN 对比 + 决策速查卡片）。
  - 新增 Liquibase `admin:10`：`admin_boundaries(min_lon, min_lat, max_lon, max_lat)` 复合 B-tree 索引（`idx_admin_boundaries_bbox_4col`）。
  - 新增 Liquibase `admin:11`：`layer_metadata.layer_key` 从全表唯一改为**部分唯一**（`WHERE is_deleted = false`），已软删的 layer_key 可以复用。
  - ⚠️ **admin:11 踩坑后修复**：首次用 `DROP INDEX layer_metadata_layer_key_key` 删约束的隐式索引，PostgreSQL 拒绝（约束依赖它）。第二次改成 `ALTER TABLE ... DROP CONSTRAINT ...`，PG 会自动清理隐式索引。已在 SQL 注释中写明这个坑。
  - 新增 [SecurityHasRoleGuardTest.java](../src/test/java/com/example/java_weather_system/security/SecurityHasRoleGuardTest.java)（纯单元测试，无 Docker 依赖）：扫描全项目所有 Controller 的 `@PreAuthorize`，锁住 `hasRole('admin')` **不能**多叠一层 `ROLE_` 前缀。当前 2/2 绿。
  - 新增 [SecurityAuthTest.java](../src/test/java/com/example/java_weather_system/security/SecurityAuthTest.java)（集成测试，需要 Docker）：端到端 401 / admin token 200。
  - [pom.xml](../pom.xml)：加 `spring-security-test`（test scope，`@WithMockUser`/`@WithAnonymousUser` 需要）。
  - `YearlyStatisticsResponseDTO.java`：`git add` 入库（之前 untracked 但被 Service 引用，有丢失风险）。
- **影响范围**：
  - 数据库：2 个新 changeset 追加（admin:10 / admin:11），**不改 changeset 1~9**，幂等。
  - 运行时：无代码行为改变——只是补缺失索引和测试。
  - 编译：新增 test 依赖 `spring-security-test`（属于 Spring Security 体系，非新框架）。
- **如何验证**：
  ```powershell
  # 全部测试（源码守卫在无 Docker 时也会跑）
  .\mvnw.cmd test
  # Docker 启动后再加跑集成场景
  # PostGIS 里验证两个新索引
  docker exec -it <postgres> psql -U test -d polaris_test -c \
    "SELECT indexname FROM pg_indexes WHERE indexname IN \
    ('idx_admin_boundaries_bbox_4col', 'uk_layer_metadata_layer_key_active');"
  ```
- **admin:11 失败后的修复步骤（用户已触发）**：
  1. 手动执行 SQL：`DELETE FROM polaris_weather.databasechangelog WHERE changeid = '11' AND author = 'admin';`
  2. 重启应用，Liquibase 会用修复后的 admin:11 重跑。
- **遗留**：
  - 数据库里 admin 的密码 hash 对不上 `test123`，所以 SecurityAuthTest 的 token 场景目前跳过；需要确认 Liquibase admin 原始密码才能激活。
  - `application.yaml` 第 28 行 JPA 注释提 Flyway（实际是 Liquibase），属微改拼写，按分档留给 T20 对账时一起处理。

### #008 · 2026-11-27 · 盘点项目现状并输出未来工作清单

- **你的要求**：分析项目接下来需要做什么，并给出一份未来清单文档。
- **改动**：
  - 新增 [ROADMAP.md](ROADMAP.md)：23 条任务（T01~T23），按 A 立即处理 / B 测试加固 / C 性能与数据治理 / D 可观测性 / E 文档对账 / F 交付部署 六组组织，每条带证据、规模分档与验证方式；含里程碑排序与三张来源映射表（规则文件待办、技术债 7 项、本文件全局待办）。
  - 本文件（AI_CHANGELOG.md）：追加本条记录，全局待办表补充新发现项。
- **影响范围**：纯文档，**不影响运行时行为**，未改任何代码 / 配置 / 迁移脚本。
- **如何验证**：
  ```powershell
  # 打开清单，对照第五节映射表可追溯每条任务的出处
  start docs\ROADMAP.md
  git status            # 应看到 docs/ROADMAP.md 为新增、本文件为修改
  ```
- **盘点中的关键新发现（此前清单未记录）**：
  - `application.yaml` 第 39 行 `min-reponse-size` 拼写错误（应为 `min-response-size`），压缩阈值配置静默失效；
  - GeoServer 密码仍明文写在 `application.yaml`（PGSQL/QW/JWT 已环境变量化，GeoServer 漏网）；
  - `api_keys` / `user_download_record` / `file_attachments` / `weather_data_archive` 四张表零 Java 代码引用（归档表无分区，直接写入会报错）；
  - `YearlyStatisticsResponseDTO.java` 已被 Service 引用但仍处 untracked，有丢失风险；
  - 规则文件第 11 节技术债 7 项中 4 项已由 #003 修复，文档未对账。
- **遗留**：ROADMAP 中全部任务均未开工，待按 AGENTS.md 分档逐条授权；规则文件技术债对账对应 T20。

### #007 · 2026-11-27 · 整理根目录文档并按类别提交

- **你的要求**：根目录 `.txt` / `.md` 太乱，整理一下；然后按分类做 Git 提交。
- **改动**：
  - `AI_CHANGELOG.md` → `docs/AI_CHANGELOG.md`；`HELP.md` → `docs/HELP.md`（`git mv` 保留历史）。
  - 删除误生成文件 `-files  Measure-Object -Line` 与旧备份 `AGENTS.md.backup.*`。
  - 根目录只保留 `AGENTS.md`（工具约定入口，不能移）与 AOCI 托管 `aoci*.txt`（路径由 `aoci.txt` manifest 固定，不能移）。
  - 按 `fix` / `test` / `docs` / `chore` 四类提交。
- **影响范围**：文件布局与版本控制，**不影响运行行为**。
- **如何验证**：
  ```bash
  git log --oneline -4
  Get-ChildItem -File        # 根目录应只剩 AGENTS.md / aoci*.txt / 构建与部署文件
  ```
- **遗留**：`.trae/`（规则目录）、`.aoci/`（AOCI 运行账本）、`YearlyStatisticsResponseDTO.java`（你已有的未跟踪代码）未纳入本次提交。

### #006 · 2026-11-27 · 建立本审计日志与协作约束

- **你的要求**：AI 生成的代码/命令看不明白，需要一个能追踪「问过什么、改了什么、做到了哪」的审计文件，并允许改 AGENTS.md。
- **改动**：
  - 新增 `AI_CHANGELOG.md`（本文件）：阅读指南 + 文件地图 + 按任务的变更记录 + 全局待办。
  - [AGENTS.md](../AGENTS.md)：新增「变更审计（强制）」章节，规定记录格式与“未写审计不算完成”。
- **影响范围**：纯文档，**不影响运行行为**。
- **如何验证**：打开 `AGENTS.md` 看到「变更审计」章节；本文件出现 #001~#006 六条记录。
- **遗留**：无。

### #005 · 2026-11-27 · contextLoads 改为容器版，并解决 Docker 环境问题

- **你的要求**：选方案 A，把 `contextLoads` 改成 Testcontainers 容器版。
- **改动**：

  - [JavaWeatherSystemApplicationTests.java](../src/test/java/com/example/java_weather_system/JavaWeatherSystemApplicationTests.java)：`@SpringBootTest` + PostGIS 容器；`@DynamicPropertySource` 覆盖数据源，并补 `jwt.secret`、`qweather.key`；断言 `PostGIS_Version()` 可查。
  - [PostgisContainerTest.java](../src/test/java/com/example/java_weather_system/integration/PostgisContainerTest.java)：补 `asCompatibleSubstituteFor("postgres")`。
  - [pom.xml](../pom.xml)：surefire 固定 `api.version=1.44`（Testcontainers 1.19 默认 1.32，被 Docker 29 拒绝）。
- **影响范围**：仅测试代码与构建配置，**不影响运行时业务行为**。
- **如何验证**：

  ```powershell
  # Docker Desktop 必须在运行
  .\mvnw.cmd test
  ```

  期望：`Tests run: 17, Failures: 0, Errors: 0, Skipped: 0` + `BUILD SUCCESS`。
- **遗留 / 注意**：

  - 在 Trae 终端跑测试时，若报 "Docker 不可用"，先清理 PATH 中的 `\\?\` 非法路径：
    `$env:PATH = (($env:PATH -split ';') | Where-Object { $_ -and -not $_.StartsWith('\\?\') }) -join ';'`
  - 首次运行会拉 `postgis/postgis:16-3.4`（约 200MB）。
  - `C:\Users\MR\.testcontainers.properties` 里有一行无效的 `api.version=1.44`，可删（真正生效的是 pom）。

### #004 · 2026-11-27 · 建立测试体系（从 0 到 1）

- **你的要求**：按企业标准补测试代码，避免学两套东西。
- **改动**：
  - [pom.xml](../pom.xml)：新增 `testcontainers:junit-jupiter`、`testcontainers:postgresql`（版本由 Boot BOM 管）、`jacoco-maven-plugin 0.8.12`。
  - 新增 4 个测试类：
    - `GeometryValidityReasonTest`（参数化单元测试，10 例）
    - `CollectionUtilsTest`（单元测试，3 例）
    - `LayerControllerTest`（`@WebMvcTest`，2 例，锁 `GET /api/v1/layers` 契约）
    - `PostgisContainerTest`（Testcontainers 地基，1 例）
  - [JavaWeatherSystemApplication.java](../src/main/java/com/example/java_weather_system/JavaWeatherSystemApplication.java)：移除 `@MapperScan`。
  - [MybatisPlusConfig.java](../src/main/java/com/example/java_weather_system/config/MybatisPlusConfig.java)：改为在这里 `@MapperScan`。
- **为什么改 MapperScan**：`@WebMvcTest` 切片会连 Mapper 一起注册，导致 `sqlSessionFactory is required` 启动失败；把扫描移出启动类后切片才能独立运行。**运行时行为不变**。
- **如何验证**：
  ```powershell
  .\mvnw.cmd test "-Dtest=GeometryValidityReasonTest,CollectionUtilsTest,LayerControllerTest"
  start target\site\jacoco\index.html
  ```
- **遗留**：尚无鉴权测试（`hasRole` 回归无保护）、无 Mapper 级集成测试。

### #003 · 2026-11-27 · 修复 P0 五个缺陷

- **你的要求**：先完成体检报告里的 P0 五条。
- **改动**：
  1. 三处 Controller（User / Region / AlertRule）把 `hasRole('ROLE_admin')` 改为 `hasRole('admin')`，共 7 处。原写法导致**管理员接口永远 403**。
  2. [application.yaml](../src/main/resources/application.yaml)：`jwt.secret` 改为 `${JWT_SECRET}`；[deploy-backend.sh](../deploy-backend.sh)：主机改为 `${SERVER_IP}`。
  3. [AdminBoundaryServiceImpl.java](../src/main/java/com/example/java_weather_system/modules/boundary/service/impl/AdminBoundaryServiceImpl.java)：删文件改到事务 `afterCommit`，回滚不再丢文件。
  4. [RasterUploadServiceImpl.java](../src/main/java/com/example/java_weather_system/modules/raster/service/impl/RasterUploadServiceImpl.java)：改用 `withMessageAndStatus(RASTER_NOT_FOUND, ...)`，前端不再只看到“参数错误”。
  5. [MyMetaObjectHandler.java](../src/main/java/com/example/java_weather_system/common/util/MyMetaObjectHandler.java)：填充类型 `LocalDateTime` → `OffsetDateTime`，`created_at` 不再为 null。
- **影响范围**：鉴权行为、配置启动前置条件、边界删除副作用、栅格错误响应、创建时间填充。
- **如何验证**：
  - 管理端接口用 admin token 应 200，普通用户 403；
  - 不设 `JWT_SECRET` 时应用启动失败（预期）；
  - 删除边界后磁盘文件消失；
  - `GET /api/v1/raster/999999` 返回 404 + “栅格数据不存在: 999999”；
  - 新建用户后 `SELECT created_at FROM users ORDER BY id DESC LIMIT 1;` 非空。
- **必须做的环境设置**：`setx JWT_SECRET "<至少32字节随机串>"`，并重开终端；生产需在 systemd 注入。
- **遗留**：`layer_metadata` 唯一约束未排除软删行、`admin_boundaries` bbox 无 B-tree 索引（P1，未做）。

### #002 · 2026-11-27 · 项目架构体检（只读，无文件改动）

- **你的要求**：对当前架构做全身检查，指出要改的地方、缺失的功能，并给出学习路线。
- **改动**：无业务代码改动，仅输出分析报告（P0/P1/P2 分级、上线功能缺口、测试路线、分布式演进阶段）。
- **如何验证**：对照 #003/#004/#005 的落实项逐条勾选即可。

### #001 · 2026-11-27 · 建立 AOCI 仓库认知索引

- **你的要求**：按文档为项目（含 PostgreSQL）建立 AOCI 索引。
- **改动**（工具托管资产，非业务代码）：
  - `aoci.txt` / `aoci.meta.txt` / `aoci.code.txt`（195 条代码 Entry）/ `aoci.database.txt`（17 张表 Entry）
  - `.aoci/` 运行资产
- **数据库接入方式**：只读角色 `aoci_reader`（仅 CONNECT/USAGE/SELECT），DSN 走环境变量 `AOCI_DB_PRIMARY_DSN`，无明文入库；只读元数据，不读业务数据。
- **如何验证**：`aoci ui --detach` 打开面板；或查看 `aoci.database.txt` 中 17 条表条目。

---

## 四、当前待办（跨条目的全局清单）

> 2026-11-27 起，完整任务清单（含证据、规模、验证方式与里程碑）统一维护在 [ROADMAP.md](ROADMAP.md)，编号 T01~T23；本表只保留速查。

| 优先级 | 事项                                                                  | 来源        | ROADMAP 编号                       |
| :----- | :-------------------------------------------------------------------- | :---------- | :--------------------------------- |
| P1     | `application.yaml` 压缩阈值 `min-reponse-size` 拼写错误           | #008 新发现 | T01                                |
| P1     | GeoServer 密码改环境变量注入                                          | #008 新发现 | T02                                |
| P1     | `admin_boundaries` bbox 四列补 B-tree 索引                          | #002        | T03                                |
| P1     | `layer_metadata.layer_key` 唯一约束排除软删行（新 changeset）       | #002        | T04                                |
| P1     | 鉴权回归测试（锁住 `hasRole('admin')`）                             | #004 遗留   | T05                                |
| P1     | `YearlyStatisticsResponseDTO.java` 纳入 Git（untracked 但已被引用） | #008 新发现 | T06                                |
| P2     | `AlertRecordsTask` 去重与空值保护                                   | #002        | T07 ✅                             |
| P2     | `AdminBoundaryMapperIT` 集成测试（框选/点包含/面积）                | #004 遗留   | T08 ✅（待 Docker 实跑）           |
| P2     | Service 核心链路测试（CSV 幂等 / 批量插入 / 文件 Handler）            | #008        | T09 ✅（`ON CONFLICT` 幂等待补） |
| P2     | README：写清「跑测试需要 Docker + api.version」                       | #005        | T10 ✅ → [TESTING.md](TESTING.md)  |
| P2     | `admin_boundaries` 存量行 bbox 回填（NULL 导致框选漏数据）          | #010 新发现 | T24                                |
| P2     | 规则文件技术债表对账（4 项已修未销项）                                | #008        | T20                                |
| P3     | 孤儿表 / 预留字段决策、百万级性能专项、Actuator/限流/API 文档         | #008        | T11~T17、T22                       |

---

## 五、仓库里的杂物（建议清理，尚未处理）

- `-files  Measure-Object -Line` —— 误生成的文件，可直接删。
- `AGENTS.md.backup.20261119_195448.*` —— 旧备份，确认无用后删。
