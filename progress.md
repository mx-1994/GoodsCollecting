# GoodsCollecting — 项目需求与开发进度

> 单一事实来源：记录核心需求、已拍板边界、架构约束、阶段进度、验证指标与待办事项。每次功能迭代或发版均同步更新本文件并提交 Git。

---

## 1. 产品定位与核心需求

**GoodsCollecting** 是一款面向个人自用的轻量化、高性能 Android 原生攒钱激励应用：为心仪商品铸造“心愿卡”，通过**双引擎蓄能**攒满目标——**钱可以靠一笔笔克制省出来，也可以通过自律行为奖励获得**——攒满后触发卡片游戏风格的破封结算奖励并收入藏品卡册。

### 已拍板需求边界（2026-12-22）
1. **平台与版本**：仅支持 Android 17（`minSdk = 37`, `targetSdk = 37`, `compileSdk = 37.1`），不背负老版本兼容开销。
2. **纯离线 & 数据防丢**：不申请 `INTERNET` 或存储权限；提供基于系统 SAF 的本地 JSON 导出与导入（支持**合并导入**与**覆盖恢复**，带完整 schema 校验与事务写入）。
3. **极简双引擎蓄能闭环**：
   - 不做克制记账一键预设、不做桌面小组件。
   - **引擎一 · 克制省钱**：蓄能记账仅需输入 **省下金额（精确到分）** + **省钱来源** + **记录日期（仅年月日 `YYYY-MM-DD`，无时分秒）**；支持直接蓄入心愿卡或暂存自律奖池。
   - **引擎二 · 自律行为奖励**：自律奖池支持自定义自律行为与单次自律值（如「健身」+10 点/次、「每天学习2小时视频剪辑」+10 点/次），按年月日打卡累积自律值，并可随时 **1:1 兑换为奖池奖金（1 点 = ¥1.00）** 再自由分配至心愿卡。
   - **蓄能保底与自由流转**：删除进行中的心愿卡时，若名下有蓄能记录，即使直接删除也会自动将全部蓄能转入奖池保留；换心愿转移超出目标剩余金额的部分同样自动落入奖池。
   - 支持保存商品链接并在结算/详情页按电商/浏览器白名单一键跳转下单；支持接收系统“分享”文本本地正则预填 URL/价格；支持单条流水撤销、超额省钱计入战利品、已收编卡片误操作撤销。
4. **视觉与交互风格**：**卡片游戏风格（Obsidian Tabletop + Collectible Cards）**
   - 按目标金额自动分级稀有度边框：铜纹普通（`< ¥100`）、秘蓝稀有（`¥100–499.99`）、紫晶史诗（`¥500–1999.99`）、鎏金传说（`≥ ¥2000`）。
   - 8 款纯 `Canvas` 矢量纹章、分段蓄能槽、3D 翻卡 + 放射光芒/粒子星火 + 流光扫面破封结算页、自适应列数藏品卡册与自律战绩榜。

---

## 2. 技术架构与性能红线

| 维度 | 选型 / 约束 |
| :--- | :--- |
| 构建工具链 | Gradle `9.4.1` · AGP `9.2.1`（内置 Kotlin `2.2.10`）· KSP `2.3.4` · JDK 21 |
| UI 与状态 | Jetpack Compose BOM `2026.12.00` · Material 3 · 单 Activity + UDF (`ViewModel` + `StateFlow`) + 手写轻量状态路由 |
| 数据存储 | Room `2.8.5` (SQLite · Schema v4 含 `MIGRATION_1_2` / `MIGRATION_2_3` / `MIGRATION_3_4`) · 4 张表（`wish_item`、`saving_record`、`discipline_habit`、`discipline_ledger`）· 金额统一 `Long` 整数分 · SQL `SUM` 实时聚合 |
| 备份编解码 | Android 内置 `org.json` + `java.util.Base64`（零第三方序列化依赖），Schema v1（向后兼容且支持自定义圆形图标、`poolRecords` 奖池记录与 `disciplineHabits`/`disciplineLedger` 自律数据导出恢复） |
| 图标与图片 | 系统 Photo Picker（免存储权限）+ `ImageDecoder` 下采样 + 自研圆形选区裁切存 `256×256` WebP + 内存 `LruCache`（零 Glide/Coil） |
| 依赖克制 | 不引入 Hilt / Retrofit / OkHttp / Glide / Lottie / Navigation-Compose |
| 构建优化 | Release 开启 R8 Full Mode + 资源压缩（目标体积 `≤ 5 MB`，实测 `3.01 MB`） |
| Android 17 适配 | 全程 Edge-to-Edge、不锁竖屏、自适应窗口列宽（`GridCells.Adaptive`）、零敏感权限 |

---

## 3. 阶段进度（Milestones）

- [x] **M0 · 需求收敛与方案设计**（2026-12-22）
  - 明确 4 项核心取舍：仅 Android 17、JSON 防丢备份、无预设分精度年月日闭环、卡片游戏风格。
- [x] **M1 · 工具链与工程初始化**（2026-12-22）
  - 安装 `platforms;android-37.0`、`platforms;android-37.1`、`build-tools;37.0.0`，搭建 Gradle 9.4.1 + AGP 9.2.1 项目骨架并配置国内镜像加速。
- [x] **M2 · 数据层与领域工具**（2026-12-22）
  - 完成 `MoneyUtils`、`DateUtils`、`ShareParser`、`CardRarity`、`CardEmblem`、Room 实体/DAO/仓库与 `BackupCodec`。
- [x] **M3 · 卡片游戏 UI 与交互闭环**（2026-12-22）
  - 完成悬赏牌桌（`DeckHomeScreen`）、心愿详情与流水（`WishDetailScreen`）、破封结算奖励（`SettlementScreen`）、藏品卡册与排行（`CollectionBinderScreen`）、建卡/记账抽屉及备份弹窗。
- [x] **M4 · 单元测试与 Release 打包**（2026-12-22）
  - 单元测试 **10 / 10 通过**（`MoneyUtilsTest`、`DateUtilsTest`、`BackupCodecTest`、`ShareParserTest`）。
  - Release APK 实测 **2.78 MB**（`aapt2` 验证 `minSdk=37`, `targetSdk=37`，无 `INTERNET` 与存储权限）。
- [x] **M5 · Android 17 模拟器端到端实跑**（2026-12-22）
  - 创建并启动 `GoodsCollecting_API37`（`SDK=37 / Release=17`），实测建卡 → 两次分精度蓄能（`¥20.50 + ¥35.00`）→ 满额鎏金态 → 3D 翻卡结算奖励 → 藏品卡册与战绩榜 → 备份弹窗，全程零崩溃。
- [x] **M6 · 版本控制与 Agent 约束接入**（2026-12-22）
  - 初始化 Git 仓库（`main` 分支），建立 `progress.md` 进度追踪与根目录 `AGENTS.md` 硬约束规则。
- [x] **M7 · 真机初轮验收与交互打磨（`v1.0.1` ~ `v1.2.1`）**（2026-12-22）
  - 完成 Android 17 真机安装与交互反馈迭代：暗黑描金 Snackbar、消除编译期警告、收回一级卡片删除按钮、心愿卡圆形自定义图片裁切上传、本机电商/浏览器白名单选择面板及匹配平台鎏金推荐横卡。
- [x] **M8 · 心愿变更转移、自律奖池与自律行为奖励（`v1.3.0` ~ `v1.5.2`）**（2026-12-22）
  - 完成废弃心愿卡蓄能原子迁移（溢出自动入奖池）、删除蓄能中心愿卡强制保底转入奖池、同级「奖池」大类、自定义自律行为打卡 + 自律值 1:1 兑换奖池奖金及三段式 UI 精修（Room `MIGRATION_2_3` + `MIGRATION_3_4` + JSON 全量备份兼容）。
- [x] **M9 · v1.0.0 正式归档文档体系沉淀**（2026-12-22）
  - 扫描全量代码库并生成归档 `README.md`、`docs/PRD.md`、`docs/ARCHITECTURE.md` 与 `docs/CHANGELOG.md`（沉淀 1.0 基线功能、Room v4 架构契约、环境变量与构建命令、正式发版日志与技术债清单）。
- [ ] **M10 · `v1.0.0` 真机终轮验收与后续演进**
  - 完成下方待验收项并按需推进 2.0 规划。

---

## 4. 已知瑕疵与待办 Backlog（已收束）

### 待验收（优先）
- [ ] **`v1.3.0` ~ `v1.5.0` 新链路实机走查**：覆盖安装验证 Room `v2/v3 → v4` 无损迁移、删除带蓄能心愿卡自动转入奖池、自定义自律行为增删改查与打卡、自律值 1:1 兑换入奖池、奖池调拨至心愿卡。
- [ ] **导出/导入备份真机闭环验证**：导出含自定义圆形图标 + 奖池流水（`poolRecords`）+ 自律行为与流水（`disciplineHabits` / `disciplineLedger`）的 `.json` 文件 → 卸载重装 → 覆盖/合并恢复验证。

### 按需后续（低优先级，不阻塞自用）
- [ ] **正式 Release 签名配置**：当前 `release` 沿用 `debug` 签名方便个人直装；仅对外分发或上架前需切换独立 Keystore。
- [ ] **开发/测试环境便利项**：按需决定是否创建桌面/开始菜单「一键启动 Android 17 模拟器」快捷方式，或通过 `winget install Google.AndroidStudio` 安装 Android Studio（当前本机仅装独立 Android SDK，常用命令已沉淀至桌面 `GoodsCollecting_安卓模拟器常用命令.txt`）。

### 已完成清理
- [x] **Snackbar 视觉统一**（2026-12-22）：已替换为暗黑描金样式 `CardGameSnackbarHost`，覆盖牌桌、奖池、卡册、详情页与结算页。
- [x] **消除编译期 Minor 警告**（2026-12-22）：完成 Material 3 1.5 的 `rememberBottomSheetState` / `rememberSliderState` 迁移与 `android.suppressUnsupportedCompileSdk=37.1`，Debug/Release 编译零警告。

---

## 5. 变更日志（Changelog）

### `docs/v1.0.0` — 2026-12-22
- **docs**：逆向扫描全量代码库，归档 v1.0.0 四份核心工程文档：`docs/PRD.md`（功能基线与 8 条业务规则不变量）、`docs/ARCHITECTURE.md`（技术栈、目录结构、Room v4 ER 图与事务契约）、`README.md`（安装、环境变量与本地/发布命令）、`docs/CHANGELOG.md`（v1.0.0 正式发版日志与 P1~P3 遗留技术债）。

### `v1.5.2` — 2026-12-22
- **fix(ui)**：精简自律奖池主卡文案与字号统一（`PrizePoolScreen`）：
  - 移除自律值行内重复的「1:1 可兑 ¥X.XX」，仅保留右侧「1:1 兑换奖金」按钮与自律行为副标题中的兑换说明；
  - 移除主卡内多余说明句，仅保留「删除心愿卡与转移溢出的蓄能会自动汇入奖池」，并统一为与页面其余说明文字一致的 `labelSmall` 字体字号。
- 验证基线：33 项 JVM 单元测试通过；零编译警告；Release APK **3.01 MB**；Android 17 模拟器截屏实测通过。

### `v1.5.1` — 2026-12-22
- **fix(ui)**：重构奖池页（`PrizePoolScreen`）三段式视觉层级与文案精简，并在 Android 17 模拟器截屏实测验收：
  - **自律奖池主卡**：移除右上角「X 笔奖金」徽章，标题精简为「自律奖池」，与粗体等宽金额居中对称排版；
  - **三区块视觉隔离**：将「自律行为」（原「自定义自律行为」）封装为独立紫韵边框面板（内置紫条标识、数量徽章、内部分割线与深色内嵌行为行，并精简未打卡副文案消除截断）；下方增加「收支明细」横向分割线与顶部留白，与「奖池流水（原奖池奖金流水） / 自律值记录」清晰分层；
  - **消除悬浮按钮遮挡**：移除奖池页与主卡「+ 克制记一笔」重复且遮挡「自律值记录」标签与首条流水金额的右下角悬浮 FAB。
- 验证基线：33 项 JVM 单元测试通过；零编译警告；Release APK **3.01 MB**；Android 17 模拟器（`GoodsCollecting_API37`）热更安装与截屏实测通过。

### `v1.5.0` — 2026-12-22
- **feat**：确立「克制省钱 + 自律行为奖励」双引擎核心设定，并完成两项功能迭代：
  - **删卡蓄能自动保底入奖池**：删除蓄能中的心愿卡（`STATUS_ACTIVE`）时，即使选择直接删除，系统也通过 Room `@Transaction`（`deleteActiveWishPreservingSavingsToPool`）原子将名下全部蓄能记录转入奖池（`wish_id = NULL`）供自由分配，绝不误删已攒成果；详情页删卡确认框同步更新文案为「删除并入奖池 / 转到其他卡」；已收编藏品卡删除仍按归档移除处理，避免重复套现。
  - **自律奖池自定义自律行为 & 1:1 兑换奖金**（`DisciplineRules` + `DisciplineSheets` + `PrizePoolScreen` + Room `MIGRATION_3_4`）：
    - 支持在奖池页自由创建、编辑、移除自定义自律行为及单次奖励自律值（如「健身」+10 点/次、「每天学习2小时视频剪辑」+10 点/次）；移除行为时通过 `ON DELETE SET NULL` 完整保留历史自律值与流水；
    - 支持按年月日（`YYYY-MM-DD`，选填备注）打卡累积自律值，实时统计各行为打卡次数与累计获得点数；
    - 支持随时将可用自律值 **1:1 兑换为奖池奖金**（`1 点 = ¥1.00 = 100 分`，纯 `Long` 整数运算 + `@Transaction` 原子扣减自律值并写入奖池「自律奖励兑换」入账流水），兑换后即可像克制省下的钱一样自由转入任意心愿卡；
    - 奖池底部支持「奖池奖金流水 / 自律值记录」双账本切换；已兑换消耗掉的打卡记录禁止直接撤销，防止自律值出现负余额；
    - `BackupCodec` 新增可选 `disciplineHabits` 与 `disciplineLedger` 字段导出/校验/恢复（拒收总余额为负的篡改文件），完全向后兼容旧版 JSON 备份。
- 验证基线：33 项 JVM 单元测试通过（新增 `DisciplineRulesTest` 5 项、`BackupCodecTest` 扩至 4 项）；零编译警告；零新增权限；Release APK **3.01 MB**。

### `v1.4.0` — 2026-12-22
- **feat**：新增与「悬赏牌桌」「藏品卡册」同级的第三大类——**奖池（Prize Pool）**（`PrizePoolScreen` + `PoolTransferSheet` + `TransferPlanner.planAllocation` + Room `MIGRATION_2_3`）：
  - **转移溢出自动入奖池**：在「心愿卡 → 心愿卡（或当场新建心愿卡）」转移时，若转移金额超出目标卡剩余所需金额，按时间顺序（最旧优先）填满目标卡并自动精确拆分边界记录，多余部分分毫不差地落入奖池（`wish_id = NULL`），界面实时预览目标入账额与入奖池溢出额；
  - **奖池独立「记一笔」**：无目标心愿卡时可直接在奖池界面记下克制金额（精确到分）、来源与年月日，形成独立奖池流水，支持单条撤销并实时计入全局累计省钱总额与自律战绩榜；
  - **奖池调拨至心愿卡**：支持从奖池按「按记录勾选」或「指定金额（精确到分，FIFO 自动拆账）」转入任意蓄能中心愿卡或当场铸造新心愿卡，超出目标所需的部分自动留存奖池；
  - **平滑迁移与备份兼容**：Room 升级至 Schema v3（`MIGRATION_2_3` 重建 `saving_record` 允许 `wish_id IS NULL` 且保留全部既有数据）；`BackupCodec` 新增可选 `poolRecords` 字段导出/恢复奖池独立流水，完全向后兼容旧版 JSON 备份。
- 验证基线：27 项 JVM 单元测试通过（`TransferPlannerTest` 扩至 7 项、`BackupCodecTest` 扩至 3 项）；零编译警告；零新增权限；Release APK **2.95 MB**。

### `v1.3.0` — 2026-12-22
- **feat**：新增「放弃/更换藏品时的蓄能金额与记录转移」功能（`TransferPlanner` + `TransferSavingsSheet` + Room `@Transaction` 原子迁移）：
  - **两处直观入口**：进行中心愿卡详情页新增「换心愿了？转移已攒金额与记录到其他藏品」按钮；在删除带有蓄能记录的心愿卡二次确认弹窗中新增「先转移蓄能」保护入口，避免误删已省成果；
  - **两种承接方式**：可一键转入牌桌上其他蓄能中心愿卡（实时预览转入后金额、进度百分比与是否满额可破封），也可直接选择「铸造新心愿卡并直接承接」一步完成建卡与迁移；
  - **全量或按条迁移**：默认全量转出并勾选「转出后移除原心愿卡」（同时清理孤立自定义图片），支持展开「按条筛选」仅转移部分记录（未全量转出时强制禁用原卡删除，杜绝误删未迁移流水）；
  - **账本与统计无损守恒**：通过 SQL `UPDATE saving_record SET wish_id = :toWishId` 原样保留分精度金额、原始来源与年月日日期，不破坏全局总省钱额与自律战绩榜统计，转移完成后自动跳转至承接目标卡详情页并弹出暗金反馈条。
- 验证基线：23 项 JVM 单元测试通过（新增 `TransferPlannerTest` 4 项）；零编译警告；零新增权限；Release APK **2.90 MB**。

### `v1.2.1` — 2026-12-22
- **fix**：收敛本机应用选择面板候选列表（`LinkRouter` + `AndroidManifest` `CATEGORY_APP_BROWSER` 查询），仅保留电商平台与真正浏览器，过滤 WPS、今日头条、微博、网易云音乐等抢注 `https://` 的非电商应用。
- **fix**：重构 `OpenLinkChooserSheet` 视觉层级，将链接匹配的平台提拔为顶部独立鎏金渐变推荐横卡（实心金标「★ 已匹配当前链接」+ 实心金色「立即打开」按钮），其余非匹配电商与浏览器统一去金边为沉静灰黑方块，一眼区分主次。
- 验证基线：19 项 JVM 单元测试通过（新增包名过滤单测）；零编译警告；零新增权限；Release APK **2.85 MB**。

### `v1.2.0` — 2026-12-22
- **feat**：升级商品原链打开方式（`LinkRouter` + `OpenLinkChooserSheet` + `AndroidManifest` `<queries>` 声明，零额外权限）：
  - 点击详情页「前往商品原链接」或结算页「传送原链接去下单」不再直跳默认 Chrome，改为弹出卡牌风格本机应用选择面板；
  - 已安装的国内主流电商平台自动置顶前列（固定优先序：**淘宝 → 京东 → 拼多多 → 抖音**，若 URL 域名命中某平台则该平台自动置顶第一位并标记「匹配平台」），其后依次列出其他可处理该链接的本机应用与浏览器；
  - 优先电商平台采用三段式唤起：**平台原生 Deep Link（`taobao://`、`openapp.jdmobile://`、`pinduoduo://`）→ 定向包名 `ACTION_VIEW` → 自动复制链接并打开对应 App（支持短链/口令直达）**；
  - 底部提供「复制原链接」与「更多系统应用」（系统原生 `Intent.createChooser`）兜底，并在结算页同步补齐暗黑描金 Snackbar 提示宿主。
- 验证基线：18 项 JVM 单元测试通过（新增 `LinkRouterTest` 4 项）；零编译警告；`aapt2` 验证零新增权限；Release APK **2.85 MB**。

### `v1.1.0` — 2026-12-22
- **feat**：心愿卡创建/编辑界面（`WishEditorSheet`）新增**自定义圆形图片上传与裁切**（`CircularImageCropDialog` + `CardIconStorage` + `CropMath`）：
  - 通过 Android 17 系统 Photo Picker 选图（零存储权限）；
  - 按默认分类图标的圆形选区支持双指/滑块缩放与拖动平移，确认裁切后以 `256×256` WebP 存入应用私有目录并替换全界面（牌桌、详情、结算页、藏品卡册）的默认分类纹章；
  - 支持随时点击「恢复默认」或重选下方分类纹章切回默认矢量图标，并自动清理未保存/已替换的孤立图片文件；
  - Room 升级至 Schema v2（`MIGRATION_1_2` 平滑迁移无损保留既有数据），JSON 备份支持内嵌 Base64 自定义图标导出与还原（兼容旧备份）。
- **refactor**：收回一级页面（悬赏牌桌与藏品卡册）卡片表面的删除按钮，删除入口统一保留在点击卡片进入详情页后的右上角（带二次确认弹窗），保持牌桌整洁防误触。
- 验证基线：14 项 JVM 单元测试通过（含 `CropMathTest` 与带图标的 `BackupCodecTest`）；零编译警告；Release APK **2.84 MB**；Android 17 模拟器（`GoodsCollecting_API37`）完成 DB 迁移、Photo Picker 选图、圆形裁切替换、详情与牌桌渲染实测。

### `v1.0.1` — 2026-12-22
- **feat**：悬赏牌桌心愿卡（`ActiveCollectibleCard`）与藏品卡册网格卡（`BinderCollectibleCard`）右上角均新增直接删除按钮，点击弹出二次确认框后级联删除并展示提示。
- **fix**：统一 Snackbar 为暗黑描金卡牌游戏风格（`CardGameSnackbarHost`），并补齐详情页 `WishDetailScreen` 的提示条宿主。
- **chore**：迁移 `rememberModalBottomSheetState` 至 `rememberBottomSheetState`，消除 Material3 弃用警告与 AGP `compileSdk 37.1` 提示。
- 验证基线：10 项 JVM 单元测试通过；零编译警告；Release APK 维持 2.78 MB；Android 17 模拟器（`GoodsCollecting_API37`）实跑验证建卡提示、牌桌/卡册删除按钮与二次确认删除全流程。

### `v1.0.0-mvp` — 2026-12-22
- 初始化完整 Android 17 专用版 **GoodsCollecting**。
- 交付核心闭环：铸造心愿卡、分精度年月日蓄能记账、流水撤销、3D 翻卡破封结算奖励、藏品卡册与 Top 省钱来源统计、SAF 本地 JSON 导出/合并/覆盖恢复、系统分享接链。
- 验证基线：10 项 JVM 单元测试通过；Release APK 体积 2.78 MB；Android 17 模拟器端到端实跑通过。
