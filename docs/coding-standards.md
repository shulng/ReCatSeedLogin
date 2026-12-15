# 编码规范

本文是 CatSeedLogin 的工程约定。目标是让代码边界清晰、依赖显式、配置只有一个事实来源，避免重构后再次退化为静态工具类和复制粘贴。

## 1. 分层与依赖

- `common` 是纯 Java 模块，禁止出现 `org.bukkit`、`net.md_5.bungee`、`com.velocitypowered` 等平台类型。需要平台能力时，在 `common` 定义接口，在平台模块实现。
- `bukkit`、`bungee`、`velocity` 只依赖 `common`，三个平台模块之间不得互相依赖。
- 依赖方向固定为：组合根 → 模块/监听器/命令 → 业务服务 → 仓储接口 → JDBC 实现。下层不得反向引用上层。
- 组合根（Bukkit 的 `CatSeedLoginBootstrap`，`CatSeedLogin` 只保留生命周期委托；Bungee/Velocity 的 `PluginMain`）是唯一创建并连接对象的地方。不要在业务类中调用 `getInstance()`、静态单例或自行 `new` 协作者。
- 构造函数显式列出依赖；可选依赖用重载构造函数或参数对象表达，禁止在字段初始化时隐式创建另一层服务。
- 调度、加密和消息解析实例由组合根通过构造器注入。Bukkit 平台静态调用集中在适配器及服务注册入口。

## 2. 配置

- 所有配置项必须在 `common/config/ConfigKeys` 注册为 `ConfigKey<T>`，路径引用 `ConfigConstants.Path`，默认值引用 `ConfigConstants.DEFAULT_*` 或就地声明。
- 读取配置使用 `configManager.get(ConfigKey)`，写入使用 `set(ConfigKey, value)`（立即落盘）或 `setRaw(ConfigKey, value)`（批量修改后统一保存）。
- 禁止在业务代码中硬编码 YAML 路径字符串；新增配置项时同步更新 `common/src/main/resources/config.yml` 并补测试。
- `BaseConfigManager` 只保留 `ConfigKey` 类型的 `get` / `set` / `setRaw`；legacy 具名 getter 已删除，不得再新增。
- Bukkit 的 `Settings` 是只读运行时视图，内部持不可变 `SettingsSnapshot`，`reload()` 原子切换。禁止添加 setter 或可变镜像字段。写配置走 `configManager.set(ConfigKey, value)` 后再 `settings.reload()`。
- Bungee 与 Velocity 使用 `common.proxy.ProxyConfigManager` 发布 `ProxyConfiguration`。配置加载时编译命令白名单，门禁、状态命令和 Socket 客户端按需取快照。
- Bukkit 配置的消费方只声明自己用到的只读接口（`LoginPolicySettings`、`TwoFactorSettings`、`EmailSettings`、`ProxySettings`、`DatabaseSettings`），不得把整个 `Settings` 作为构造参数或字段类型；`Settings` 作为实现只在组合根传入。
- 配置模板头部版本号必须与 `gradle.properties` 的 `releaseVersion` 保持一致，发版时一并检查。

## 3. 服务与平台边界

- 业务服务只依赖接口和值对象，不直接调用 `Bukkit.getServer()`、`Bukkit.getPlayerExact()` 等静态入口；需要在线玩家、消息、踢出、传送等能力时，通过平台抽象接口注入。
- Bukkit 平台静态入口统一经 `bukkit.platform` 四个窄端口（`PlayerDirectory`、`EventPublisher`、`WorldGateway`、`FloodgateGateway`）与 `player.PlayerLookupGateway` 注入，唯一实现为组合根创建的 `BukkitPlatformAdapter`。除该适配器、`CatSeedLoginBootstrap` 的 ServicesManager 注册/注销与对外 `CatSeedLoginAPI` 外，业务代码不得直接出现 `Bukkit.get*()`、`getServer()`、`getPluginManager()`。
- 玩家命令、管理玩家命令、管理重载与白名单命令、两步验证命令的用例逻辑放在 `bukkit` 的 `application.*ApplicationService`；命令只保留参数、权限与 `CommandSender` 适配。`ApplicationService` 通过构造注入的 Port 接口访问平台与领域服务，不得 import `org.bukkit`（`BukkitApplicationGateway` / `TwoFactorApplicationPortAdapter` / `BukkitApplicationPlayer` 是 application 层的平台适配边界）。
- `ApplicationService.Port` 的共享能力统一声明在 `application` 的窄能力接口（`AccountCachePort`、`TaskDispatchPort`、`PostLoginEffectPort`、`LoginStatePort`、`OnlinePlayerPort`）中，由各 Port 继承组合，不重复声明同名方法；消息值对象统一 `common.model.MessageLine`，管理命令消息出口统一 `application.MessageSink`。
- 登录旁路判定使用 `player.PlayerSnapshot` 与 `PlayerLookupGateway`。`BukkitPlatformAdapter.snapshotOf` 和 `addressOf` 负责读取 Bukkit 玩家数据，按名字判定时每次最多查询一次在线玩家。
- `LoginSessions` 维护会话状态，`BukkitLoginCompletion` 处理需要原始 Bukkit 玩家对象的登录完成动作。登录与注册共用 `PlayerIpHistory` 异步记录连接地址。
- 管理配置子命令的布尔开关与数值设置采用共享描述表驱动，不重复手写解析/设置样板；命令名、校验与文案必须保持与描述表一致。
- 邮箱验证码的有效期与异步发送模板统一使用 `application.EmailCodeDelivery`，不在各用例重复定义时长或发送顺序。
- 数据库访问统一走 `DatabaseManager.withConnection(ConnectionWork)`：回调在 `DatabaseManager` 的连接锁内执行，不得保存 `Connection` 或嵌套调用；抛出 `SQLException` / `RuntimeException` 时当前连接会被关闭。禁止恢复 `ConnectionProvider` 或裸 `get()` 连接访问。
- Bukkit 调度统一使用 `PluginScheduler` 接口（Paper 实现为 `PaperPluginScheduler`），业务类不得依赖 `CatScheduler` 静态方法。
- 加密密钥使用 `SecretCodec` 实例，由组合根创建并注入；禁止恢复 `SecretCodec.init` 之类的静态入口。
- 代理端共享流程放在 `common/proxy`：`ProxyLoginGate` 负责登录门禁，平台监听器只做事件类型转换；聊天命令拦截、服务器切换、keep-alive、断开清理不得在 Bungee 与 Velocity 各写一份。
- 代理服务器切换的监听器读取目标服务器，并用门禁提供的登录服务器名查找和设置平台事件目标。门禁统一处理后端确认与登录服务器缺失。平台适配器提供连接前会话刷新策略。
- `ProxyLoginGate` 通过 `ProxyCommunication` 确认后端会话。两个代理入口组装 `SocketProxyCommunication` 客户端，Bukkit 通信服务负责处理请求。
- 平台适配器只负责：类型转换、调用共享核心、把结果转成平台 API 调用。适配器内不写业务判断链。
- `PlayerAccessPolicy` 由组合根创建并注入 `LoginSessions`；登录旁路判断统一走 `LoginSessions` 的 `isBedrockLoginBypass`、`isLoopbackLoginBypass`、`isLoginWithSameIpBypass`、`isFloodgatePlayer` 入口，不暴露 `accessPolicy()`。
- 登录前交互限制的判定集中在 `player.LoginRestrictionPolicy`（纯 Java，无 `org.bukkit` 依赖）：监听器只取事件参数并执行取消/传送；`shouldCancelInventory` 保留物品栏事件只看登录态的历史判据，不得与其它判据混用。

## 4. 模块生命周期

- Bukkit 功能按 `BukkitModule` 组织，`enable()` 申请资源，`disable()` 必须可重复调用且不抛异常。
- 模块启动失败时由 `BukkitModuleManager` 逆序回滚；新模块必须保证部分初始化后可以安全关闭。
- `BukkitModuleManager.getAttempts()` 记录每轮 enable 的模块级尝试；回滚时的次生异常用 `addSuppressed` 保留，日志必须带模块名。
- 监听器与命令的注册、注销集中在对应模块，不在业务服务中散落注册逻辑。
- 组合根装配与生命周期编排在 `bootstrap.CatSeedLoginBootstrap`；`CatSeedLogin` 只保留 `onEnable`/`onDisable` 委托。

## 5. 命令与消息

- 命令和监听器只做参数校验、权限判断与转发，业务逻辑放在服务层。
- 面向用户的文本由 `MessageResolver` 按 `MessageKey` 解析，文案和颜色代码写在语言资源中。组合根注入所属配置管理器的 `I18n`，重载更新该实例中的语言资源。新增消息时同时补充 `zh-CN.yml` 与 `en-US.yml`。
- 管理命令统一使用 `catseedlogin.admin` 权限；Bungee 与 Velocity 的子命令集合保持一致（reload/status/list）。

## 6. 测试

- 纯逻辑（配置键、会话注册表、通信签名、命令补全等）必须在 `common/src/test` 下有 JUnit 5 测试。
- 平台侧纯逻辑可在 `bukkit/src/test` 写 JUnit 5 测试（`./gradlew :bukkit:test`）；提交前仍运行 `./gradlew build`。
- 平台相关逻辑优先抽到 `common` 的接口后测试；无法抽离时至少保证编译与启动路径可验证。
- 提交前运行 `./gradlew build`；只改 common 时可先跑 `./gradlew :common:test`。

## 7. Java 与格式

- 目标字节码为 Java 8（`targetJavaVersion=8`），禁止使用 `var`、`record`、`switch` 表达式、文本块等 Java 9+ 语法。
- 使用 UTF-8 源文件；缩进 2 空格，行宽 100 列，遵循 google-java-format。
- 类名使用大驼峰，方法/字段使用小驼峰，常量使用全大写；包名全部小写。
- 注释使用中文，解释“为什么”而不是复述代码；公共 API 用 Javadoc 说明契约与副作用。

## 8. 评审检查清单

- [ ] 新依赖是否指向正确的层，是否出现平台类型泄漏到 `common`？
- [ ] 配置项是否只在 `ConfigKeys` 定义一次，模板与默认值是否同步？
- [ ] 是否新增了静态单例或 `getInstance()` 调用？是否绕过 `platform/*` 端口或 `player.PlayerLookupGateway` 直接调用 Bukkit 静态入口？
- [ ] 监听器/命令是否只做适配，业务逻辑是否在服务层？
- [ ] 用户可见文本是否通过注入的 `MessageResolver` 按 `MessageKey` 解析？
- [ ] 是否补充了对应测试，`./gradlew build` 是否通过？
