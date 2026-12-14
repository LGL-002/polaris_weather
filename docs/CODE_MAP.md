# 代码地图（CODE_MAP）

> 目的：从「我想改某个功能」快速定位到「该读哪几个文件」。
> 路径均相对 `src/main/java/com/example/java_weather_system/`（测试代码另有说明）。
> 类名以仓库实际为准，若发现与本文不符，以代码为准并在 `docs/AI_CHANGELOG.md` 记录勘误。

---

## 1. 业务模块

| 模块 | 目录 | Controller | 核心 Service | 涉及表 |
| :--- | :--- | :--- | :--- | :--- |
| 认证 | `modules/auth` | `AuthController` | `AuthService(+Impl)` | `users` |
| 用户 | `modules/user` | `UserController` | `UserService(+Impl)` | `users` |
| 区域 | `modules/region` | `RegionController` | `RegionService(+Impl)` | `regions` |
| 行政边界 | `modules/boundary` | `AdminBoundaryController` | `AdminBoundaryService(+Impl)` | `admin_boundaries`、`layer_metadata` |
| 天气数据 | `modules/weather` | `WeatherDataController`、`WeatherCsvController`、`WeatherForecastController`、`WeatherStatisticsController` | `WeatherDataService`、`WeatherCsvUploadService`、`WeatherForecastService` | `weather_data`、`weather_forecast` |
| 预警 | `modules/alert` | `AlertRuleController`、`AlertRecordsController` | `AlertRuleService`、`AlertRecordsService` | `alert_rules`、`alert_records` |
| 采集点 | `modules/station` | `StationController` | `StationService(+Impl)` | `stations` |
| 栅格 | `modules/raster` | `RasterController` | `RasterUploadService(+Impl)` | `raster_data`、`layer_metadata` |
| 图层目录 | `modules/layer` | `LayerController` | `LayerMetadataService(+Impl)` | `layer_metadata` |
| 统计看板 | `modules/stats` | `StatsController`、`DashboardController` | `StatsService(+Impl)` | 聚合查询（无独立表） |

### 定时任务（`task` 包）

| 类 | 位置 | 职责 |
| :--- | :--- | :--- |
| `WeatherDataTask` | `modules/weather/task` | 每小时整点拉取各区域实时天气，成功后触发预警检测 |
| `AlertRecordsTask` | `modules/alert/task` | 预警检测；`detectAlert()` 同时供管理员手动触发接口复用 |

---

## 2. 技术能力层（infrastructure）

| 目录 | 关键类 | 说明 |
| :--- | :--- | :--- |
| `infrastructure/qweather` | 和风天气客户端 + DTO + 配置 | 外部 API 调用，超时可配置 |
| `infrastructure/storage` | `StorageService`、`StorageServiceImpl`、`StorageConfig` | 本地文件存取，未来可替换为云存储 |
| `infrastructure/filehandler` | `FileUploadService`、`FileTypeHandler`、`FileTypeHandlerRegistry`、`impl/*` | 文件上传三层抽象；新增类型只加 Handler |
| `infrastructure/geoserver` | `GeoServerClient`、`GeoServerConfig`、`GeoServerInitializer` | REST 封装，幂等，4xx/5xx 转异常 |

---

## 3. 通用与横切

| 目录 | 内容 | 何时读 |
| :--- | :--- | :--- |
| `common/response` | `Result<T>`、`PageResponseDTO<T>` | 所有接口返回 |
| `common/exception` | `BusinessException`、`ResultCode`、`GlobalExceptionHandler` | 排查错误码、异常文案 |
| `common/enums` | `LayerType`、`LayerSourceType`、`LayerCategory`、`UploadMode` | 图层、上传相关 |
| `common/util` | `CollectionUtils`、`CsvHeaderUtils`、`MyMetaObjectHandler`、`ResponseUtil` | 批量操作、CSV 表头、自动填充 |
| `common/config` | `CacheConfig`（Caffeine） | 缓存失效问题 |
| `config` | `SecurityConfig`、`WebConfig`（统一加 `/api/v1`）、`MybatisPlusConfig`、CORS、上传配置 | 路由前缀、鉴权、分页 |
| `security` | `JwtAuthenticationFilter`、`JwtTokenUtil`、`SecurityUtils`、`handler/*` | 401/403、取当前用户 |

---

## 4. 数据库与迁移

| 项 | 位置 | 说明 |
| :--- | :--- | :--- |
| 迁移脚本 | `src/main/resources/db/changelog/db.changelog_master.sql` | 所有 DDL/DML 变更；changeset `admin:1` ~ `admin:13` |
| 关键表 | `weather_data`、`admin_boundaries`、`raster_data`、`layer_metadata`、`stations`、`users`、`alert_rules`、`alert_records` | 表约定见 `project_rules.md` 第 6 节 |
| 空间字段 | `geom GEOMETRY(...,4326)`、bbox 四列 | 不映射实体，Mapper 手写 SQL |

> 新增 DDL 一律**追加新 changeset**，禁止修改已执行的 changeset。

---

## 5. 配置与部署

| 项 | 位置 |
| :--- | :--- |
| 应用配置 | `src/main/resources/application.yaml`（敏感值用环境变量占位） |
| CI | `.github/workflows/ci.yml`（push/PR 到 main 编译 + 测试） |
| CD | `.github/workflows/deploy.yml`（手动触发：打包 → scp → 重启 → 健康检查） |

> 前端契约文档不在本仓库保存：前端要接入新接口时，由项目负责人按需让 AI 生成一份说明并转发。

---

## 6. 测试

| 类型 | 位置 | 说明 |
| :--- | :--- | :--- |
| 单元测试 | `src/test/java/...` | 任务逻辑、CSV 解析、文件处理器、权限守卫等 |
| 集成测试 | `PostgisContainerTest`、`AdminBoundaryMapperIntegrationTest` | Testcontainers + PostGIS；**无 Docker 时自动跳过** |
| 安全测试 | `SecurityAuthTest`、`SecurityHasRoleGuardTest` | 登录链路与 `@PreAuthorize` 写法守卫 |

> 本地无 Docker 时，集成测试被跳过属于正常现象，不代表通过。

---

## 7. 「我想改 X」索引

| 需求 | 阅读顺序 |
| :--- | :--- |
| 改预警判定规则 / 阈值 | `AlertRecordsTask` → `AlertRuleService` → `alert_rules` 表 → `alert_records` 表 |
| 改天气采集频率 / 数据源 | `WeatherDataTask` → `WeatherDataService` → `infrastructure/qweather` |
| 新增图层来源 | `LayerMetadataService` → `LayerController` → `common/enums/LayerSourceType` |
| 新增可上传文件类型 | `infrastructure/filehandler/impl/*` → `FileTypeHandlerRegistry` |
| 改栅格发布流程 | `RasterUploadService` → `infrastructure/geoserver/GeoServerClient` |
| 改空间查询 / 框选 | `AdminBoundaryMapper`（手写 SQL，注意两级过滤） |
| 改鉴权 / 401 403 | `config/SecurityConfig` → `security/JwtAuthenticationFilter` → `security/handler/*` |
| 新增接口 | 对应模块 `controller` → `service` → `DTO/command|response`；前端要接入时由负责人决定是否生成接口说明 |
| 改数据库结构 | `db.changelog_master.sql` 追加 changeset → 实体字段 → Mapper |
| 查某次改动为什么发生 | `docs/AI_CHANGELOG.md`（按编号倒序） |
| 查前端为什么报错 | 找项目负责人要前端反馈原文（仓库不再保存 INBOX），再用 `controller` + `DTO` 对照 |
