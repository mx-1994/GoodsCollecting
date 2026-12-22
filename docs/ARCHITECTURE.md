# GoodsCollecting — 1.0 系统架构与接口设计文档

> 文档状态：v1.0.0 正式架构基线（归档日期：2026-12-22）
> 包名：`com.goodscollecting.app` · 数据库版本：Room Schema v4 · 目标 SDK：Android 17（API 37）

---

## 1. 技术栈与工程约束

### 1.1 工具链与核心依赖（来源：`gradle/libs.versions.toml`、`app/build.gradle.kts`）

| 层次 | 选型与精确版本 | 职责 |
| :--- | :--- | :--- |
| **构建工具链** | Gradle `9.4.1` · AGP `9.2.1` · JDK `21` | 构建编排与 R8 Full Mode 打包 |
| **语言与编译** | Kotlin `2.2.10`（AGP 内置）· KSP `2.3.4` | 纯 Kotlin 业务实现与 Room 编译期代码生成 |
| **Android SDK** | `minSdk = 37`, `targetSdk = 37`, `compileSdk = 37.1` | 专精 Android 17，零老版本兼容包袱 |
| **UI 框架** | Jetpack Compose BOM `2026.12.00` · Material 3 (`1.5.0`) · `material-icons-core` | 声明式 UI、暗黑牌桌主题、`Canvas` 矢量纹章与 3D 翻卡动效 |
| **架构与状态** | `activity-compose 1.10.1` · `lifecycle-* 2.9.0` · 手写轻量状态路由 | 单 Activity + 单向数据流（UDF：`ViewModel` + `StateFlow`/`SharedFlow`） |
| **本地持久化** | Room `2.8.5` (`room-runtime`, `room-ktx`, `room-compiler`) | SQLite 关系存储、响应式 `Flow` 查询与 `@Transaction` 原子事务 |
| **序列化与媒体** | Android 内置 `org.json` + `java.util.Base64` + `ImageDecoder` + `LruCache` | 零第三方依赖完成 JSON 备份编解码与 `256×256` WebP 图标缓存 |
| **单测框架** | JUnit `4.13.2` · `org.json:json 20250517`（仅 `testImplementation`） | 33 项纯 JVM 领域逻辑与编解码单元测试 |

### 1.2 依赖克制清单（明确禁止引入）
- **禁止**：Hilt / Dagger、Retrofit / OkHttp、Glide / Coil、Lottie、Gson / Moshi、Navigation-Compose、`material-icons-extended`。
- **优化配置**：`gradle.properties` 开启 `android.enableR8.fullMode=true`、`android.nonTransitiveRClass=true`；Release 开启 `isMinifyEnabled = true`、`isShrinkResources = true`，实测 APK **3.01 MB**。

---

## 2. 分层架构与单向数据流（UDF）

应用采用无 DI 框架的轻量三层架构（手动单例装配于 `GoodsCollectingApp`）：

```mermaid
flowchart TD
    subgraph UI["UI Presentation Layer (Jetpack Compose)"]
        Nav["GoodsCollectingNavApp (轻量状态路由 & 弹窗宿主)"]
        Screens["DeckHome / PrizePool / CollectionBinder / WishDetail / Settlement"]
        Sheets["WishEditor / QuickSave / TransferSavings / PoolTransfer / DisciplineSheets / OpenLinkChooser / BackupDialog"]
        Nav --> Screens
        Nav --> Sheets
    end

    subgraph VM["State Layer"]
        GVM["GoodsViewModel\nStateFlow(activeWishes, completedWishes, poolRecords,\ndisciplineHabits, disciplineLedger, globalSummary, topSources)\nSharedFlow(messages)"]
    end

    subgraph Domain["Pure Domain Engines (JVM Unit-Tested)"]
        Rules["MoneyUtils · DateUtils · TransferPlanner · DisciplineRules\nLinkRouter · ShareParser · CropMath · CardRarity"]
    end

    subgraph Data["Data Layer"]
        Repo["GoodsRepository"]
        DAO["GoodsDao (Room SQL + @Transaction)"]
        DB["GoodsDatabase (SQLite Schema v4)"]
        Icons["CardIconStorage (filesDir/card_icons + LruCache)"]
        Codec["BackupCodec (org.json + Base64)"]
        Repo --> DAO --> DB
        Repo --> Icons
        Repo --> Codec
    end

    UI -->|"用户意图 (Events)"| GVM
    GVM -->|"不可变状态流 (StateFlow / SharedFlow)"| UI
    GVM --> Repo
    Repo --> Rules
    UI --> Rules
```

---

## 3. 代码目录结构说明

```text
GoodsCollecting/
├── AGENTS.md                           # Agent 与协作开发硬约束
├── README.md                           # 安装、环境变量、运行与发布指南
├── progress.md                         # 开发里程碑与变更追踪（工作日志）
├── docs/                               # 1.0 归档文档（PRD / ARCHITECTURE / CHANGELOG）
├── gradle/
│   ├── libs.versions.toml              # 集中依赖版本目录
│   └── wrapper/                        # Gradle 9.4.1 Wrapper
├── settings.gradle.kts                 # 仓库配置（阿里云镜像优先 + Google/MavenCentral）
├── build.gradle.kts                    # 顶层插件声明
├── gradle.properties                   # JVM/R8 Full Mode/SDK 37.1 编译属性
└── app/
    ├── build.gradle.kts                # Android 17 模块配置、R8 与打包裁剪
    ├── proguard-rules.pro              # Release 剔除 debug Log 规则
    └── src/
        ├── main/
        │   ├── AndroidManifest.xml     # 零敏感权限 + <queries> 电商/浏览器可见性 + ACTION_SEND
        │   ├── res/                    # 自适应图标、主题、应用名资源
        │   └── java/com/goodscollecting/app/
        │       ├── GoodsCollectingApp.kt       # 懒加载装配 Database / IconStorage / Repository
        │       ├── MainActivity.kt             # Edge-to-Edge 入口与系统分享 Intent 解析
        │       ├── data/
        │       │   ├── Entities.kt             # 4 张 Room 表实体 + 4 个聚合查询 Projection
        │       │   ├── GoodsDatabase.kt        # Schema v4 定义与 MIGRATION_1_2 / 2_3 / 3_4
        │       │   ├── GoodsDao.kt             # 响应式查询与 7 个 @Transaction 原子事务
        │       │   ├── GoodsRepository.kt      # 领域转换、业务校验、文件清理与备份编排
        │       │   ├── BackupCodec.kt          # 零依赖 JSON Schema v1 编解码与合法性校验
        │       │   └── CardIconStorage.kt      # 256×256 WebP 私有存储、路径防穿越与 LruCache
        │       ├── model/
        │       │   ├── Models.kt               # 不可变领域模型（WishCard, GlobalSummary 等）
        │       │   ├── MoneyUtils.kt           # 整数分解析、输入清洗、千分位格式化
        │       │   ├── DateUtils.kt            # 纯 YYYY-MM-DD 解析、UTC 毫秒转换、历时天数
        │       │   ├── TransferPlanner.kt      # 转移预览与 FIFO 整数分精确拆分溢出算法
        │       │   ├── DisciplineRules.kt      # 自律值整数解析、1:1 分值换算与撤销判定
        │       │   ├── LinkRouter.kt           # 链接规范化、电商/浏览器白名单过滤、Deep Link 唤起
        │       │   ├── ShareParser.kt          # 系统分享文本本地正则提取 URL/价格/标题
        │       │   ├── CropMath.kt             # 圆形选区坐标反算源图裁切像素框
        │       │   ├── CardRarity.kt           # 四档稀有度价格阈值与配色表
        │       │   └── CardEmblem.kt           # 8 款纯 Canvas 矢量纹章绘制
        │       └── ui/
        │           ├── GoodsViewModel.kt       # 全量 StateFlow 暴露与协程业务指令调度
        │           ├── GoodsCollectingNavApp.kt# 顶层脚手架、SAF 启动器、路由与弹窗总控
        │           ├── theme/                  # CardGameColors、CardGameTypography 主题配置
        │           ├── screens/                # 5 个完整页面（DeckHome / PrizePool / CollectionBinder / WishDetail / Settlement）
        │           └── components/             # 11 个可复用卡牌与 BottomSheet 交互组件
        └── test/java/com/goodscollecting/app/  # 8 个 JVM 单测套件（共 33 项测试）
```

---

## 4. 数据库 Schema 与数据模型（Room v4）

数据库文件：`goods_collecting.db`（SQLite，Room `2.8.5`）。

### 4.1 实体关系图（ER Diagram）

```mermaid
erDiagram
    wish_item ||--o{ saving_record : "wish_id (nullable, ON DELETE CASCADE)"
    discipline_habit ||--o{ discipline_ledger : "habit_id (nullable, ON DELETE SET NULL)"

    wish_item {
        INTEGER id PK "AUTOINCREMENT"
        TEXT title "NOT NULL"
        TEXT url "NULL"
        INTEGER target_cents "NOT NULL (Long 分)"
        TEXT emblem_id "NOT NULL"
        TEXT icon_image_path "NULL (私有 WebP 文件名)"
        INTEGER status "NOT NULL (0=ACTIVE, 1=COMPLETED)"
        TEXT created_date "NOT NULL (YYYY-MM-DD)"
        TEXT completed_date "NULL"
        INTEGER completed_target_cents "NULL (结算快照)"
        INTEGER completed_saved_cents "NULL (结算快照)"
    }

    saving_record {
        INTEGER id PK "AUTOINCREMENT"
        INTEGER wish_id FK "NULL 时归属自律奖池"
        TEXT source "NOT NULL"
        INTEGER amount_cents "NOT NULL (Long 分, >0)"
        TEXT record_date "NOT NULL (YYYY-MM-DD)"
    }

    discipline_habit {
        INTEGER id PK "AUTOINCREMENT"
        TEXT title "NOT NULL"
        INTEGER points_per_log "NOT NULL (Long 点, >0)"
        TEXT created_date "NOT NULL (YYYY-MM-DD)"
    }

    discipline_ledger {
        INTEGER id PK "AUTOINCREMENT"
        INTEGER habit_id FK "NULL (兑换流水或已删行为)"
        TEXT title "NOT NULL"
        INTEGER points_delta "NOT NULL (+打卡 / -兑换)"
        TEXT record_date "NOT NULL (YYYY-MM-DD)"
    }
```

### 4.2 索引与迁移演进

- **索引清单**：
  - `wish_item(status)`
  - `saving_record(wish_id)`, `saving_record(record_date)`
  - `discipline_ledger(habit_id)`, `discipline_ledger(record_date)`
- **显式无损迁移链（`GoodsDatabase.kt`）**：
  - `MIGRATION_1_2`：`wish_item` 新增 `icon_image_path TEXT DEFAULT NULL`。
  - `MIGRATION_2_3`：重建 `saving_record` 允许 `wish_id` 为 `NULL`（承接奖池独立流水与溢出），保留原有全部数据与双索引。
  - `MIGRATION_3_4`：新建 `discipline_habit` 与 `discipline_ledger` 表（外键 `ON DELETE SET NULL`）及双索引。

---

## 5. 主要内部接口与契约设计

### 5.1 DAO 关键原子事务接口（`GoodsDao`）

| 方法 | 事务类型 | 核心行为与保证 |
| :--- | :--- | :--- |
| `deleteActiveWishPreservingSavingsToPool(wishId)` | `@Transaction` | 统计原卡蓄能笔数与总额 → `UPDATE saving_record SET wish_id = NULL` → 删除 `wish_item`，返回 `(preservedCount, preservedCents)` |
| `applyAllocationAtomic(fromWishId, toWishId, ops, deleteSourceIfEmpty)` | `@Transaction` | 按 `TransferPlanner.planAllocation` 输出的精确拆分指令批量更新/插入 `saving_record`（目标卡 + 溢出入奖池），源卡为空且勾选删除时原子删源卡 |
| `createWishAndApplyAllocationAtomic(newWish, fromWishId, ops, deleteSourceIfEmpty)` | `@Transaction` | 原子插入新心愿卡并立即将源卡或奖池记录按拆分计划注入新卡 |
| `redeemDisciplinePointsToPoolAtomic(points, amountCents, recordDate)` | `@Transaction` | 校验 `0 < points ≤ SUM(points_delta)` → 插入 `-points` 自律值流水 + 插入 `wish_id = NULL` 的「自律奖励兑换」奖池流水 |
| `revokeDisciplineCheckInAtomic(entryId)` | `@Transaction` | 校验目标记录为正值打卡且 `当前总自律值 ≥ entry.pointsDelta` → 删除该条打卡，防止负余额 |
| `replaceAllData(...)` / `mergeData(...)` | `@Transaction` | 全量清空重写或追加合并心愿、流水、奖池记录、自律行为与自律值流水，重建 `habitId` 关联 |

### 5.2 Repository / ViewModel 领域命令接口（`GoodsRepository` & `GoodsViewModel`）

- **响应式查询流（`StateFlow`，`SharingStarted.WhileSubscribed(5_000)`）**：
  - `activeWishes: StateFlow<List<WishCard>>`
  - `completedWishes: StateFlow<List<WishCard>>`
  - `poolRecords: StateFlow<List<SavingEntry>>`
  - `disciplineHabits: StateFlow<List<DisciplineHabit>>`
  - `disciplineLedger: StateFlow<List<DisciplineLedgerEntry>>`
  - `globalSummary: StateFlow<GlobalSummary>`（单条 SQL 聚合 7 项全局指标）
  - `topSources: StateFlow<List<SourceStat>>`（`GROUP BY TRIM(source)` 取 Top 5）
  - `selectedWish` / `selectedWishRecords`（基于 `_selectedWishId.flatMapLatest` 动态订阅）
  - `messages: SharedFlow<String>`（一次性暗黑描金 Snackbar 提示总线）
- **写操作命令**：
  - 心愿：`createWish`, `updateWish`, `deleteWish`（自动清理不再引用的私有 WebP 图标）, `settleWish`, `reopenWish`
  - 蓄能与迁移：`addSaving`, `addPoolSaving`, `deleteSaving`, `transferSavingsToExistingWish`, `createWishAndTransferSavings`, `transferFromPoolToExistingWish`, `createWishAndTransferFromPool`
  - 自律行为：`createDisciplineHabit`, `updateDisciplineHabit`, `deleteDisciplineHabit`, `checkInDisciplineHabit`, `deleteDisciplineCheckIn`, `redeemDisciplinePointsToPool`
  - 备份：`generateBackupJson`, `importBackupJson(jsonText, BackupImportMode)`

### 5.3 本地 JSON 备份协议（`BackupCodec`，Schema v1）

```json
{
  "app": "GoodsCollecting",
  "schemaVersion": 1,
  "exportedDate": "2026-12-22",
  "wishes": [
    {
      "title": "商品名称",
      "url": "https://... | null",
      "targetCents": 59999,
      "emblemId": "tech",
      "iconImageBase64": "(可选，256x256 WebP Base64)",
      "status": 0,
      "createdDate": "2026-12-01",
      "completedDate": null,
      "completedTargetCents": null,
      "completedSavedCents": null,
      "records": [
        { "source": "没喝奶茶", "amountCents": 2000, "recordDate": "2026-12-02" }
      ]
    }
  ],
  "poolRecords": [
    { "source": "忍住没买盲盒", "amountCents": 6900, "recordDate": "2026-12-22" }
  ],
  "disciplineHabits": [
    { "title": "健身", "pointsPerLog": 10, "createdDate": "2026-12-20" }
  ],
  "disciplineLedger": [
    { "title": "健身", "pointsDelta": 10, "recordDate": "2026-12-21" },
    { "title": "1:1 兑换奖池奖金", "pointsDelta": -10, "recordDate": "2026-12-22" }
  ]
}
```

> 校验约束：`app == "GoodsCollecting"`、`schemaVersion == 1`、金额/单次点数 `> 0`、全部日期符合 `ISO_LOCAL_DATE`、`SUM(disciplineLedger.pointsDelta) >= 0`；`poolRecords`、`disciplineHabits`、`disciplineLedger`、`iconImageBase64` 均向后兼容可省略。

### 5.4 Android 17 系统能力集成契约

| 能力 | 实现方式 | 所需权限 |
| :--- | :--- | :--- |
| 全面屏沉浸 | `enableEdgeToEdge` + `SystemBarStyle.dark(TRANSPARENT)` + `statusBarsPadding` / `navigationBarsPadding` | 无 |
| 分享接链 | `AndroidManifest` 声明 `ACTION_SEND` (`text/plain`) + `MainActivity.onCreate/onNewIntent` → `ShareParser` | 无 |
| 自定义图片 | `ActivityResultContracts.PickVisualMedia`（系统 Photo Picker）+ `ImageDecoder` 下采样 + `CardIconStorage` 私有目录 | 无 |
| 备份文件读写 | `ActivityResultContracts.CreateDocument` / `OpenDocument`（系统 SAF） | 无 |
| 本机应用路由 | `<queries>` 声明优先电商包名 + `CATEGORY_APP_BROWSER` + `http/https VIEW` + `LinkRouter` 白名单过滤 | 无 |

---

## 6. 测试覆盖与质量基线

当前共 **8 个 JVM 单元测试类、33 项用例**（执行 `./gradlew testDebugUnitTest` 全部通过）：

| 测试文件 | 用例数 | 覆盖范围 |
| :--- | :---: | :--- |
| `TransferPlannerTest.kt` | 7 | 转移预览、全量/部分删源卡约束、FIFO 边界拆账溢出入奖池、100% 整数分守恒 |
| `DisciplineRulesTest.kt` | 5 | 自律值整数校验、输入清洗、1:1 整数分换算、兑换上限、已兑防负余额撤销拦截 |
| `LinkRouterTest.kt` | 5 | 中文分享文本 URL 提取、电商平台匹配、原生 Deep Link 改写、非电商非浏览器包名过滤 |
| `BackupCodecTest.kt` | 4 | 含图标/奖池/自律数据全量往返、旧版 JSON 向下兼容、篡改/非法日期与负自律值拒收 |
| `CropMathTest.kt` | 4 | 横图/竖图无黑边基础缩放、边界平移夹紧、圆形选区反算像素矩形 |
| `MoneyUtilsTest.kt` | 4 | 分精度解析、非法输入拦截、实时输入清洗、千分位与可编辑格式化 |
| `DateUtilsTest.kt` | 3 | `YYYY-MM-DD` 合法性校验、UTC 毫秒互转、含首尾历时天数 |
| `ShareParserTest.kt` | 1 | 电商分享文本正则提取商品标题、链接与目标价格 |
