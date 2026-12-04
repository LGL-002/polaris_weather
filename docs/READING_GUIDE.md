# 代码阅读指南（READING_GUIDE）

> 这套文档是为「AI 生成的代码，人要能读懂、能接手」准备的。
> 你不需要从头读源码，按场景选路径即可。

---

## 1. 文档地图：什么问题看哪份

| 你想知道 | 看这份 |
| :--- | :--- |
| 系统整体怎么跑、为什么这么分层 | [ARCHITECTURE.md](ARCHITECTURE.md) |
| 某个功能在哪个文件、涉及哪张表 | [CODE_MAP.md](CODE_MAP.md) |
| 这次改动是谁做的、为什么、怎么验证 | [AI_CHANGELOG.md](AI_CHANGELOG.md) |
| 接口能不能这么调、字段叫什么 | [contract/API_CONTRACT.md](contract/API_CONTRACT.md) |
| 后端最近改了什么接口 | [contract/API_CHANGELOG.md](contract/API_CHANGELOG.md) |
| 前端报错了、需求怎么提 | [contract/INBOX/README.md](contract/INBOX/README.md) |
| 编码/架构硬规则（AI 必须遵守） | `.trae/rules/project_rules.md` |

---

## 2. 三条阅读路径

### 路径 A：30 分钟建立全局认知

1. `ARCHITECTURE.md` 第 2~3 节（拓扑 + 控制/数据平面）
2. `ARCHITECTURE.md` 第 5 节（四条数据流，看一遍即可）
3. `CODE_MAP.md` 第 1 节（模块表，知道每个模块干什么）
4. 打开 `LayerController` + `LayerMetadataService`，这是最薄的完整切片

### 路径 B：接手某个功能（以预警为例）

1. `CODE_MAP.md` 第 7 节找到「改预警判定规则」
2. 读 `AlertRecordsTask`（判定主流程）
3. 读 `AlertRuleService` / `AlertRecordsService`（数据读写）
4. 查表结构：`alert_rules`、`alert_records`（字段含义见 `project_rules.md` 6.2）
5. 看 `AI_CHANGELOG.md` 里与预警相关的条目（#001、#018、#019 等）
6. 跑一次测试：`mvnw test -Dtest=AlertRecordsTaskTest`

### 路径 C：排查线上问题

1. 先确认代码版本：`git log --oneline -10` 和线上部署提交
2. 查 `AI_CHANGELOG.md` 最近条目，看是否有相关改动
3. 查接口契约是否变化：`API_CHANGELOG.md`
4. 再看日志：`journalctl -u polaris -n 200 --no-pager`
5. 最后才读源码，用 `CODE_MAP.md` 定位

---

## 3. 读 AI 生成代码的 6 个提问

每读一个方法，先问：

1. **它的输入从哪来？**（Controller 参数 / 定时任务 / 其他 Service）
2. **它的输出到哪去？**（落库 / 返回 / 调外部）
3. **失败会怎样？**（抛异常 / 吞掉 / 事务回滚）
4. **是否在事务里？**（文件、GeoServer、外部 API 不能在事务里做）
5. **边界值怎么处理？**（`null`、空集合、`listByIds` 空集合）
6. **有没有对应的测试？**（`src/test/java` 同名类）

能回答这 6 个问题，这段代码就算读懂了。

---

## 4. 已知坑速查（读代码时最容易踩）

| 坑 | 现象 | 正确做法 |
| :--- | :--- | :--- |
| 软删表忘记过滤 | 已删除数据又出现 | 查询显式 `.eq(Xxx::getIsDeleted, false)` |
| `listByIds` 传空集合 | SQL 报 `IN ()` 语法错误 | 先判空 |
| 用 `ST_Area(geom)` | 面积是平方度，没有意义 | `ST_Area(geom::geography)` |
| 点包含用 `ST_Contains` | 边界线上的点漏判 | 用 `ST_Intersects` |
| 事务内删文件 | 回滚后文件已丢 | `afterCommit` 回调里删 |
| `new BusinessException(RC, "文案")` | 前端只看到默认文案 | `BusinessException.withMessage(...)` |
| 修改已执行的 changeset | 启动校验失败 | 追加新 changeset |
| JSONB 字段查询为 null | 反序列化没生效 | 类上 `@TableName(autoResultMap = true)` |
| Map key 取不到 | PG 把列名转小写 | 用 `"aream2"` 这类全小写 key |

完整清单见 `.trae/rules/project_rules.md` 第 10、11 节。

---

## 5. 如何用 AI_CHANGELOG 追溯

每条记录固定包含：你的要求 / 改动 / 影响范围 / 如何验证 / 遗留。

用法：

```bash
# 看最近 5 条改动
head -120 docs/AI_CHANGELOG.md

# 搜某个关键词的改动（如预警）
git log -S "alert" --oneline
```

**遇到文档和代码不一致时**：以代码为准，并在 `AI_CHANGELOG.md` 追加一条勘误，而不是偷偷改文档。

---

## 6. 文档维护规则

| 触发 | 动作 |
| :--- | :--- |
| 新增/删除模块 | 更新 `ARCHITECTURE.md` 第 4 节、`CODE_MAP.md` 第 1 节 |
| 新增接口或字段语义变化 | 更新 `contract/API_CHANGELOG.md` |
| 新增关键约束或踩坑 | 更新本文件第 4 节 |
| 每次产生文件写入 | 追加 `AI_CHANGELOG.md` |
| 架构级决策（引入依赖、改核心抽象） | 先在 `AI_CHANGELOG.md` 写理由，再改代码 |
