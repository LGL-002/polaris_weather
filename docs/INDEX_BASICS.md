# 数据库索引新手教程（Polaris 项目语境）

> 读这份文档你需要知道：什么是 PostgreSQL、本项目用 PostGIS、Liquibase 是我们的迁移工具。
> 不用知道 B+ 树的磁盘页结构，那是数据库内核工程师关心的。我们关心的是：**什么时候该加索引、加什么类型、怎么验证它真的生效了**。
> 所有案例都来自本仓库真实 SQL，每个案例先讲"为什么需要"，再讲"之前是什么样"（反面教材），再讲"正确做法"，最后给 EXPLAIN 对比。

---

## 一、三个最基本的结论（先记住这三条）

1. **索引是用来加速查询的，不是用来加速写入的**。`INSERT`/`UPDATE`/`DELETE` 每改一行，所有相关索引也要同步更新。索引越多，写入越慢。**不要全字段建索引**。
2. **索引不是越多越好**。一个表的索引数通常 2~5 个就够了，超过这个数量先问自己：是不是查询模式设计有问题？
3. **数据库不会自动帮你建索引**（除了主键和唯一约束）。你加了字段、写了 `WHERE a = ?`，数据库不会自动猜到你要按 a 查。**每个高频查询条件都要你主动考虑索引**。

---

## 二、三种索引类型快速对照（PostgreSQL + PostGIS）

| 类型             | 适用场景                                                                    | 这个项目里用在哪                                                                                                          |
| :--------------- | :-------------------------------------------------------------------------- | :------------------------------------------------------------------------------------------------------------------------ |
| **B-tree** | 普通列的等值、范围、比较查询（`a = ?`、`a BETWEEN ? AND ?`、`a > ?`） | 几乎所有业务表（`weather_data` 的 `(region_id, observed_at)`、`users.username`、`admin_boundaries` 的 bbox 四列） |
| **GIST**   | 几何/空间查询（`ST_Intersects`、`ST_Contains`）、全文检索、数组包含     | `admin_boundaries.geom`、`stations.location`                                                                          |
| **GIN**    | JSONB 字段的 key/value 查询                                                 | `layer_metadata.style_config`、`stations.metadata`                                                                    |

**B-tree 不认识 `<` `>=` 以外的特殊查询**，GIST 也不认识普通列比较。两者互补，不能互相替代。这就是本项目 bbox 两级过滤同时需要 GIST（几何）和 B-tree（bbox 列）的原因。

---

## 三、案例 1：admin_boundaries 的 bbox B-tree 索引（我们正在修的这个 bug）

### 3.1 查询是什么样

来自 [AdminBoundaryMapper.searchByBbox](file:///e:/develop/Java/program/java_weather_system/src/main/java/com/example/java_weather_system/modules/boundary/mapper/AdminBoundaryMapper.java#L51-L63)：

```sql
WHERE min_lon <= #{maxLon} AND max_lon >= #{minLon}    -- ① bbox 粗筛（普通列比较）
  AND min_lat <= #{maxLat} AND max_lat >= #{minLat}
  AND ST_Intersects(geom, ST_MakeEnvelope(...))         -- ② GIST 细筛（空间函数）
```

### 3.2 为什么 B-tree 不可省

只有 GIST 索引（changeset 2 已建）时，PostgreSQL 只能用 GIST 匹配 `ST_Intersects`。但 `ST_Intersects` 要对每一行做完整的几何计算——把 5000 条边界每一条的多边形跟查询框做相交判断，5000 次 JTS 运算，很慢。

**两级过滤的意义**：先用便宜的 bbox 列比较（4 个 `<=` `>=`，整数级别的运算）筛掉 99% 完全不相交的行，剩下 1% 再去做昂贵的 GIST 几何计算。这叫"粗筛→细筛"模式，是 GIS 查询的经典套路。

但粗筛这一步，数据库需要能**快速跳到 bbox 四列满足条件的行**——这正是 B-tree 索引的作用。

### 3.3 反面教材：我们的前态

changeset 5 加了 `min_lon/min_lat/max_lon/max_lat` 四列，但**漏了建 B-tree 索引**。Mapper 注释写着"走 `idx_admin_boundaries_bbox`"，实际不存在。

结果：PostgreSQL 看到四个普通列比较，GIST 索引不认识这些，只能**全表扫描**（Seq Scan），bbox 粗筛形同虚设。

### 3.4 正确做法

在**新 Liquibase changeset**（admin:10，**不能改 changeset 5**）里追加：

```sql
-- 复合 B-tree 索引，直接覆盖框选四个条件
CREATE INDEX IF NOT EXISTS idx_admin_boundaries_bbox_4col
    ON admin_boundaries(min_lon, min_lat, max_lon, max_lat);
```

为什么四个列都放进去？因为我们的查询条件是四列都用——复合索引的"最左前缀原则"让前 1~4 列的任何组合都能走这个索引。

### 3.5 EXPLAIN 对比

用你本地 PostGIS 跑这个：

```sql
EXPLAIN (ANALYZE, FORMAT TEXT)
SELECT * FROM admin_boundaries
WHERE min_lon <= 120 AND max_lon >= 100
  AND min_lat <= 40  AND max_lat >= 30
  AND ST_Intersects(geom, ST_MakeEnvelope(100, 30, 120, 40, 4326));
```

**改之前预期输出**（关键两行）：

```
Seq Scan on admin_boundaries   ← 全表扫
  Filter: (min_lon <= '120'::numeric ...) AND ST_Intersects(geom, ...)
  Rows Removed by Filter: 大部分行
```

**改之后预期输出**：

```
Index Scan using idx_admin_boundaries_bbox_4col on admin_boundaries   ← 先走 B-tree
  Index Cond: (min_lon <= '120'::numeric AND min_lat <= '40'::numeric
               AND max_lon >= '100'::numeric AND max_lat >= '30'::numeric)
  Filter: ST_Intersects(geom, ...)   ← 只剩几何计算，行数已经很少
  Rows Removed by Filter: 几乎没有
```

### 3.6 复合索引 vs 多个单列索引

为什么不建四个单列 B-tree？因为 PostgreSQL 对多个单列索引用 `Bitmap AND` 合并时，需要先分别扫每个索引拿到 rowid 集合，再求交集，开销比直接一个复合索引大。四列复合索引一次就过滤完。

> 决策口诀：**高频查询条件如果总是一起出现在同一个 WHERE 里，用复合索引；如果各自独立出现，用单列索引。**

---

## 四、案例 2：weather_data 的唯一索引（同时管数据完整性和加速）

### 4.1 查询/约束是什么样

来自 changeset 9：

```sql
CREATE UNIQUE INDEX IF NOT EXISTS uk_weather_data_region_time
    ON weather_data(region_id, observed_at);
```

业务含义：**同一个区域同一个时刻只能有一条气象数据**。这既是业务规则（CSV 导入幂等的依赖），也是查询加速索引。

### 4.2 为什么 unique 不只是约束

很多人以为 `CREATE UNIQUE INDEX` 只是管重复值的约束。其实它同时还是一个 B-tree 索引。任何按 `region_id`、或 `(region_id, observed_at)` 查的查询都能直接用它，不需要额外建索引。

### 4.3 最左前缀原则（这个很重要）

复合索引 `(region_id, observed_at)` 能加速的查询：

| 查询条件                                    | 能不能走这个索引 | 为什么                                         |
| :------------------------------------------ | :--------------- | :--------------------------------------------- |
| `WHERE region_id = ? AND observed_at > ?` | ✅ 走            | 前两列都用到了                                 |
| `WHERE region_id = ?`                     | ✅ 走            | 最左前缀（只用第一列）                         |
| `WHERE observed_at > ? AND region_id = ?` | ✅ 走            | PostgreSQL 能自动重排，逻辑等价                |
| `WHERE observed_at > ?`                   | ❌ 不走          | **跳过了第一列 region_id**，最左前缀失效 |

> **教训**：复合索引列顺序要按"谁单独查询频率更高"来排列。在本项目，`region_id` 单独出现的频率远高于 `observed_at` 单独出现，所以 `(region_id, observed_at)` 是对的，反过来就错。

---

## 五、案例 3：JSONB 字段用 GIN 索引（style_config / metadata）

### 5.1 为什么 B-tree 对 JSONB 没用

JSONB 是键值对，`style_config.color = '#ff0000'` 这种查询没法用普通 B-tree——B-tree 擅长排序列值的字典序，但 JSON 结构是嵌套的、键不固定。

### 5.2 GIN 索引的作用

来自 changeset 6 和 7：

```sql
CREATE INDEX IF NOT EXISTS idx_layer_metadata_style
    ON layer_metadata USING gin (style_config);

CREATE INDEX IF NOT EXISTS idx_stations_metadata_gin
    ON stations USING gin (metadata);
```

GIN（Generalized Inverted Index）是**倒排索引**——把 JSON 里的每个 key/value 提取出来当索引项，类似搜索引擎。查询时用 `style_config @> '{"color":"#ff0000"}'::jsonb` 这种操作符，GIN 能快速定位。

### 5.3 什么时候给 JSONB 加 GIN

- 你有明确的查询需求（"我要按 style_config.color 找图层"）→ 加
- 你只是把 JSONB 当"放扩展字段的黑盒"，从来不会按里面的值查 → **不加**（省写入开销）

---

## 六、索引优化的日常流程（四步走）

### Step 1：先看 EXPLAIN，不要猜

```sql
EXPLAIN (ANALYZE, FORMAT TEXT) <你的查询>
```

三个关键字眼要盯住：

- **Seq Scan** = 全表扫，大概率需要索引
- **Index Scan** = 走了索引，好
- **Rows Removed by Filter: 很大数字** = 索引没把有效行筛干净，索引选得不好

### Step 2：对齐你的查询模式

- `SELECT * FROM t WHERE a = ?` → 单列 B-tree on `(a)`
- `SELECT * FROM t WHERE a = ? AND b BETWEEN ? AND ?` → 复合 B-tree on `(a, b)`（等值列在前，范围列在后）
- `WHERE ST_Intersects(geom, ...)` → GIST on `(geom)`
- `WHERE jsonb_col @> '{"k":"v"}'::jsonb` → GIN on `(jsonb_col)`

### Step 3：Liquibase 追加 changeset（本项目铁律）

```sql
--changeset admin:XX splitStatements:false endDelimiter:;
--comment: 为 xxx 建 B-tree 索引，加速 yyy 查询
CREATE INDEX IF NOT EXISTS idx_xxx ON t(a, b, c);
```

**绝对不要改已执行的 changeset**（哪怕你发现它写错了）。旧 changeset 一旦跑过，它在目标库的 checksum 已经记在 Liquibase 日志表里，改了就会启动失败。新索引永远追加新 changeset。

### Step 4：验证

- 用 EXPLAIN 跑一遍，确认 `Seq Scan` 变成了 `Index Scan`
- 回归一下业务接口，确保没有因为新索引引入副作用（几乎不会有，但保险起见）
- 本地启动空库让 Liquibase 从头跑，确认 `IF NOT EXISTS` 幂等

---

## 七、我们项目已有的索引（盘点 + 评价）

| 表                              | 索引                                                      | changeset | 类型            | 评价                                          |
| :------------------------------ | :-------------------------------------------------------- | :-------- | :-------------- | :-------------------------------------------- |
| `admin_boundaries.geom`       | `idx_admin_boundaries_geom`                             | 2         | GIST            | ✅ 必须，空间查询不能没有                     |
| `admin_boundaries` bbox 四列  | ——（缺）                                                | ——      | ——            | ❌ **就是这次补的 T03**                 |
| `weather_data`                | `uk_weather_data_region_time (region_id, observed_at)`  | 9         | UNIQUE B-tree   | ✅ 一石二鸟（约束+加速）                      |
| `weather_data`                | `idx_weather_data_observed_at`                          | 1         | B-tree          | ✅ 单独按时间查用                             |
| `weather_data`                | `idx_weather_data_region_time (region_id, observed_at)` | 1         | B-tree          | ⚠️ 和上面那个 UNIQUE 索引重复，保留一个即可 |
| `layer_metadata.style_config` | `idx_layer_metadata_style`                              | 6         | GIN             | ✅                                            |
| `stations.location`           | `idx_stations_location`                                 | 7         | GIST            | ✅                                            |
| `stations(station_code)`      | `uk_stations_station_code`                              | 7         | 部分唯一 B-tree | ✅ WHERE 过滤软删行再唯一                     |
| `raster_data(status)`         | `idx_raster_status`                                     | 8         | 部分 B-tree     | ✅ WHERE 过滤软删再加速                       |

---

## 八、百万数据规模下的进阶话题（留给未来）

当前项目 admin_boundaries 几百条、weather_data 不到一万条，所有 EXPLAIN 看起来都很快。到了百万级（ROADMAP T11）需要新策略：

1. **深分页**：`OFFSET 100000` 会让数据库先跳过前 10 万行，不能接受。改成游标分页（`WHERE id > last_id LIMIT 20`）。
2. **写入削峰**：批量插入用 JDBC batch + `ON CONFLICT DO NOTHING`（我们已经在 WeatherDataBatchInserter 里这么做了）。
3. **分区**：`weather_data_archive` 表已声明 PARTITION BY RANGE，但没建分区、零代码引用。ROADMAP T12 决定落地还是废弃。
4. **CONCURRENTLY 加索引**：大表加普通 `CREATE INDEX` 会锁表。百万级以上用 `CREATE INDEX CONCURRENTLY`（不能放在事务里，Liquibase 里要 special handling）。

---

## 九、决策速查卡片

| 你有什么查询                                    | 建什么索引                      | Liquibase 里写什么                                            |
| :---------------------------------------------- | :------------------------------ | :------------------------------------------------------------ |
| `WHERE col = ?`                               | 单列 B-tree                     | `CREATE INDEX idx_t_col ON t(col);`                         |
| `WHERE a = ? AND b = ? AND c BETWEEN ? AND ?` | 复合 B-tree，等值列在前范围在后 | `CREATE INDEX ... ON t(a, b, c);`                           |
| `WHERE a = ? OR b = ?`                        | **两个单列**，不要复合    | 分别建两个                                                    |
| `WHERE ST_Intersects(geom, ...)`              | GIST                            | `CREATE INDEX ... ON t USING GIST(geom);`                   |
| `WHERE jsonb_col @> '{"k":"v"}'::jsonb`       | GIN                             | `CREATE INDEX ... ON t USING gin(jsonb_col);`               |
| 要保证 `(a, b)` 不重复                        | 唯一 B-tree                     | `CREATE UNIQUE INDEX ... ON t(a, b);`                       |
| 软删表只对未删行建唯一                          | **部分唯一**              | `CREATE UNIQUE INDEX ... ON t(a) WHERE is_deleted = false;` |

---

## 十、这个项目的一个特别坑（已踩）

**changeset 1 和 changeset 9 对 weather_data 的 `(region_id, observed_at)` 索引建了两次**，一个是普通 B-tree，一个是 UNIQUE B-tree。PostgreSQL 会认为它们是冗余的——UNIQUE 索引已经能覆盖普通查询。虽然性能上不会出错，但占磁盘、拖写入。百万级优化时（T11）把冗余的那个（changeset 1 里的 `idx_weather_data_region_time`）用新 changeset `DROP INDEX CONCURRENTLY` 删掉。
