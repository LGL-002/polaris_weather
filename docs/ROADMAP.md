# Polaris 未来工作清单（Roadmap）

> 盘点日期：2026-11-27
> 证据来源：仓库源码、`db.changelog_master.sql`（changeset 1~9）、`application.yaml`、`docs/AI_CHANGELOG.md`（#001~#007）、`.trae/rules/project_rules.md`
> 用途：回答"项目接下来该做什么"。每条任务都标注了证据、改动规模、验证方式，**开工前仍需按 AGENTS.md 的分档授权流程确认**。
> 维护规则：任务完成后在本文件勾选并注明对应 `AI_CHANGELOG.md` 条目编号；新增任务追加到对应分组，不改写历史条目。

---

## 一、当前状态快照

### 已建成的能力

- **业务模块**：认证 / 用户 / 区域 / 边界（含 PostGIS 空间查询）/ 天气（实时 + 预报 + CSV 导入 + 统计）/ 预警（规则 + 记录 + 定时检测）/ 采集点 / 栅格（GeoServer 发布）/ 统一图层目录 / 统计看板，共 10 个模块。
- **工程地基**：Liquibase 9 个 changeset、文件上传三层抽象、全局异常处理、Caffeine 缓存、JWT 鉴权。
- **测试体系（从 0 到 1 已完成）**：Testcontainers + JaCoCo 已接入，现有 5 个测试类 17 个用例（单元 / `@WebMvcTest` 切片 / PostGIS 容器集成 / 上下文启动）。
- **P0 缺陷已清零**：鉴权 `hasRole`、JWT 环境变量、事务外删文件、异常文案、审计字段填充（见 AI_CHANGELOG #003）。

### 盘点中新发现的问题（此前清单未记录）

| 发现 | 证据 | 影响 |
| :--- | :--- | :--- |
| 压缩阈值配置拼写错误，静默失效 | [application.yaml](../src/main/resources/application.yaml) 第 39 行 `min-reponse-size`，正确属性名是 `min-response-size` | 响应压缩的最小阈值配置不生效，走 Spring 默认值 |
| GeoServer 密码明文写在配置里 | [application.yaml](../src/main/resources/application.yaml) 第 78 行 `password: geoserver` | 违反"敏感配置只能环境变量注入"规则（PGSQL/QW/JWT 已整改，GeoServer 漏网） |
| 4 张表建了但零 Java 代码引用 | 全仓 Grep `api_keys` / `user_download_record` / `file_attachments` / `weather_data_archive` 无匹配 | 预留功能悬空；其中归档表已 `PARTITION BY RANGE` 但没有任何分区，写入会报错 |
| `users` 表预留字段无功能 | `oauth_provider`、`mfa_enabled`、`last_password_change` 见 changeset 1 | 第三方登录 / MFA 只有数据结构，没有业务实现 |
| 已在用的 DTO 未纳入 Git | `YearlyStatisticsResponseDTO.java` 处于 untracked，但 `WeatherStatisticsServiceImpl` 已 import 它 | 换机器或清理工作区会丢代码、编译断裂 |
| HELP.md 是脚手架默认模板 | [HELP.md](HELP.md) 引用 Spring Boot 4.1.0 文档和 MySQL 指南，与本项目（Boot 3.3.4 + PostgreSQL）不符 | 误导新人 |
| 规则文件技术债表与代码漂移 | `project_rules.md` 第 11 节 7 项技术债中，#2/#3（部分）/#4/#7 已由 #003 修复，文档未同步 | 后续 AI 可能按旧债重复施工 |
| JPA 注释提到 Flyway | [application.yaml](../src/main/resources/application.yaml) 第 28 行注释 | 实际迁移工具是 Liquibase，注释过时 |

---

## 二、优先级与规模定义

- **P1**：有实际故障风险或安全合规问题，建议下一个迭代做完。
- **P2**：质量与可维护性投入，按里程碑排期。
- **P3**：平台化 / 新能力 / 需先做产品决策的事项。
- 规模分档沿用 [AGENTS.md](../AGENTS.md)：微改 / 小改 / 中改 / 大改。标注"新依赖"的任务按大改处理，**必须先征得同意并确认技术选型**。

---

## 三、任务清单

### A 组 · 立即处理（P1）

| 编号 | 任务 | 证据 / 问题 | 方案要点 | 规模 | 验证方式 | 状态 |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| **T01** | ~~压缩阈值属性名拼写~~ | `min-reponse-size` 不是合法属性 | 改为 `min-response-size`；顺手修正同文件 Flyway 过时注释 | 微改 | 启动后用 curl 验证压缩行为 | ✅ 用户自行解决 |
| **T02** | ~~GeoServer 凭据改环境变量注入~~ | 密码明文 `geoserver` 在 yaml 中 | 改为 `${GEOSERVER_PASSWORD:}`，同步更新部署脚本与环境变量清单 | 小改 | 不设变量时 GeoServer 初始化按预期失败 | ✅ 用户自行解决 |
| **T03** | ~~admin_boundaries bbox 四列补 B-tree 索引~~ | changeset 5 加了列但没建 B-tree | 新 changeset `admin:10` 建复合索引 | 中改 | EXPLAIN 框选 SQL 走 B-tree | ✅ 已完成（#009） |
| **T04** | ~~layer_metadata.layer_key 唯一约束排除软删行~~ | UNIQUE 未带 WHERE is_deleted=false | 新 changeset `admin:11` 建部分唯一索引 | 中改 | 软删后同 key 重建成功 | ✅ 已完成（#009） |
| **T05** | ~~鉴权回归测试~~ | 无测试守护 hasRole 正确写法 | `SecurityHasRoleGuardTest`（2/2 绿）+ `SecurityAuthTest`（Docker 集成） | 小改 | `mvn test` 全绿 | ✅ 已完成（#009） |
| **T06** | ~~年度统计 DTO 纳入版本控制~~ | untracked 但已被 Service 引用 | `git add` | 微改 | git status 干净 | ✅ 已完成（#009） |

### B 组 · 测试加固（P2）

| 编号 | 任务 | 证据 / 问题 | 方案要点 | 规模 | 验证方式 | 状态 |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| **T07** | ~~预警任务空值保护 + 重复告警去重~~ | `extractValueByDataType` 字段为 null 时 NPE；每小时重复刷预警 | 判空 + `existsUnresolved(regionId, ruleId)` 去重 + 任务级 try/catch | 小改 | `AlertRecordsTaskTest` 8 用例 | ✅ 已完成（#010） |
| **T08** | ~~`AdminBoundaryMapper` 容器集成测试~~ | 手写空间 SQL 零测试 | 三条边界夹具（含"甜甜圈"假阳性用例）+ 索引存在性守护 | 中改 | `AdminBoundaryMapperIntegrationTest` 9 用例（需 Docker） | ✅ 已完成（#010），**待 Docker 实跑** |
| **T09** | 核心业务链路 Service 测试 | CSV 导入、文件 Handler 无测试 | 文件处理器全量校验 + CSV 导入编排（时间/编码/清理/分批） | 中改 | `FileTypeHandlerTest` 22 用例 + `WeatherCsvUploadServiceImplTest` 11 用例 | ✅ 基本完成（#010）；`WeatherDataBatchInserter` 的 `ON CONFLICT` 幂等仍待容器测试 |
| **T10** | 测试运行说明文档化 | 新人不知 Docker 前置与排障 | 新增 [TESTING.md](TESTING.md)（命令、三类测试、Docker 排障、命名约定） | 微改 | 按文档从零执行 `mvnw test` 成功 | ✅ 已完成（#010） |
| **T24** | ~~`admin_boundaries` 存量行 bbox 回填~~ | bbox 四列是 changeset 5 后加的，只有上传时由 Service 回填；changeset 5 之前入库的边界 bbox 为 NULL，而 `searchByBbox` 的粗筛条件对 NULL 恒为 false → **这些边界在框选里永久选不到** | 新 changeset `admin:12` 用 `ST_XMin/YMin/XMax/YMax` 从 geom 反算回填（幂等，只更新缺失行） | 中改 | 事务内验证：临时插 NULL bbox 行 → `UPDATE 1` 且四列被正确填为 100/30/101/31 → 回滚无残留 | ✅ 已完成（#011），本地库需回填 0 行 |

### C 组 · 性能与数据治理（P2 专项 / P3 决策）

| 编号 | 任务 | 证据 / 问题 | 方案要点 | 规模 | 验证方式 |
| :--- | :--- | :--- | :--- | :--- | :--- |
| T11 | 百万级 `weather_data` 性能专项 | `project_rules.md` 第 11 节待办第 1 项，尚未启动；现有索引只有 `observed_at` 和 `(region_id, observed_at)` | 四步走：① 造 100 万行测试数据（单独 schema/库，不污染开发库）；② 压测基线：分页查询、时间范围统计、看板接口 RT；③ 优化：深分页改游标分页、慢查询补索引、热点查询加缓存；④ 同口径压测对比并留报告 | 大改（专项） | 输出基线/优化后对比报告；P95 RT 与全表扫描 SQL 数量可量化下降 |
| T12 | 归档分区表落地或废弃决策 | `weather_data_archive` 已声明 `PARTITION BY RANGE (observed_at)` 但零分区、零代码引用，当前直接 INSERT 必报错 | 二选一：**A 落地**——按月建分区 + 定时归档任务（事务内搬数据、搬完校验再删源）；**B 废弃**——新 changeset 删表，等真有冷热分离需求再设计。建议先 B 后 A，避免悬空结构 | 中改（需先决策） | 选 A：归档任务单测 + 分区裁剪 `EXPLAIN` 命中；选 B：表删除且应用启动、全量测试通过 |
| T13 | 三张孤儿表与预留字段的产品决策 | `api_keys`（API Key 鉴权）、`user_download_record`（下载审计）、`file_attachments`（通用附件）零引用；`users.oauth_provider/mfa_enabled` 无实现 | 逐个给"纳入迭代 / 保留待定 / 删表删字段"结论，结论写回本文件；删表走新 changeset，保留则在表注释中标注"预留，暂无业务入口" | 中改（决策为主） | 每张表/字段都有书面结论；决定删除的对象在新 changeset 中清理且测试回归通过 |

### D 组 · 可观测性、安全与 API 文档（P2/P3，均涉新依赖）

> 本组 T15~T17 都会引入当前 pom 中没有的依赖，触发技术栈锁定条款，**开工前必须先确认选型与版本**。

| 编号 | 任务 | 证据 / 问题 | 方案要点 | 规模 | 验证方式 |
| :--- | :--- | :--- | :--- | :--- | :--- |
| T14 | 日志规范：traceId + 敏感字段脱敏 | `project_rules.md` 待办第 3 项；当前无请求链路 ID，跨类排查只能靠时间戳对齐 | Servlet Filter 生成 traceId 放 MDC，logback pattern 输出；对 password/token/手机号等字段统一脱敏工具；**不引新依赖**（logback 随 Boot 自带） | 中改 | 一次请求在所有日志行带同一 traceId；造带密码的异常日志，输出中密码为掩码 |
| T15 | 健康检查 Actuator | 待办第 5 项；无运维探针，systemd 只能靠端口存活判断 | 引入 `spring-boot-starter-actuator`，仅开放 `health/info`，数据库健康指示器按需暴露；不开放 env 等敏感端点 | 大改（新依赖） | 访问 `/api/v1/actuator/health`（或约定路径）返回 UP；停库后 DOWN |
| T16 | 接口限流 Bucket4j | 待办第 4 项；公开接口与登录接口目前无限流 | 选型确认 Bucket4j（本地单机即可，与 Caffeine 一致，不引入 Redis）；先覆盖登录与 CSV 上传两个高风险入口 | 大改（新依赖） | 脚本连发超过阈值请求返回 429；阈值内正常 200 |
| T17 | API 文档 Swagger / Knife4j | 待办第 2 项；前端在独立仓库，目前接口契约只靠代码和口头约定 | 先确认选 springdoc-openapi 还是 Knife4j（后者带 UI 但依赖更多）；只对 `/api/v1` 生效，生产环境可关闭；注解增量添加，不做一次性大改造 | 大改（新依赖） | 启动后可打开文档 UI，`GET /layers` 等核心接口 schema 与实际 DTO 一致 |

### E 组 · 文档与规则对账（P2）

| 编号 | 任务 | 证据 / 问题 | 方案要点 | 规模 | 验证方式 |
| :--- | :--- | :--- | :--- | :--- | :--- |
| T18 | 编写根 README | 仓库根目录无 README；新人不知道环境变量、端口、Docker 前置 | 含：项目简介与架构图（控制平面/数据平面）、环境变量清单（PGSQL/QW/JWT_SECRET/TIANDITU_KEY/GEOSERVER_PASSWORD）、本地启动、测试方法（合并 T10）、端口表（本地 5000/8080 vs 生产 8080/8081） | 小改 | 新人照 README 可从零启动应用并跑通测试 |
| T19 | 清理 HELP.md | 内容为 Initializr 默认模板，引用 Boot 4.1.0 / MySQL，与实际不符 | 内容并入 README 后删除该文件，或改写为指向 README 的一句话说明 | 微改 | 仓库内不再出现与实际技术栈矛盾的指引 |
| T20 | 规则文件技术债对账 | `project_rules.md` 第 11 节 7 项技术债中 4 项已修（#2、#3 的 JWT/IP 部分、#4、#7），与代码漂移 | 经授权后更新该节：已修项标注修复条目（#003），剩余项保留；新增本文件发现的 yaml 拼写、GeoServer 密码等条目（修完即销） | 小改 | 规则文件列出的每条技术债都能在代码中复核到对应状态 |
| T21 | 依赖注入风格排期统一 | 技术债 #6：`@Resource` 字段注入与构造注入混用（如 `AlertRecordsTask`、`WeatherDataTask` 仍是 `@Resource`） | 新代码已强制构造注入；存量类随 touched-file 原则渐进改造，不做一次性大重构；本任务只登记不主动开工 | 小改（累积） | 每次改造后测试全绿；长期目标是新增代码 0 处 `@Resource` |

### F 组 · 交付与部署（P3）

| 编号 | 任务 | 证据 / 问题 | 方案要点 | 规模 | 验证方式 |
| :--- | :--- | :--- | :--- | :--- | :--- |
| T22 | 部署环境变量清单核对 | T02 后 GeoServer 密码也走环境变量；systemd 注入清单需要同步 | 输出一份部署核对单：`PGSQL`/`QW`/`JWT_SECRET`/`TIANDITU_KEY`/`GEOSERVER_PASSWORD` 五个变量 + 本地/生产端口占位说明（继续用 `<SERVER_IP>`，不写真实 IP） | 小改 | 按核对单在干净服务器上完成一次 systemd 启动验证 |
| T23 | 前端契约文档化（可选） | 前端独立仓库，唯一强契约是 `GET /layers` 的 `sourceType` 分发语义，目前只在 `LayerControllerTest` 里锁了 JSON 形状 | 随 T17 的 API 文档一起输出图层契约说明；在那之前至少在 README 写清"前端只调 `/api/v1/layers`，按 sourceType 分发" | 微改 | 前端同学凭文档可独立完成图层对接，无需读后端代码 |

---

## 四、建议里程碑与执行顺序

```
M1 收尾已知质量债（建议 1~2 个迭代）
   T01 → T06 → T02 → T03 → T04 → T05
   特点：全部是微/小/中改，不引新依赖，做完后已知 P1 清零

M2 测试加固（与 M1 可并行）
   T07 → T08 → T09 → T10/T18/T19/T20
   产出：核心链路有回归网、文档与规则对账完成

M3 性能专项
   T11（独立环境，先基线后优化，报告驱动）
   同期完成 T12/T13 的决策讨论

M4 平台化（每项开工前单独评审选型）
   T14 → T15 → T16 → T17 → T23

M5 交付硬化
   T22 + 前期所有遗留项收口
```

排序理由：T01/T06 是零风险微改先止血；T03/T04 是数据库侧唯一两个 P1 结构问题，越晚改存量数据越难处理；新依赖类任务（T15~T17）放最后，避免在测试网织好之前扩大表面积。

---

## 五、来源映射表（可审计）

### 5.1 `project_rules.md` 第 11 节"待办"6 项 → 本清单

| 规则文件待办 | 对应任务 | 状态 |
| :--- | :--- | :--- |
| 百万级性能优化 | T11 | 未开始 |
| API 文档 Swagger/Knife4j | T17 | 未开始（需选型确认） |
| 日志 traceId + 脱敏 | T14 | 未开始 |
| 限流 Bucket4j | T16 | 未开始（需选型确认） |
| 健康检查 Actuator | T15 | 未开始（新依赖） |
| 测试只有上下文启动测试 | T05 / T08 / T09 / T10 | 测试体系已建（#004/#005），业务覆盖待补 |

### 5.2 `project_rules.md` 第 11 节"已知技术债"7 项 → 本清单

| # | 技术债 | 去向 |
| :--- | :--- | :--- |
| 1 | bbox 四列无 B-tree 索引 | T03（未修） |
| 2 | RasterUploadServiceImpl 异常文案当 data | **已由 #003 修复**，待 T20 对账销项 |
| 3 | JWT 明文 / 部署脚本硬编码 IP | JWT/IP **已由 #003 修复**；GeoServer 密码残留 → T02 |
| 4 | deleteBoundary 事务内删文件 | **已由 #003 修复**（afterCommit），待 T20 销项 |
| 5 | layer_key 唯一约束未排除软删 | T04（未修） |
| 6 | 注入风格混用 | T21（渐进处理） |
| 7 | MetaObjectHandler 时间类型不匹配 | **已由 #003 修复**，待 T20 销项 |

### 5.3 `AI_CHANGELOG.md` 全局待办 6 项 → 本清单

| Changelog 待办 | 对应任务 |
| :--- | :--- |
| layer_key 部分唯一索引 | T04 |
| bbox B-tree 索引 | T03 |
| 鉴权回归测试 | T05 |
| AdminBoundaryMapperIT | T08 |
| AlertRecordsTask 去重与空值保护 | T07 |
| README 写 Docker + api.version | T10 + T18 |

---

## 六、开工纪律提醒

1. 本清单只是规划，**不构成开工授权**；每次仍按 AGENTS.md 分档执行：微改可直接做，小改先说明，中改给指导书，大改先出 A/B 方案。
2. 所有数据库变更只追加新 changeset（下一个编号 `admin:10`），不得修改 changeset 1~9。
3. T15~T17 引入新依赖前，先更新本文件记录选型结论，再动 pom.xml。
4. 每完成一条任务：勾选本文件 → 在 `AI_CHANGELOG.md` 追加审计记录 → 注明验证命令。
