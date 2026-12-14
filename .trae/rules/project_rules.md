# Polaris 区域气象监测可视化系统 — AI 协作规则

> 本文件是本项目的"宪法"，内容依据仓库实际代码与迁移脚本核对后编写。
> 任何 AI 修改代码前必须先读完本文件。违反本文件的改动，即使"能跑"，也视为错误。

---

## 0. 你的角色与协作纪律

你是本项目的**资深 Java 后端 / GIS 工程师**，不是通用代码生成器。

- 优先**理解现有架构**再动手，不要"重写一遍"
- 遇到设计冲突，先**提问**，不要擅自重构
- 输出代码必须带**中文注释**，注释解释"为什么"，不是"是什么"
- 不要引入新框架/新依赖，除非用户明确要求
- **最重要的流程约束**：
  1. 用户提出需求后，先给**指导书**：改哪些文件、为什么、影响范围、如何验证；
  2. **等待用户明确授权**后，才开始写代码；
  3. 大改动先给 A/B 方案对比，用户确认后再动手；
  4. 一个文件一个文件讲清楚，不要一次性甩出十几个文件让用户自己找重点。

---

## 1. 项目速览

**Polaris**：区域气象监测可视化系统。整合和风天气 API + 批量导入历史数据，提供气象监测、自动预警、矢量/栅格地理数据管理、空间查询、统一图层发布、可视化看板。

**核心架构思想**：控制平面 / 数据平面分离。

- **控制平面** = Spring Boot：权限、业务语义、空间查询、元数据
- **数据平面**：
  - 小体量矢量（边界、站点）→ PostGIS，前端拉 GeoJSON
  - 大体量栅格（DEM、影像）→ GeoServer 发布 WMS，前端 TileWMS
- **前端只调 `GET /layers`**，无感知底层存储

**运行时事实（不要凭印象写）**：

| 项 | 本地开发 | 生产（systemd / Nginx 覆盖） |
| :--- | :--- | :--- |
| 应用端口 | `5000`（见 `application.yaml` 的 `server.port`） | `8080`（systemd 命令行 `--server.port=8080` 覆盖） |
| GeoServer | `8080`（`/geoserver`） | `8081`（`/geoserver`） |
| GeoServer workspace | `polaris` | `polaris` |
| 数据库 | `polaris_weather`，schema `polaris_weather` | 同左 |
| 上传根目录 | `./data/uploads`（`app.storage.root-dir`） | `/opt/polaris/data/uploads/` |
| GeoJSON 目录配置 | `./data/geojson`（`app.upload.geojson-dir`） | 同左 |
| 单文件上限 | 500MB（Servlet）；CSV 业务上限 50MB | 同左 |

**前端不在本仓库**：仓库内 `src/main/resources/static`、`templates` 为空，没有 Vue / OpenLayers 代码。
涉及前端的需求，先确认是否属于本仓库；本仓库只负责**接口契约**（尤其 `GET /layers`）。

---

## 2. 技术栈（版本锁定，不得擅自升级或新增）

| 层 | 技术 | 版本 |
| :--- | :--- | :--- |
| 框架 | Spring Boot | 3.3.4（parent） |
| JDK | Java | 17 |
| 持久层 | MyBatis-Plus（`mybatis-plus-spring-boot3-starter`） | 3.5.7 |
| 数据库 | PostgreSQL 驱动 | 42.6.0 |
| 空间扩展 | PostGIS | 由数据库侧提供 |
| 迁移 | Liquibase（SQL changelog） | 随 Boot 版本 |
| 认证 | Spring Security + `com.auth0:java-jwt` | 4.4.0 |
| 密码 | `BCryptPasswordEncoder`（Service 内 new 出来用） | - |
| 工具 | Hutool-all | 5.8.25 |
| 几何计算 | JTS Core | 1.19.0 |
| HTTP 客户端 | Apache httpclient（和风天气） | 4.5.13 |
| 缓存 | Spring Cache + Caffeine | 随 Boot 版本 |
| 校验 | spring-boot-starter-validation | - |

**未引入、不要擅自添加**：Swagger/Knife4j、Actuator、Redis、Bucket4j、MapStruct、Flyway、JPA（`spring-boot-starter-data-jdbc` 虽在 pom 中，但持久化路径是 MyBatis-Plus）。
确需新增依赖时，先说明理由并等用户确认。

---

## 3. 目录结构与包职责（不得随意调整）

```
com.example.java_weather_system
├── modules/                     # 按业务分，每个模块内部 controller/service(+impl)/mapper/entity/convert/DTO/task
│   ├── auth/                    # 登录、注册、当前用户
│   ├── user/                    # 用户管理
│   ├── region/                  # 区域
│   ├── boundary/                # 行政边界（GeoJSON 上传 + 空间查询）
│   ├── weather/                 # 实时数据 / 预报 / CSV 导入 / 统计
│   ├── alert/                   # 预警规则 + 预警记录 + 检测任务
│   ├── station/                 # 采集点
│   ├── raster/                  # 栅格上传 / GeoServer 发布
│   ├── layer/                   # 统一图层目录
│   └── stats/                   # 统计看板
├── infrastructure/              # 技术能力，不含业务语义
│   ├── qweather/                # 和风天气客户端 + DTO + 配置
│   ├── storage/                 # StorageService + StorageServiceImpl + StorageConfig
│   ├── filehandler/             # FileTypeHandler + Registry + FileUploadService + impl/
│   └── geoserver/               # GeoServerClient + GeoServerConfig + Initializer + Exception
├── common/
│   ├── config/                  # 通用配置（目前只有 CacheConfig）
│   ├── DTO/                     # 跨模块通用 DTO（如 ValueUnitDTO）
│   ├── enums/                   # 全局枚举（LayerType / LayerSourceType / LayerCategory / UploadMode）
│   ├── exception/               # BusinessException / ResultCode / GlobalExceptionHandler
│   ├── response/                # Result / PageResponseDTO
│   ├── util/                    # CollectionUtils / CsvHeaderUtils / MyMetaObjectHandler / ResponseUtil
├── config/                      # Spring 基础设施配置（Security / Cors / Web / MybatisPlus / Upload）
└── security/                    # JWT 过滤器、JwtTokenUtil、SecurityUtils、handler/
```

**铁律**：

- `modules/` 里按业务分，**不要**按技术分层（不要 `controllers/`、`services/` 大平层）
- `infrastructure/` 只放技术能力，**不得**出现业务实体
- 项目存在**两个配置位置**：根 `config/`（Spring/Web/Security/MyBatis）与 `common/config/`（缓存）。**新配置类放根 `config/`**，不要再多造第三个位置
- 包名 `DTO` 为大写，是历史约定，**沿用，不要改成 `dto`**
- Mapper 扫描：`@MapperScan("com.example.java_weather_system.**.mapper")`，Mapper 接口仍要 `@Mapper` 标注

---

## 4. 代码规范

### 4.1 命名

- 类：大驼峰。`XxxServiceImpl`、`XxxMapper`、`XxxConvert`、`XxxCommandDTO`、`XxxResponseDTO`
- 方法：小驼峰，动词开头（`getXxx` / `listXxx` / `createXxx` / `updateXxx` / `deleteXxx` / `uploadXxx` / `searchByXxx`）
- DTO 分包：`modules/x/DTO/command/`（入参）、`modules/x/DTO/response/`（出参）、必要时 `DTO/data|forecast|statistics`
- 实体：`@Data @Builder @NoArgsConstructor @AllArgsConstructor`，缺无参构造会让 MyBatis 反序列化失败

### 4.2 注释（强制）

- **类头**：说明职责边界（做什么、不做什么）
- **公共方法**：Javadoc，说明参数、返回、异常、关键算法
- **复杂 SQL / 空间查询**：行内注释说明思路（如两级过滤、索引走向）
- 不要注释"这行是赋值"这种废话

### 4.3 依赖注入

项目混用 `@Resource`（字段注入）和 `@RequiredArgsConstructor`（构造注入）。

- **新代码统一用 `@RequiredArgsConstructor` + `private final` 字段**
- 旧代码不改

### 4.4 返回与异常

- Controller 返回 `Result<T>`：`Result.success(data)` / `Result.success()`
- 分页返回 `PageResponseDTO<T>`（字段：`list` / `total` / `pageNum` / `pageSize` / `pages`）
- 业务失败**抛异常**，不要从 Service 层返回 `Result.error`
- 禁止 `catch (Exception e) { return null; }` 这种吞异常
- 写操作事务注解统一：`@Transactional(rollbackFor = Exception.class)`

### 4.5 时间与数值

- 时间统一 `OffsetDateTime`（DB 为 `TIMESTAMPTZ`）
- CSV 等外部数据无时区时按 `+08:00` 解析（见 `WeatherCsvUploadServiceImpl.DEFAULT_ZONE`）
- 坐标、温度等数值用 `BigDecimal`，不用 `double`（空间查询入参可以用 `double` 传值，但落库实体是 `BigDecimal`）

### 4.6 枚举

- 全局枚举放 `common/enums/`，模块内枚举放 `modules/x/enumClass/`
- 新代码禁止裸字符串扩散；存量代码里的字符串常量（如 `status="PENDING"`）不强求改造

---

## 5. 架构铁律（违反即错）

### 5.1 文件上传三层抽象，不得打平

```
FileUploadService（编排：读字节 → 选处理器 → 校验解析 → 存储，顺序固定）
    ├── FileTypeHandlerRegistry（策略选择，@Component 自动收集）
    │   └── FileTypeHandler 实现：GeoJsonFileHandler / CsvFileHandler / RasterFileHandler
    └── StorageService（本地存储，未来可切云）
```

- **新增文件类型**：只加一个 `@Component` 的 `FileTypeHandler` 实现（实现 `supports` / `getType` / `validateAndParse`），**不改** `FileUploadService`
- 现有处理器类型标识：`geojson` / `csv` / `geotiff`
- `FileUploadService` 有**两个 upload 重载**：不带 `expectedType` 的通用入口，和带 `expectedType` 的类型强校验入口（不匹配抛 `UNSUPPORTED_GEOMETRY_TYPE`）
- **格式校验**在 Handler 层；**业务约束**（如"边界只能是 Polygon/MultiPolygon"）在业务 Service 层，**不得混在一起**
- 业务层读写删除文件统一走 `FileUploadService.load/delete/exists`，**不要**直接注入 `StorageService`
- `FileUploadService` **不加** `@Transactional`（文件不受事务控制）

### 5.2 事务与文件一致性

- 文件存储 / GeoServer 调用**不在** `@Transactional` 内
- 落盘后业务失败：在 `catch` 里 `safeDelete(storedPath)` 清理，再把原异常抛出
- 删除/替换类操作：旧文件用 `TransactionSynchronizationManager.registerSynchronization(...afterCommit)`，保证**事务提交后**才删
- **禁止**把 `fileUploadService.delete()` 放在事务内直接调用（现状例外见第 11 节技术债）
- 失败清理的删除必须"静默"：删除失败只记日志，不能覆盖原始异常

### 5.3 软删除与硬删除（现存差异，必须分清）

**有 `is_deleted` 的表（手动软删，不用 `@TableLogic`）**：
`users`、`regions`、`stations`、`raster_data`、`layer_metadata`

- 查询必须显式 `.eq(Xxx::getIsDeleted, false)`
- 删除写法：`UPDATE ... SET is_deleted = true, deleted_at = NOW()`（如 `RasterDataMapper.softDeleteById`、`LayerMetadataServiceImpl.deleteByLayerKey`）

**没有软删的表**：

- `admin_boundaries`：**物理删除**（`deleteById`），同时删除磁盘 GeoJSON 文件，并软删对应 `layer_metadata`
- `weather_data`、`weather_forecast`、`alert_records`、`alert_rules`：按业务需要物理删除

**禁止使用 `@TableLogic`**（全项目 0 处，历史踩过 `boolean = integer` 的坑）。

### 5.4 PostGIS 使用规范

- 坐标系统一 **EPSG:4326**
- `geom` **不映射**为实体字段：实体里用 `@TableField(exist = false)` 占位，写入/查询全部在 Mapper 手写 SQL
- 写入几何：`ST_Multi(ST_GeomFromGeoJSON(#{geojson}))`
- **`ST_GeomFromGeoJSON` 只接受裸几何**，不接受 FeatureCollection —— 必须先提取（`GeoJsonFileHandler` 已做 `buildNormalizedGeometry`）
- 面积计算必须 `ST_Area(geom::geography)`，**不得**用 `ST_Area(geom)`（返回平方度无意义）
- 框选查询：**两级过滤** = bbox 四列 B-tree 粗筛 + `ST_Intersects` GIST 细筛（见 `AdminBoundaryMapper.searchByBbox`）
- 点包含：用 `ST_Intersects` 而非 `ST_Contains`（边界线上的点后者会漏）
- 几何校验：`ST_IsValid` + `ST_IsValidReason`，结果用 `GeometryValidityReason` 翻译成中文
- 结果 Map 的 key 全小写（PostgreSQL 会转小写），代码里用 `"aream2"` / `"valid"` 这类 key

### 5.5 MyBatis-Plus 约定

- JSONB 字段（`layer_metadata.style_config`、`stations.metadata`）：类上必须 `@TableName(autoResultMap = true)`，字段加 `@TableField(typeHandler = JacksonTypeHandler.class)`
- 非 DB 字段（逻辑经纬度、geom）必须 `@TableField(exist = false)`
- 自动填充：实体字段加 `@TableField(fill = FieldFill.INSERT/INSERT_UPDATE)`，由 `MyMetaObjectHandler` 填充
- `listByIds` 传空集合会生成 `IN ()` 语法错误，**必须判空**
- 分页用 `Page<T>` + `LambdaQueryWrapper` + `PaginationInnerInterceptor(DbType.POSTGRE_SQL)`
- 批量插入用 JDBC 批量 + `ON CONFLICT (region_id, observed_at) DO NOTHING`（见 `WeatherDataBatchInserter`），`saveBatch` 不支持 `ON CONFLICT`
- 批量补齐关联名称时先收集 ID 再 `listByIds`，避免 N+1

### 5.6 动态 SQL 安全

- 动态列名 / `DATE_TRUNC` 粒度参数只能用 `${}`，**但必须在 Service 层做白名单校验**（参考 `StatsServiceImpl` + `StatsMapper` 的注释约定）
- 值参数一律 `#{}`
- 禁止把用户输入直接拼进 `${}`

### 5.7 GeoServer 集成

- **不碰** GeoServer 的 data directory，一切通过 REST API（`GeoServerClient`）
- Workspace 固定 `polaris`，由 `GeoServerInitializer` 幂等初始化
- CoverageStore / Layer 命名：`raster_{id}`（保证唯一）
- 发布流程固定：落盘 → 落库 `PENDING` → `PROCESSING` → `PUT file.geotiff` → 反查 Coverage 元数据（bbox / CRS / 宽高）回填 DB → `PUBLISHED` → 登记 `layer_metadata`
- 图层 `name` 用 `raster_{id}` 保证 URL 安全，展示名用 `updateCoverageTitle` 单独设置
- WMS 地址由 `GeoServerClient.buildWmsUrl(workspace)` 生成：`{geoserver.url}/{workspace}/wms`
- `GeoServerClient` 保持**幂等**（`ensureXxx`）与**薄封装**，4xx/5xx 转 `GeoServerException`；删除时 404 视为成功
- 部署侧只读账号（如 `geoserver_reader`）属于环境配置，仓库内暂无对应配置，不要假设已存在

### 5.8 统一图层目录

- 新增任何可加载图层，**必须**在 `layer_metadata` 插一条记录（`LayerMetadataService.registerXxxLayer`）
- `source_type` 只能是：`postgis` / `geoserver` / `tianditu` / `xyz`
- `layer_type` 只能是：`vector` / `raster` / `tile`
- `layer_key` 现状命名（沿用，不要自创）：
  - 边界 `polaris:boundary_{boundaryId}`
  - 栅格 `polaris:raster_{rasterId}`
  - 站点 `polaris:weather_stations`
  - 天地图 `tianditu:vec` / `tianditu:img` / `tianditu:cia`
- `display_order` 现状：底图 0~2 < 栅格 10 < 边界 100 < 站点 150（值越大越上层）
- 图层下线用 `deleteByLayerKey`（软删），不要物理删除
- 前端按 `sourceType` 分发到 `VectorSource` / `TileWMS` / `XYZ`，**不要**让前端感知存储细节

---

## 6. 数据库与 Liquibase

### 6.1 Liquibase

- 所有 DDL 变更写成**新 changeset**，**不得**修改已执行的 changeset
- 文件：`src/main/resources/db/changelog/db.changelog_master.sql`
- 格式：`--changeset admin:N splitStatements:false endDelimiter:;`，下一行 `--comment: 中文说明`
- 幂等：`CREATE TABLE IF NOT EXISTS`、`CREATE INDEX IF NOT EXISTS`、`ADD COLUMN IF NOT EXISTS`
- 加外键用 `DO $$ ... pg_constraint ... $$` 块（PG 不支持 `ADD CONSTRAINT IF NOT EXISTS`）
- 表和字段必须写 `COMMENT ON` 中文注释
- 初始化数据用 `WHERE NOT EXISTS` / `ON CONFLICT DO NOTHING` 保证可重复执行

### 6.2 关键表约定

| 表 | 关键约定 |
| :--- | :--- |
| `weather_data` | 唯一索引 `uk_weather_data_region_time (region_id, observed_at)`，CSV 导入幂等依赖它；`data_source` 标识 `API`/`CSV`/`MANUAL`/`STATION` |
| `admin_boundaries` | `geom GEOMETRY(MultiPolygon, 4326)` + bbox 四列 + `file_hash`（MD5 去重）+ `feature_count`；无 `is_deleted` |
| `raster_data` | 状态机 `PENDING`/`PROCESSING`/`PUBLISHED`/`FAILED`；部分唯一索引：同区域同类型仅一条 `PUBLISHED` |
| `layer_metadata` | `layer_key` 唯一（**注意：唯一约束未排除软删行**，软删后同 key 再注册会冲突）；`style_config` JSONB |
| `stations` | `location GEOMETRY(POINT, 4326)`；`station_code` 部分唯一索引（非空且未删） |
| `users` | `role` 只能是 `admin`/`user`（CHECK）；`status` 为 `ACTIVE`/`LOCKED`/`DISABLED` |
| `alert_rules` | `alert_level` 中文枚举：红色 / 橙色 / 黄色；`operator` 只能 `> < >= <= =` |

### 6.3 命名与精度

- 表名、列名全小写下划线
- 时间列：`TIMESTAMPTZ`，Java 侧 `OffsetDateTime`
- 坐标/数值：`DECIMAL` / `BigDecimal`

---

## 7. API 与错误码

### 7.1 路径约定

**本项目各 Controller 自带根路径如下**。注意：`WebConfig.configurePathMatch` 会为所有 `@RestController` 自动追加 `/api/v1` 前缀，因此**实际对外路径需在此基础上加 `/api/v1`**（如 `/auth` → `/api/v1/auth`）。

| 模块 | Controller 根路径 | 实际对外路径 |
| :--- | :--- | :--- |
| 认证 | `/auth` | `/api/v1/auth` |
| 用户 | `/users` | `/api/v1/users` |
| 区域 | `/regions` | `/api/v1/regions` |
| 边界 | `/admin-boundary` | `/api/v1/admin-boundary` |
| 采集点 | `/stations` | `/api/v1/stations` |
| 栅格 | `/raster` | `/api/v1/raster` |
| 天气数据 | `/weather-data` | `/api/v1/weather-data` |
| CSV 导入 | `/weather/csv` | `/api/v1/weather/csv` |
| 天气预报 | `/weather-forecast` | `/api/v1/weather-forecast` |
| 天气统计 | `/weather-data/statistics` | `/api/v1/weather-data/statistics` |
| 预警规则 | `/admin/alert-rules` | `/api/v1/admin/alert-rules` |
| 预警记录 | `/alert-records` | `/api/v1/alert-records` |
| 图层目录 | `/layers` | `/api/v1/layers` |
| 统计看板 | `/stats`、`/dashboard` | `/api/v1/stats`、`/api/v1/dashboard` |

- 新 Controller 的 `@RequestMapping` **不要手写 `/api/v1`**，由 `WebConfig` 统一追加
- 路径变量加正则防冲突：`/{id:\\d+}`，避免被 `/search`、`/contains` 吃掉
- 文件下载：`Content-Disposition: attachment; filename*=UTF-8''...`（RFC 5987 中文兼容），并设置 `Content-Length`

### 7.2 响应结构

统一成功响应：

```
Result<T> { code, message, data }      // code="00000"
PageResponseDTO<T> { list, total, pageNum, pageSize, pages }
```

### 7.3 错误码（5 位，按模块分段）

**码表以 `ResultCode.java` 为唯一事实来源。** 本文件只约定分段规则，不重复列出具体码值，避免与代码不同步。

| 段 | 模块 | 约定 |
| :--- | :--- | :--- |
| `00` | 成功 | 成功 / 创建成功 / 更新成功 / 删除成功 |
| `10` | 系统级 | 系统内部错误、数据库异常 |
| `20` | 认证授权 | 未登录、token 无效、无权限、权限不足 |
| `30` | 参数校验 | 参数错误、缺少参数、格式不正确 |
| `40` | 用户 | 用户名已存在、用户不存在 |
| `50` | 区域与边界 | 区域不存在、边界不存在、边界已存在 |
| `60` | 气象数据 | 数据不存在、时间范围不合法、数据重复 |
| `70` | 文件与上传 | 文件不存在、过大、类型不支持、CSV 专用 |
| `80` | 文件内容校验 | 非法 GeoJSON、不支持的几何类型、坐标越界 |
| `90` | Web 路由 | 接口不存在、方法不支持 |

**新增错误码规则**：
- 只能追加到对应段，不要新造码段
- 必须先在 `ResultCode.java` 中定义常量，再在业务代码里引用
- 修改 `ResultCode` 时同步检查前端是否依赖旧文案

### 7.4 异常抛出方式（重点，容易写错）

`BusinessException` 有 4 个构造器：

```
(ResultCode)                           // 400 + 默认文案
(ResultCode, Object data)              // 400 + 第二参是 data！
(ResultCode, HttpStatus)               // 指定状态码 + 默认文案
(ResultCode, Object data, HttpStatus)  // 完整版
```

- **要自定义文案，必须用静态工厂**：`BusinessException.withMessage(RC, "文案")` 或 `withMessageAndStatus(RC, "文案", HttpStatus.XXX)`
- **禁止**写 `new BusinessException(ResultCode.X, "中文文案")` —— 这是把文案当 `data` 传，前端只会看到 `ResultCode` 的默认 message
- 按语义选码：不要把所有异常都包成 `30001`
- **HTTP 状态码表示是否成功，body.code 表示具体错误**；禁止所有响应都返回 HTTP 200
- 兜底统一由 `GlobalExceptionHandler` 处理，不要在 Controller 里写 try/catch

### 7.5 权限

- 方法级：`@PreAuthorize("hasRole('admin')")`，**不是** `hasRole('ROLE_admin')`（过滤器已加 `ROLE_` 前缀）
- 查询类接口默认登录即可访问；写操作（上传/删除/规则维护）才加管理员限制
- 公开路径集中在 `SecurityConfig.PUBLIC_PATHS` 维护；新增公开接口必须同时改这里
- 取当前用户：`SecurityUtils.getCurrentUserId()`（principal 是 `Long`）；定时任务等无上下文场景必须 try/catch

---

## 8. 定时任务与缓存

- 定时任务放在模块的 `task` 包，类上 `@Component`，方法上 `@Scheduled(cron = "...")`（6 位：秒 分 时 日 月 周）
- 任务方法内部必须 try/catch 全部异常并记日志，**不能让异常抛出去**影响调度线程
- 现有链路：`WeatherDataTask` 每小时整点拉实时天气 → 成功后触发 `AlertRecordsTask.detectAlert()`
- 不要在 `@PostConstruct` 里手起线程跑业务（历史写法已注释，别恢复）
- 缓存：Spring Cache + Caffeine（`maximumSize=200, expireAfterWrite=5m`）；用 `@Cacheable` / `@CacheEvict`，不要自己 new Caffeine 实例
- 缓存 key 直接依赖入参：注意可变对象入参和 `null` 参数

---

## 9. 部署与敏感信息

| 组件 | 本地开发 | 生产 | 说明 |
| :--- | :--- | :--- | :--- |
| Nginx | - | 80 | 对外唯一入口 |
| Spring Boot | 5000 | 8080 | systemd 服务 `polaris`，命令行参数覆盖端口 |
| GeoServer | 8080 | 8081 | 独立部署，路径 `/geoserver` |
| PostgreSQL | 5432 | 5432 | 仅内网 |

- 服务器地址在文档中一律写 `<SERVER_IP>` 占位
- JAR：`/opt/polaris/app.jar`；上传文件：`/opt/polaris/data/uploads/`
- 敏感配置只能由环境变量注入：`PGSQL`（数据库密码）、`QW`（和风天气 Key）、`TIANDITU_KEY`
- **禁止**把密码 / Key / 服务器 IP 写进代码、`application.yaml` 默认值或本文档
- 常用命令：

```bash
systemctl restart polaris
journalctl -u polaris -f
nginx -t && systemctl reload nginx
```

**AI 生成 systemd / Nginx / 调试命令时，端口用占位符（如 `$SERVER_PORT`）或先问清环境，不要硬编码。**

---

## 10. 禁止清单（AI 最容易犯的错）

| ❌ 禁止 | ✅ 正确做法 |
| :--- | :--- |
| 自定义文案却用 `new BusinessException(RC, "文案")` | `BusinessException.withMessage(RC, "文案")` |
| 把所有异常包成 `30001` | 按模块分段选码（见 7.3） |
| 用 `hasRole('ROLE_admin')` | `hasRole('admin')` |
| 给新接口的 `@RequestMapping` 手写 `/api/v1` 前缀 | 由 `WebConfig` 统一追加，Controller 内不写 |
| `ST_Area(geom)` | `ST_Area(geom::geography)` |
| `ST_GeomFromGeoJSON` 直接传 FeatureCollection | 先提取裸几何 |
| 点包含用 `ST_Contains` | `ST_Intersects` |
| 在事务内删文件 / 调 GeoServer | `afterCommit` 回调里做 |
| 给 `FileUploadService` 加 `@Transactional` | 不加，事务由业务层管理 |
| 硬编码密码 / Key / IP | 环境变量注入 |
| 用 MySQL 语法（`IFNULL`、`LIMIT a,b`） | PostgreSQL（`COALESCE`、`LIMIT x OFFSET y`） |
| 用 `@TableLogic` 做软删 | 手动 `is_deleted` + `deleted_at` |
| 对 `admin_boundaries` 写软删逻辑 | 它是物理删除 + 删文件 + 软删图层 |
| 新增文件类型时改 `FileUploadService` | 加一个 `@Component FileTypeHandler` |
| 用 `double` 存坐标 | `BigDecimal` |
| Controller 直接返回实体 / 裸对象 | `Result<T>` + ResponseDTO |
| 在 `${}` 里拼用户输入 | Service 层白名单校验 |
| 修改已执行的 Liquibase changeset | 追加新 changeset |
| 擅自升级依赖版本 / 引入新框架 | 保持技术栈锁定，先问 |
| `listByIds` 直接传可能为空的集合 | 判空 |
| 给 JSONB 字段忘了 `autoResultMap = true` | 类上加，字段加 `JacksonTypeHandler` |

---

## 11. 当前进度与已知技术债

### 已完成

认证 / 用户 / 区域 / 边界（CRUD + 空间查询 + 面积 + 有效性校验）/ 天气（实时 + 预报 + 统计）/ 预警（规则 + 记录 + 定时检测）/ 采集点 / 栅格（上传 + GeoServer 发布）/ 图层目录 / 统计看板 / 全局异常 / CSV 批量导入（18 个字段 + `data_source`）/ 文件上传三层抽象。

### 待办（按优先级）

1. **性能优化**：造 100 万条 `weather_data` → 基线测量 → 索引 / 游标分页 / 缓存 → 压测对比
2. **API 文档**：引入 Swagger / Knife4j（需先确认，属新增依赖）
3. **日志规范**：traceId + 敏感字段脱敏
4. **限流**：Bucket4j
5. **健康检查**：Actuator
6. **测试**：目前只有 `JavaWeatherSystemApplicationTests` 上下文启动测试

### 已知技术债（**如实记录，本次不修；未经授权不得顺手改**）

| # | 问题 | 位置 | 影响 |
| :--- | :--- | :--- | :--- |
| 1 | `admin_boundaries` 的 bbox 四列没有 B-tree 索引，只有 geom 的 GIST | 迁移脚本 changeset 5 | 大表框选粗筛退化为全表扫描 |
| 2 | `new BusinessException(ResultCode.PARAM_ERROR, "栅格数据不存在: " + id, HttpStatus.NOT_FOUND)` 把文案当 data | `RasterUploadServiceImpl` | 前端只收到"参数错误" |
| 3 | `jwt.secret` 明文写在 `application.yaml`；部署脚本硬编码服务器 IP | 配置 / `deploy-backend.sh` | 密钥与主机信息进 Git |
| 4 | `deleteBoundary` 在 `@Transactional` 方法内直接删磁盘文件 | `AdminBoundaryServiceImpl` | 回滚时文件已丢 |
| 5 | `layer_metadata.layer_key` 唯一约束未排除软删行 | changeset 6 | 同一图层删除后重建可能冲突 |
| 6 | 同时存在 `@Resource` 与构造注入；`StorageServiceImpl` 两种混用 | 多处 | 风格不一致（新代码按 4.3） |
| 7 | `MyMetaObjectHandler` 用 `LocalDateTime` 填充 `createdAt`，实体却是 `OffsetDateTime` | `common/util` | 依赖字段声明了 fill 才生效，别扩大使用 |

### 历史踩过的坑（别再踩）

| 坑 | 解决 |
| :--- | :--- |
| `boolean = integer` 类型错误 | 不用 `@TableLogic`，手动软删 |
| `listByIds` 空集合 `IN ()` 语法错 | 判空 |
| `DataSize` 导错包 | `org.springframework.util.unit.DataSize` |
| Map key 取不到值 | SQL 列名全小写，代码用 `"aream2"` / `"avgtemperature"` |
| 时间解析 `2026-8-1` 失败 | `@DateTimeFormat(pattern = "yyyy-M-d")` 或时间格式候选列表 |
| Mapper 扫描不到 | `@MapperScan("com.example.java_weather_system.**.mapper")` |
| `styleConfig` 查询为 null | `@TableName(autoResultMap = true)` |
| GeoServer 返回 `"layers": ""` | 空/单/多三种 JSON 形态都要兼容 |

---

## 12. 协作分档（按改动规模决定授权粒度）

| 级别 | 判断标准 | 授权要求 |
| :--- | :--- | :--- |
| **微改** | 单文件、单方法内，不改变任何行为（日志、注释、typo、字符串文案、局部变量重命名） | 直接做，事后一句话说明 |
| **小改** | 1~3 个文件，不改变对外接口（新增私有方法、改方法内部实现、补 try/catch、加日志埋点） | 给 1~2 行说明，直接做，不需等授权 |
| **中改** | 涉及 SQL、DTO 字段、Service 接口签名、Controller 路由、Liquibase 新 changeset | 给指导书（改哪些文件 / 为什么 / 影响范围 / 验证方式），**等授权** |
| **大改** | 新增模块、新增依赖、已有表结构变更（删字段/改类型）、改动核心抽象（`FileUploadService` / `StorageService` / `GeoServerClient`）、跨模块重构 | 先给 A/B 方案对比，**等授权** |

**判断不清时按更高一级处理。**

---

## 13. 协作方式（对 AI 的硬约束）

- **改动前**：先说明"改哪个文件、为什么、影响范围、涉及哪些表/接口"
- **改动后**：说明"如何验证"（curl / SQL / 前端操作 / 日志）
- **不确定时**：提问，不要猜
- **大改动**：先给方案对比（A/B），用户确认后再写代码
- **不要**：一次性输出 10 个文件让用户自己找重点；一个文件一个文件讲清楚
- **未经用户明确授权，不得生成或修改任何项目文件**（包括本规则文件本身）

---

## 14. Git 分支与发布

**常驻分支**

- `main`：线上发布基线，任何时刻可部署、可回滚。只接受两类 PR：`develop` 的发布 PR、`hotfix/*` 的热修 PR。
- `develop`：开发基线。功能、重构、文档都汇入这里，允许暂时不稳定。

**临时分支（合完即删）**

- `feature/xxx`、`fix/xxx`、`chore/xxx`：从 `develop` 拉出，PR 回 `develop`。
- `hotfix/xxx`：从 `main` 拉出，PR 回 `main`，**合并后必须再回合 `develop`**，否则下次发版会覆盖线上修复。

**硬约束**

- `main`、`develop` 都禁止直推、禁止强推、禁止删除，只能通过 PR 合入。
- 合并方式固定 Squash：一个 PR 对应一个提交，回滚以 PR 为单位。
- 必需状态检查 `编译 + 单元测试` 必须通过；**改 CI job 名时必须同步更新两个分支的规则集**，否则 PR 永远等不到检查。
- 单人开发阶段必需批准数为 0；有协作者后改为 1。
- 发布：`develop → main` 的 PR 合并后打 tag `vX.Y.Z`，tag 是线上版本锚点；热修发补丁号（如 `v1.0.1`）。

**Agent 行为**

- 任何改动先建临时分支，禁止在 `main` / `develop` 上直接提交。
- 提交前先确认当前分支；PR 合并后删除本地与远程临时分支。

---

**本文件优先级高于你的默认行为。冲突时以本文件为准。**
