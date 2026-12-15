# CatSeedLogin 架构说明

本文描述重构后的分层、依赖规则和扩展方式。目标是让每个类只有一个变化理由：配置、会话、数据库、两步验证、命令或平台生命周期分开维护。

## 1. 模块边界

```
CatSeedLogin (root shadowJar)
├── common    纯 Java：领域模型、仓储接口、配置基类、通信协议、代理端共享状态
├── bukkit    Paper 服务端：组合根、业务服务、JDBC 仓储、监听器、命令、模块生命周期
├── bungee    BungeeCord 代理端：登录态同步、代理指令
└── velocity  Velocity 代理端：登录态同步、代理指令
```

- `common` 不依赖 Bukkit、Bungee 或 Velocity。平台相关内容必须留在对应平台模块。
- `bukkit`、`bungee`、`velocity` 只依赖 `common`，彼此之间没有编译依赖。
- 根项目只负责聚合和打包单 JAR；业务代码不得写在根项目。

## 2. Bukkit 依赖方向

```
CatSeedLogin → CatSeedLoginBootstrap（组合根，唯一创建和连接对象的地方）
    ↓
module/*（生命周期：Database、Integration、Listener、Command、Runtime）
    ↓
listener/* / command/*（平台入口，只做参数转换与转发）
    ↓
application/*（命令用例：登录、注册、改密、绑定邮箱、重置密码、管理玩家、两步验证、管理重载与白名单）
    ↓
player / twofactor / email / location / protocol / task（业务服务）
    ↓
repository/*（common 中的接口） → database/Jdbc*Repository → DatabaseConnection
```

`platform/*`（`PlayerDirectory` / `EventPublisher` / `WorldGateway` / `FloodgateGateway`）与 `player.PlayerLookupGateway`（按名查询玩家快照的只读端口）由组合根创建的唯一 `BukkitPlatformAdapter` 实现，通过构造器注入到业务服务与入口。

规则：

1. 下层不知道上层存在。仓储不引用服务，服务不引用命令或监听器。
2. 平台入口只依赖它真正使用的服务，不通过全局 `getInstance()` 取对象。
3. 构造器显式声明依赖。需要默认值时在组合根创建，不在服务内部 new 全局对象。
4. 调度、加密和消息解析分别通过 `PluginScheduler`、`SecretCodec` 和 `MessageResolver` 实例注入。`PaperPluginScheduler` 封装 Folia 兼容细节。`BukkitPlatformAdapter` 负责平台调用，`CatSeedLoginBootstrap` 负责服务注册与注销，`CatSeedLoginAPI` 提供对外查询。
5. `Settings` 是组合根持有的配置实现；消费方按用途声明 `LoginPolicySettings`、`TwoFactorSettings`、`EmailSettings`、`ProxySettings` 或 `DatabaseSettings` 只读接口，不把整个 `Settings` 当作通用依赖。
6. 玩家命令及管理命令负责参数、权限和 `CommandSender` 适配，业务用例放在 `application` 的 `*ApplicationService`。应用服务通过纯 Java 接口与值对象访问协作者，消息由 `MessageResolver` 解析。各应用服务 Port 组合 `AccountCachePort`、`TaskDispatchPort`、`PostLoginEffectPort`、`LoginStatePort`、`OnlinePlayerPort` 等窄能力接口，共享方法只声明一次。
7. Bukkit 平台静态入口（玩家、事件、世界、Floodgate）统一从 `platform/*` 四个窄端口注入；除 `BukkitPlatformAdapter`、组合根的服务注册/注销和对外 `CatSeedLoginAPI` 外，不得直接出现 `Bukkit.get*()` / `getServer()` / `getPluginManager()`。

## 3. 核心服务

| 包 | 职责 |
|---|---|
| `config.ConfigKey` / `config.ConfigKeys` | 类型化配置键与默认值的单一事实源；路径、类型、默认值集中定义。 |
| `config.Settings` | 运行时配置只读视图。`reload()` 原子替换不可变 `SettingsSnapshot`，getter 只读快照；同时实现五个领域只读接口，消费方只依赖自己的接口。写配置走 `ConfigManager.set` + `reload()`。 |
| `config.SettingsSnapshot` | `Settings` 的不可变快照：47 个 final 字段，`reload()` 时整包原子替换。 |
| `config.DatabaseConfig` | 数据库连接参数的不可变快照。 |
| `bootstrap.CatSeedLoginBootstrap` | 组合根装配器：创建 Bukkit 全对象图、按序启停模块并集中处理失败清理；`CatSeedLogin` 只保留生命周期委托。 |
| `platform.PlayerDirectory` / `EventPublisher` / `WorldGateway` / `FloodgateGateway` | Bukkit 平台能力窄端口：在线玩家目录、事件调用与注册、世界读取、Floodgate 兼容；`BukkitPlatformAdapter` 是唯一实现。 |
| `database.DatabaseManager` | 选择 MySQL/SQLite、创建连接、初始化 schema，并暴露三个仓储；`withConnection(ConnectionWork)` 在连接锁内执行回调和连接失效管理。 |
| `database.DatabaseConnection` | 连接生命周期与 JDBC 细节；`MySQL`/`SQLite` 只提供各自实现。 |
| `database.JdbcAccountRepository` | 账号表读写。 |
| `database.JdbcLocationRepository` | 玩家离线位置读写。 |
| `database.JdbcTwoFactorRepository` | TOTP 密钥与恢复码读写。 |
| `player.PlayerCache` | 账号缓存；异步加载、按名刷新，不直接访问静态 SQL。 |
| `application.*ApplicationService` | 命令用例服务（登录、注册、改密、绑定邮箱、重置密码、管理玩家、两步验证、管理重载与白名单）；通过 Port/Gateway 调平台与领域服务，不依赖 `org.bukkit`。 |
| `application.TwoFactorApplicationPortAdapter` | 两步验证用例的 Bukkit Port 适配器：实现 TwoFactor Port 的 28 个方法，独立注入两步验证协作者，不占用其它用例的 Gateway。 |
| `application.*Port` | ApplicationService 的 Port 契约：由五个窄能力接口（`AccountCachePort`、`TaskDispatchPort`、`PostLoginEffectPort`、`LoginStatePort`、`OnlinePlayerPort`）及其嵌套接口组合，共享能力只声明一次。 |
| `application.MessageSink` / `common.model.MessageLine` | 管理命令的纯文本消息出口与两步验证消息共享的纯 Java 值对象（text / copyText / hoverText）。 |
| `application.EmailCodeDelivery` | 绑定邮箱与重置密码共用的验证码投递实例，负责格式化邮件、异步投递和同步回调。 |
| `common.i18n.MessageResolver` | 消息键与格式参数的统一解析接口。各插件从自己的配置管理器取得解析实例，在重载时更新该实例的语言资源。 |
| `player.LoginSessions` | 维护在线会话，优先检查两步验证等待状态，并提供记录退服时刻和查询登录旁路的入口。旁路判定使用纯 Java 的 `PlayerSnapshot`。 |
| `platform.BukkitLoginCompletion` | 密码与两步验证共用的登录完成入口。用原始玩家对象发布成功事件、发消息、刷新背包及恢复位置。 |
| `player.PlayerIpHistory` | 登录与注册共用的连接 IP 历史。去重并保留最近十个地址，保存成功后刷新缓存。 |
| `player.PlayerAccessPolicy` | 以 `PlayerSnapshot` 判定基岩版、回环与同 IP 历史旁路，持有退服时间窗口。按名字判定时，所有启用的旁路共用一次查询结果。 |
| `player.LoginRestrictionPolicy` | 登录前交互限制的纯判定策略（未登录判定、命令白名单、移动处置）；不依赖 `org.bukkit`，由 `LoginRestrictionListener` 调用。 |
| `player.PlayerSnapshot` / `PlayerLookupGateway` | 登录旁路判定的纯 Java 玩家快照（name / uniqueId / address）与按名查找的只读端口；`BukkitPlatformAdapter` 实现。 |
| `twofactor.TwoFactorService` | 管理员强制关闭两步验证的入口（`disableByAdmin`）；玩家侧两步验证用例在 `application.TwoFactorApplicationService`。 |
| `email.EmailService` / `EmailCodeStore` | 邮件发送与验证码生命周期。 |
| `location.LocationService` | 位置编解码、离线位置保存和传送。主动与旁路登录共用恢复条件，旁路传送延迟一个 tick。 |
| `protocol.ProtocolBridge` | ProtocolLib 可选集成；不可用时安全降级。 |
| `task.TaskRegistry` | 自动踢出与登录提示任务的启动和取消。 |
| `scheduling.PluginScheduler` | 调度能力抽象；`PaperPluginScheduler` 是 Paper/Folia 实现，`ScheduledHandle` 隔离底层任务类型。 |

## 4. 模块生命周期

`CatSeedLogin` 只把生命周期转交 `CatSeedLoginBootstrap`；组合根装配器负责读取配置、创建服务、按顺序注册模块。

`BukkitModuleManager` 按注册顺序 `enable()`，关闭时逆序 `disable()`。某个模块启动失败时，已经启动的模块会按逆序回滚，每个模块最多关闭一次。`getAttempts()` 记录每轮 enable 的模块级尝试与结果；回滚时的次生异常以 suppressed 保留，日志带模块名。

模块职责与顺序：

1. `DatabaseModule`：连接数据库、初始化 schema、同步填充账号缓存。
2. `IntegrationModule`：接入组合根创建的 `SecretCodec` 与 ProtocolLib 桥接、检查旧版失明插件冲突。
3. `ListenerModule`：注册四类监听器；关闭时注销监听器并清理临时状态、保存位置。
4. `CommandModule`：注册指令执行器与 TAB 补全。
5. `RuntimeModule`：启动代理通信与定时任务；关闭时反向停止。

## 5. 代理端

Bungee 与 Velocity 使用同一套共享抽象：

- `common.proxy.LoginSessionRegistry`：大小写不敏感的登录玩家集合，替代两份 `CopyOnWriteArrayList`。
- `common.proxy.ProxyLoginGate`：登录门禁、命令拦截、服务器切换、keep-alive 与断线清理的唯一实现。
- `common.proxy.ProxyConfigManager` 通过类型化配置键发布不可变的 `ProxyConfiguration`。门禁、管理命令和 Socket 客户端分别在处理操作时读取当前快照，白名单正则随快照编译。
- `common.proxy.ProxyPlatform` 提供在线玩家、命令调度、日志、服务器注册查询和平台连接时序。
- `common.proxy.ProxyAdminCommand`：reload/status/list 管理子命令核心，两个平台共用。
- `common.proxy.ProxyTaskScheduler`：隔离 Bungee/Velocity 的异步任务 API，监听器不直接依赖插件单例。
- `common.communication.SocketProxyCommunication` 实现 `ProxyCommunication`，处理两个代理向 Bukkit 发起的 `Connect` 与 `KeepLoggedIn` 请求。Bukkit 的 `Communication` 负责监听和响应请求。

两个 `PluginMain` 提供资源读取方式并组装共享配置、通信客户端、会话注册表和监听器。`BungeeProxyAdapter` 与 `VelocityProxyAdapter` 直接接收各自的代理服务器和日志实例。
代理的门禁、命令、监听器和通信客户端通过构造器接收本插件的 `MessageResolver`。

切换服务器时，`ProxyLoginGate` 决定是否重定向。监听器接收门禁给出的登录服务器名，查找平台对象并设置事件目标。后端拒绝或通信失败时重定向，找不到登录服务器时由门禁记录警告并踢出玩家。直接进入登录服务器时，Velocity 在连接前异步刷新会话，Bungee 沿用连接后的 keep-alive 流程。

## 6. 扩展方式

新增一个 Bukkit 功能时：

1. 业务逻辑放进 `player`、`twofactor` 等现有服务，或新建单一职责服务。
2. 若需要数据库，先在 `common.repository` 定义接口，再在 `database` 实现 JDBC 版本。
3. 平台入口放 `listener` 或 `command`，构造器注入所需服务。
4. 在 `CatSeedLoginBootstrap` 创建对象并通过对应模块注册。
5. 为纯逻辑补 `common/src/test` 下的 JUnit 测试，再跑 `./gradlew build`。

## 7. 构建与测试

```bash
./gradlew build        # 编译、测试并生成 build/libs/CatSeedLogin-<版本>.jar
./gradlew test         # 仅运行单元测试
./gradlew :common:test # 只跑 common 模块测试
```

依赖版本集中在 `gradle/libs.versions.toml`，构建参数集中在 `gradle.properties`。

## 8. 编码规范

分层约定、配置键用法、平台边界与评审检查清单见 [coding-standards.md](coding-standards.md)。
