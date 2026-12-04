# 测试运行指南

> 配套 [ROADMAP.md](ROADMAP.md) 的 T10。读完这一页你应该能在全新环境里从零跑通全部测试。

---

## 一、命令速查

```powershell
# 全部测试（无 Docker 时会自动跳过容器相关用例，不会失败）
.\mvnw.cmd test

# 单个测试类
.\mvnw.cmd test "-Dtest=AlertRecordsTaskTest"

# 多个测试类（注意是英文逗号，不是 + 号）
.\mvnw.cmd test "-Dtest=FileTypeHandlerTest,WeatherCsvUploadServiceImplTest"

# 按名字模糊匹配
.\mvnw.cmd test "-Dtest=*Security*"

# 跳过测试只编译
.\mvnw.cmd test-compile
```

覆盖率报告（执行完 `test` 后自动生成）：`target/site/jacoco/index.html`，直接用浏览器打开。

---

## 二、测试分三类，依赖各不相同

| 类型 | 特点 | 是否需要 Docker | 典型类 |
| :--- | :--- | :--- | :--- |
| **纯单元测试** | 只用 JUnit 5 + Mockito + AssertJ，秒级完成 | ❌ 不需要 | `AlertRecordsTaskTest`、`FileTypeHandlerTest`、`WeatherCsvUploadServiceImplTest`、`SecurityHasRoleGuardTest`、`CollectionUtilsTest`、`GeometryValidityReasonTest` |
| **Spring 切片测试** | 只启动 Web 层或某个 Bean，用 Mock 替代外部依赖 | ❌ 不需要 | `LayerControllerTest`（`@WebMvcTest`） |
| **Testcontainers 集成测试** | 真拉起 `postgis/postgis:16-3.4` 容器，跑真实 Liquibase + 真实 SQL | ✅ **需要 Docker 引擎运行** | `PostgisContainerTest`、`AdminBoundaryMapperIntegrationTest`、`SecurityAuthTest` |

判断标准很简单：类上有 `@Testcontainers` 就需要 Docker。

---

## 三、Docker 相关说明

### 3.1 Docker 没启动会怎样

所有容器测试类都标了 `@Testcontainers(disabledWithoutDocker = true)`：
Docker 不可用时 **整类跳过**（报告里显示 skipped），`mvn test` 依然 BUILD SUCCESS。

这意味着：**CI 或本地没 Docker 时，容器测试是"静默不跑"的**。
如果你刚改过 Mapper SQL 或 Liquibase 脚本，请务必启动 Docker 后单独跑一次对应测试，不要被"全绿"误导。

### 3.2 首次运行会慢

第一次执行会拉取 `postgis/postgis:16-3.4` 镜像（约 200MB）。之后走本地缓存，每个容器启动约 5~15 秒。

### 3.3 已知的两个环境坑（都已在 pom 里处理）

| 坑 | 现象 | 处理方式 |
| :--- | :--- | :--- |
| Docker API 版本协商失败 | `client version 1.32 is too old` 之类 | pom 的 surefire 已固定 `api.version=1.44` |
| PATH 里带 `\\?\` 前缀 | Testcontainers 探测不到 Docker，误判为"不可用" | 已通过固定 api.version 规避；若仍不行，检查 Docker Desktop 是否真的在运行（`docker info`） |

排障第一步永远是：

```powershell
docker info
```

能输出 Server 版本 = 正常；报 `failed to connect to the docker API` = Docker Desktop 没启动。

---

## 四、当前测试清单

| 测试类 | 类型 | 覆盖内容 |
| :--- | :--- | :--- |
| `AlertRecordsTaskTest` | 单元 | 预警任务：气象字段空值保护、阈值空值、同区域同规则去重、未达阈值、异常吞掉 |
| `FileTypeHandlerTest` | 单元 | GeoJSON（合并/越界/非法 JSON）、CSV（表头别名/BOM/缺列）、GeoTIFF（大小端 magic）、注册表分发 |
| `WeatherCsvUploadServiceImplTest` | 单元 | CSV 导入：5 种时间格式、默认区域兜底、GBK 编码探测、失败清理临时文件、50MB 限制、1000 行分批 |
| `SecurityHasRoleGuardTest` | 单元 | 静态守卫：全项目 `@PreAuthorize` 不得出现 `hasRole('ROLE_xxx')` |
| `CollectionUtilsTest` / `GeometryValidityReasonTest` | 单元 | 工具类与枚举翻译 |
| `LayerControllerTest` | 切片 | `GET /layers` 的 JSON 契约 |
| `PostgisContainerTest` | 集成 | 容器地基 + `::geography` 面积单位 |
| `AdminBoundaryMapperIntegrationTest` | 集成 | 框选两级过滤（含 bbox 假阳性剔除）、点包含（含边界线）、面积、有效性、两个索引存在性 |
| `SecurityAuthTest` | 集成 | 未带 token → 401；admin token → 管理员接口放行 |
| `JavaWeatherSystemApplicationTests` | 集成 | Spring 上下文能否启动 |

---

## 五、命名约定（重要）

项目只配置了 **surefire**（没有 failsafe），而 surefire 默认只执行这四种后缀：

```
*Test.java   Test*.java   *Tests.java   *TestCase.java
```

所以：

- 普通测试类 → 用 `XxxTest` 结尾
- 需要 Docker 的集成测试 → 用 `XxxIntegrationTest` 结尾（**不要**用 `XxxIT`，否则 `mvn test` 根本不会执行它）
- 若未来引入 failsafe 插件，再把 `*IT` 纳入 `verify` 阶段

---

## 六、写新测试时的几条约定

1. **能单元测就不要集成测**：DB 之外的逻辑（解析、校验、分支判断）一律 Mock，跑得快、CI 友好。
2. **需要真实 PostGIS 的才用容器**：手写 SQL、空间函数语义、索引行为。
3. **`@SpringBootTest` 集成测试要自己注入测试配置**：`jwt.secret`、`qweather.key`、数据源都通过 `@DynamicPropertySource` 提供，别依赖本机 `application.yaml`。
4. **容器测试不要用 `currentSchema=polaris_weather`**：容器里没有预建 schema，用默认 `public`，测的是同一份 Liquibase 脚本。
5. **断言异常要断错误码**，不要只断 `isInstanceOf`：

```java
BusinessException ex = catchThrowableOfType(
        () -> service.upload(file, cmd), BusinessException.class);
assertThat(ex.getCode()).isEqualTo(ResultCode.CSV_INVALID_HEADER.getCode());
```

6. **测试里发现生产代码 bug，先修再继续**，并在 `AI_CHANGELOG.md` 里单独记一条（本轮就靠 `WeatherCsvUploadServiceImplTest` 抓出了「纯日期 `yyyy-MM-dd` 无法解析」的缺陷）。
