# AGENTS.md

## 项目概况

- 项目路径：`/Users/cola99year/Documents/Codex/app2`
- 这是一个 Android 单模块应用。
- 构建方式：Gradle Kotlin DSL。
- 主要技术栈：Kotlin、Jetpack Compose、AndroidX Navigation。
- 应用包名 / namespace：`com.codex.musicprototype`
- SDK 配置：`minSdk 26`、`targetSdk 34`、`compileSdk 34`
- 这是一个音乐原型应用，当前功能围绕搜索、我的、设置、歌单详情、播放器等页面展开。

## 关键项目路径

- 仓库根目录：`/Users/cola99year/Documents/Codex/app2`
- Android 模块：`/Users/cola99year/Documents/Codex/app2/app`
- Java/Kotlin 主代码目录：`/Users/cola99year/Documents/Codex/app2/app/src/main/java/com/codex/musicprototype`
- UI 页面目录：`/Users/cola99year/Documents/Codex/app2/app/src/main/java/com/codex/musicprototype/ui/screens`
- UI 组件目录：`/Users/cola99year/Documents/Codex/app2/app/src/main/java/com/codex/musicprototype/ui/components`
- 主题目录：`/Users/cola99year/Documents/Codex/app2/app/src/main/java/com/codex/musicprototype/ui/theme`
- 数据模型目录：`/Users/cola99year/Documents/Codex/app2/app/src/main/java/com/codex/musicprototype/model`
- 导航相关：`/Users/cola99year/Documents/Codex/app2/app/src/main/java/com/codex/musicprototype/navigation`
- Android 清单：`/Users/cola99year/Documents/Codex/app2/app/src/main/AndroidManifest.xml`
- 原型与参考资料：`/Users/cola99year/Documents/Codex/app2/prototype`

## 常见文件参考

- 应用入口：`/Users/cola99year/Documents/Codex/app2/app/src/main/java/com/codex/musicprototype/MainActivity.kt`
- 主要 Compose 应用容器：`/Users/cola99year/Documents/Codex/app2/app/src/main/java/com/codex/musicprototype/ui/MusicApp.kt`
- 导航定义：`/Users/cola99year/Documents/Codex/app2/app/src/main/java/com/codex/musicprototype/navigation/AppNavigation.kt`
- 播放控制相关：`/Users/cola99year/Documents/Codex/app2/app/src/main/java/com/codex/musicprototype/PlaybackControlBridge.kt`
- 播放服务相关：`/Users/cola99year/Documents/Codex/app2/app/src/main/java/com/codex/musicprototype/PlaybackControlService.kt`
- B 站集成相关：`/Users/cola99year/Documents/Codex/app2/app/src/main/java/com/codex/musicprototype/BiliIntegration.kt`
- 封面缓存相关：`/Users/cola99year/Documents/Codex/app2/app/src/main/java/com/codex/musicprototype/ArtworkCache.kt`
- 调色板相关：`/Users/cola99year/Documents/Codex/app2/app/src/main/java/com/codex/musicprototype/ArtworkPalette.kt`

## 协作偏好

- 默认使用中文沟通。
- 回答尽量简洁，优先给出结论和下一步。
- 优先做最小必要修改，不顺手重构无关代码。
- 涉及本项目的常规编译、构建、打包与本地验证，可直接执行，无需额外征求同意。
- 不要先全仓扫描；优先阅读用户点名的文件和与任务直接相关的路径。
- 不要修改无关文件、命名、结构或 UI 风格，除非用户明确要求。
- 如果任务范围不明确，先缩小到直接相关文件，再决定是否继续扩展。
- 如果存在多种实现路径，优先选择对现有结构侵入最小的方案。

## 工作方式

- 先根据用户目标定位相关目录和文件，再阅读必要上下文。
- 只有在完成任务确实需要时，才扩大搜索范围。
- 修改代码时保持现有代码风格一致。
- 优先修复根因，避免只做表面补丁。
- 如果发现与当前任务无关的问题，可以提醒用户，但不要顺手修复。

## Android / Compose 代码规范

### 总体原则

- 优先保证可读性、一致性、可维护性，不追求炫技式写法。
- 优先最小必要实现，避免过度设计、过早抽象和无意义封装。
- 新增或修改代码时，优先遵循现有项目风格；如果现有写法不一致，选择更清晰、更稳定的方案。
- 代码修改以解决当前问题为目标，不顺手改动无关结构。

### 命名规范

- 类、对象、枚举、Composable、数据类使用清晰完整的英文命名，避免含糊缩写。
- 变量、函数名应直接表达用途，避免使用单字母命名，循环下标等极小作用域除外。
- 布尔值优先使用 `is`、`has`、`can`、`should` 等前缀，保证语义直观。
- 常量使用明确可读的名字，避免 magic number 和 magic string 散落在业务代码中。

### 结构与职责

- 单个类、文件、函数保持单一职责；当一个文件承担过多职责时，应优先在相关范围内拆分。
- `Activity`、导航层、Composable 主要负责界面装配和事件分发，不承载过重业务逻辑。
- 数据模型、UI 状态、播放控制、缓存、集成能力等职责尽量分离。
- 公共逻辑优先抽到合适的辅助函数或独立组件，但避免为复用而复用。

### Kotlin 编码要求

- 默认优先不可变对象，能用 `val` 就不用 `var`。
- 空值处理要显式、稳妥，避免滥用 `!!`。
- 函数保持短小，入参和返回值语义明确；过长函数应按逻辑片段拆分。
- 控制流优先清晰直接，避免过深嵌套和难以追踪的链式逻辑。
- 注释仅在代码意图不够直观时补充“为什么”，不要写解释表面行为的噪音注释。

### Compose 规范

- 状态优先提升，尽量保持单向数据流，减少子组件私自持有关键业务状态。
- `Composable` 以渲染和交互为主，复杂逻辑应抽离到上层状态或辅助函数。
- 谨慎使用 `remember`、`LaunchedEffect`、`DisposableEffect` 等 API，键值必须与生命周期意图一致。
- 避免在组合过程中做重计算、阻塞操作或不必要的对象重复创建。
- UI 参数保持语义化，事件回调命名统一使用 `onXxx` 形式。
- 复用型 UI 片段优先抽成组件；只在单一页面使用且不增加理解成本时可保留在本地。

### 状态与数据处理

- UI 状态应覆盖常见分支，如 loading、empty、error、success，避免靠零散布尔值临时拼接语义。
- 状态字段命名应可直接反映界面行为和业务含义。
- 序列化、反序列化、缓存恢复等逻辑优先保证容错性，异常输入不能轻易导致崩溃。
- 涉及播放、列表、导航恢复等状态时，优先保证行为稳定和边界清晰。

### Android 平台要求

- 尊重生命周期，避免内存泄漏、重复注册、失效回调和上下文滥用。
- 不在主线程执行明显耗时任务。
- 权限、通知、服务、媒体播放等平台能力的改动要优先考虑系统版本差异。
- 字符串、颜色、尺寸等资源优先遵循 Android/Compose 现有资源与主题体系，避免无意义硬编码；但若项目当前就以内联常量为主，应只在相关范围内谨慎调整，避免无关重构。

### 错误处理与调试

- 不能静默吞掉关键异常；至少保证失败路径可感知、可定位。
- 对外部输入、网络结果、JSON 解析、可空数据恢复等场景进行防御性处理。
- 调试信息和日志应服务于排障，避免引入噪音或暴露敏感信息。

### 变更边界

- 默认只修改与当前任务直接相关的文件。
- 若必须跨文件调整，应优先选择影响面最小的方案，并保持调用关系清晰。
- 未经用户明确要求，不主动做大规模重命名、目录迁移、架构重构或视觉重设计。

## 屎山代码治理规范

### 治理原则

- 不做无边界的一次性大重写，优先渐进式治理和局部改善。
- 治理代码时优先保证行为不变、风险可控，再追求结构优化。
- 每次修改屎山代码时，默认至少顺手做一项最小治理，避免继续叠补丁。
- 新增代码不得复制旧的坏模式，坏味道只能减少，不能继续扩大。

### 高优先问题识别

- 单文件超过 `800` 行时，新增功能或复杂修改应优先评估拆分。
- 单文件超过 `1200` 行时，视为高优先治理对象。
- 单函数超过 `80` 行时，修改时应优先评估拆分。
- 单函数超过 `120` 行时，原则上应拆分职责，除非存在明确理由且当前任务不允许扩展风险。
- 一个函数同时承担 UI 渲染、状态管理、数据转换、导航控制、IO 或平台副作用时，视为明显坏味道。
- 同类逻辑复制粘贴出现 `3` 次及以上时，应优先提炼为公共函数、组件或辅助结构。

### 渐进式治理要求

- 修改屎山文件时，优先在本次改动附近做局部清理，不扩大到无关区域。
- 优先减少嵌套层级、重复逻辑、临时布尔状态和难以追踪的副作用。
- 优先按职责拆分，而不是按代码块长度机械切分。
- 优先把副作用、状态拼装、纯数据转换、UI 渲染分别收敛到更合适的位置。
- 临时修 bug 时，不要继续堆叠 `if/else`、复制分支或增加更多隐式状态。

### Android / Compose 场景下的治理重点

- 页面文件过大时，优先拆成路由层、状态层、页面内容层和可复用子组件。
- `Composable` 中的复杂业务判断、序列化逻辑、播放器控制、导航拼装等应优先上移或抽离。
- `remember`、`LaunchedEffect`、`DisposableEffect` 等副作用使用过多且相互缠绕时，优先梳理状态来源与生命周期边界。
- 不要让单一页面同时承载播放状态、列表状态、弹窗状态、导航状态和缓存恢复逻辑而不做分层。
- 对可复用的 UI 片段提炼组件，对纯逻辑提炼普通 Kotlin 函数，对平台能力调用收敛到专门位置。

### 治理边界与提交策略

- 治理以当前任务直接相关范围为主，不因为“代码很臭”就顺手做整页重构。
- 高风险文件优先拆最痛的点，不要求一次性达到完美结构。
- 尽量避免把“修需求”“修 bug”“大重构”混在同一次改动中。
- 如果发现明显需要专项治理但超出当前任务范围，应在结果中提醒用户，而不是擅自全面展开。

### 验证原则

- 有条件时优先做与改动直接相关的最小验证，再考虑更大范围验证。
- 如果无法完成验证，需要明确说明未验证的部分和潜在风险。
- 不为了“看起来完整”去修复当前任务之外的测试或构建问题，但可以在结果中提醒用户。

## 常用命令

- 构建调试包：`./gradlew :app:assembleDebug`
- 运行单元测试：`./gradlew test`
- 运行 Android 测试：`./gradlew connectedAndroidTest`

## 使用提醒

- 这个文件用于提供长期稳定的项目背景和协作规则。
- 具体某次任务要改什么、只看哪些文件、是否先讨论再动手，仍然以用户当次消息为准。
