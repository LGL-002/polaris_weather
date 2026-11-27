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

| 位置 | 性质 | 说明 |
| :--- | :--- | :--- |
| `src/main/java/**` | 业务代码 | 分层：`modules/`（按业务）、`infrastructure/`（技术能力）、`common/`、`config/`、`security/` |
| `src/main/resources/application.yaml` | 运行配置 | 端口、数据源、JWT、和风天气、GeoServer、上传目录 |
| `src/main/resources/db/changelog/db.changelog_master.sql` | 数据库迁移 | Liquibase，只追加 changeset，不改已执行的 |
| `src/test/java/**` | 测试代码 | 单元测试（无容器）、`@WebMvcTest` 切片、`integration/` 容器集成测试 |
| `pom.xml` | 构建 | 依赖、surefire（含 `api.version`）、JaCoCo |
| `deploy-backend.sh` | 部署脚本 | 主机信息已改为环境变量 `SERVER_IP` |
| `AGENTS.md` | AI 协作规则 | 分档授权、核心约束、AOCI、变更审计 |
| `.trae/rules/project_rules.md` | 项目宪法 | 架构铁律、PostGIS 规范、错误码等，优先级最高 |
| `aoci*.txt` / `.aoci/` | 工具托管 | AOCI 仓库认知索引，勿手改 |

---

## 三、变更记录（最新在上）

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

| 优先级 | 事项 | 来源 |
| :--- | :--- | :--- |
| P1 | `layer_metadata.layer_key` 唯一约束排除软删行（新 changeset） | #002 |
| P1 | `admin_boundaries` bbox 四列补 B-tree 索引 | #002 |
| P1 | 鉴权回归测试（锁住 `hasRole('admin')`） | #004 遗留 |
| P2 | `AdminBoundaryMapperIT` 集成测试（框选/点包含/面积） | #004 遗留 |
| P2 | `AlertRecordsTask` 去重与空值保护 | #002 |
| P2 | README：写清「跑测试需要 Docker + api.version」 | #005 |

---

## 五、仓库里的杂物（建议清理，尚未处理）

- `-files  Measure-Object -Line` —— 误生成的文件，可直接删。
- `AGENTS.md.backup.20261119_195448.*` —— 旧备份，确认无用后删。
