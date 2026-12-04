# Polaris 后端架构说明

> 面向「要读 AI 生成代码的人」。先读本文建立全局图景，再按 `CODE_MAP.md` 定位文件，最后用 `READING_GUIDE.md` 的分场景路径深入。
> 规则约束以 `.trae/rules/project_rules.md` 为准，本文只解释「为什么这样设计」。

---

## 1. 一句话定位

Polaris 是区域气象监测可视化系统的**后端**：整合和风天气 API 与批量历史数据，提供气象监测、自动预警、矢量/栅格地理数据管理、空间查询、统一图层发布与统计看板。

前端是独立仓库（Vue + OpenLayers），本仓库只提供接口契约。

---

## 2. 运行时拓扑

```
                    ┌──────────────┐
   浏览器 ──────────▶│ Nginx :80    │  生产唯一入口
                    └──────┬───────┘
                           │ /api/v1/**
                  ┌────────▼─────────┐        ┌──────────────────┐
                  │ Spring Boot      │        │ 和风天气 API      │
                  │ 本地 :5000        │───────▶│ (HTTPS, 外部)     │
                  │ 生产 :8080        │        └──────────────────┘
                  └───┬─────────┬────┘
                      │         │ REST
          ┌───────────▼──┐   ┌──▼────────────────┐
          │ PostgreSQL   │   │ GeoServer          │
          │ + PostGIS    │   │ 本地 :8080 / 生产 :8081 │
          │ :5432 内网    │   └───────────────────┘
          └──────────────┘
```

- 本地开发：应用 `5000`，GeoServer `8080`
- 生产：应用 `8080`（systemd `--server.port=8080` 覆盖），GeoServer `8081`
- 配置来源：`PGSQL` / `QW` / `TIANDITU_KEY` / `JWT_SECRET` / `GeoServer` 由环境变量注入，**不得写进代码或 yaml**

---

## 3. 核心架构思想：控制平面 / 数据平面分离

| 平面 | 承担者 | 负责 |
| :--- | :--- | :--- |
| 控制平面 | Spring Boot | 权限、业务语义、空间查询、元数据、图层目录 |
| 数据平面 · 小体量矢量 | PostGIS | 行政边界、采集点，前端拉 GeoJSON |
| 数据平面 · 大体量栅格 | GeoServer（WMS） | DEM、影像，前端用 `TileWMS` |

**关键收益**：前端只调 `GET /api/v1/layers`，不感知底层是 PostGIS 还是 GeoServer。新增图层只要在 `layer_metadata` 登记一条，前端无需改代码。

---

## 4. 代码组织

```
com.example.java_weather_system
├── modules/          业务模块，按领域分（不按技术分层）
│   ├── auth user region boundary weather alert station raster layer stats
│   └── 每个模块内部：controller / service(+impl) / mapper / entity / convert / DTO / task
├── infrastructure/   技术能力，无业务语义
│   ├── qweather      和风天气客户端
│   ├── storage       本地文件存储（未来可切云）
│   ├── filehandler   文件类型处理器（geojson / csv / geotiff）
│   └── geoserver     GeoServer REST 客户端
├── common/           跨模块通用：config / DTO / enums / exception / response / util
├── config/           Spring 基础设施：Security / Cors / Web / MybatisPlus / Upload
└── security/         JWT 过滤器、Token 工具、SecurityUtils、处理器
```

**为什么这样分**：按领域分模块，改动预警时只需看 `modules/alert`；技术能力集中在 `infrastructure`，避免业务代码里散落 HTTP/文件细节。

---

## 5. 四条关键数据流

### 5.1 天气采集 → 自动预警

```
每小时整点
  WeatherDataTask
    └─ 遍历 regions → 调用和风天气 API → 按 (region_id, observed_at) 幂等入库
         └─ 成功后触发 AlertRecordsTask.detectAlert()
              ├─ 读取启用的 alert_rules
              ├─ 逐区域取最新天气
              ├─ 与规则阈值比较（> < >= <= =）
              ├─ 同区域同规则已有未处理记录 → 跳过（防重复）
              └─ 生成 alert_records
```

- 同一份 `detectAlert()` 也暴露给管理员手动触发：`POST /api/v1/alert-records/detect`
- 手动拉取天气：`POST /api/v1/weather-data/fetch`

### 5.2 文件上传（三层抽象，不可打平）

```
FileUploadService（编排：读字节 → 选处理器 → 校验解析 → 存储，顺序固定）
    ├─ FileTypeHandlerRegistry（自动收集 @Component 处理器）
    │    ├─ GeoJsonFileHandler   geojson
    │    ├─ CsvFileHandler       csv
    │    └─ RasterFileHandler    geotiff
    └─ StorageService（本地磁盘，可替换）
```

- 格式校验在 Handler 层；业务约束（如「边界只能是 Polygon」）在业务 Service 层
- 新增文件类型 = 新增一个 `@Component FileTypeHandler`，**不改** `FileUploadService`

### 5.3 栅格发布

```
上传落盘 → raster_data(PENDING) → PROCESSING
   → GeoServer REST 上传 GeoTIFF
   → 反查 Coverage 元数据（bbox/CRS/宽高）回填 DB
   → PUBLISHED → 登记 layer_metadata(polaris:raster_{id})
```

- 文件名与图层名用 `raster_{id}`，保证 URL 安全；展示名单独设置
- 失败状态 `FAILED`，可重试

### 5.4 空间查询

- 坐标统一 EPSG:4326
- 框选：bbox 四列 B-tree 粗筛 + `ST_Intersects` GIST 细筛（两级过滤）
- 点包含用 `ST_Intersects`（不用 `ST_Contains`，边界线上的点后者会漏）
- 面积必须 `ST_Area(geom::geography)`，单位 m²

---

## 6. 必须知道的不变量

| 不变量 | 原因 |
| :--- | :--- |
| `geom` 不映射实体，Mapper 手写 SQL | MyBatis-Plus 处理几何类型会出错 |
| 软删表：`users`/`regions`/`stations`/`raster_data`/`layer_metadata` | 历史数据可追溯；**禁用 `@TableLogic`** |
| `admin_boundaries` 是物理删除 + 删文件 + 软删图层 | 边界可重新上传，避免脏数据 |
| 文件与 GeoServer 操作在事务外，删除用 `afterCommit` | 事务回滚时文件已被删会造成数据不一致 |
| CSV 批量插入用 `ON CONFLICT DO NOTHING` | `saveBatch` 不支持冲突忽略 |
| 时间统一 `OffsetDateTime` / `TIMESTAMPTZ` | 跨时区一致性 |
| 错误码 5 位分段（00/10/20/30/40/50/60/70/80/90） | 前端按段做通用处理 |

---

## 7. 术语表

| 术语 | 含义 |
| :--- | :--- |
| `layer_key` | 图层唯一标识，如 `polaris:boundary_1`、`tianditu:vec` |
| `source_type` | 图层来源：`postgis` / `geoserver` / `tianditu` / `xyz` |
| `layer_type` | 图层类型：`vector` / `raster` / `tile` |
| 两级过滤 | bbox 粗筛 + PostGIS 空间函数细筛 |
| 未处理预警 | `is_resolved = false`，同一区域同规则不会重复生成 |
| changeset | Liquibase 迁移单元，`admin:N` 递增，已执行的不可修改 |
