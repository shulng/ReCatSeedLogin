# CatSeedLogin 架构说明

本文描述重构后的分层、依赖规则和扩展方式。目标是让每个类只有一个变化理由：配置、会话、数据库、两步验证、命令或平台生命周期分开维护。

## 1. 包边界

项目为单一 Gradle 模块，源码统一位于 `src/main/java/cc/baka9/catseedlogin/` 下，由根项目直接编译并打成一个 Shadow JAR。

```
cc.baka9.catseedlogin
├── common    纯 Java：领域模型、仓储接口、配置基类、通信协议、代理端共享状态
├── bukkit    Paper 服务端：组合根、业务服务、JDBC 仓储、监听器、命令、模块生命周期
├── bungee    BungeeCord 代理端：登录态同步、代理指令
└── velocity  Velocity 代理端：登录态同步、代理指令
```

- `common` 包不依赖 Bukkit、Bungee 或 Velocity。平台相关内容必须留在对应平台包。
- `bukkit`、`bungee`、`velocity` 包只依赖 `common`，彼此之间没有依赖。

## 2. Bukkit 依赖方向

```
CatSeedLogin（组合根，唯一创建和连接对象的地方）
    ↓
module.BukkitModuleManager（内嵌生命周期模块：Database、Integration、Listener、Command、Runtime）
    ↓
listener/* / command/*（平台入口，只做参数转换与转发）
    ↓
player / twofactor / email / location / protocol / task（业务服务）
    ↓
repository/*（common 中的接口） → database/Jdbc*Repository → DatabaseConnection
```

规则：

1. 下层不知道上层存在。仓储不引用服务，服务不引用命令或监听器。
2. 平台入口只依赖它真正使用的服务，不通过全局 `getInstance()` 取对象。
3. 构造器显式声明依赖。需要默认值时在组合根创建，不在服务内部 new 全局对象。
4. 只有进程级基础设施保留静态访问：`CatScheduler`（Folia 调度适配）与 `I18n`/`MessageKey`（消息资源）。它们不持有业务状态。

## 3. 核心服务

| 包 | 职责 |
|---|---|
| `config.Settings` | 运行时配置模型。负责 load/reload/save，命令通过 setter 修改后再保存。 |
| `config.DatabaseConfig` | 数据库连接参数的不可变快照。 |
| `database.DatabaseManager` | 选择 MySQL/SQLite、创建连接、初始化 schema，并暴露三个仓储。 |
| `database.DatabaseConnection` | 连接生命周期与 JDBC 细节；`MySQL`/`SQLite` 只提供各自实现。 |
| `database.JdbcAccountRepository` | 账号表读写。 |
| `database.JdbcLocationRepository` | 玩家离线位置读写。 |
| `database.JdbcTwoFactorRepository` | TOTP 密钥与恢复码读写。 |
| `player.PlayerCache` | 账号缓存；异步加载、按名刷新，不直接访问静态 SQL。 |
| `player.LoginSessions` | 在线登录会话、退出时间、最近 IP 与登录完成事件。 |
| `player.PlayerAccessPolicy` | 判断免登录条件，不负责保存状态。 |
| `twofactor.TwoFactorService` | 两步验证的绑定、验证、恢复、关闭业务。 |
| `email.EmailService` / `EmailCodeStore` | 邮件发送与验证码生命周期。 |
| `location.LocationService` | 位置编解码、离线位置保存和传送。 |
| `protocol.ProtocolBridge` | ProtocolLib 可选集成；不可用时安全降级。 |
| `task.TaskRegistry` | 自动踢出与登录提示任务的启动和取消。 |

## 4. 模块生命周期

`CatSeedLogin` 只做三件事：读取配置、创建服务、按顺序注册模块。

`BukkitModuleManager` 按注册顺序 `enable()`，关闭时逆序 `disable()`。某个模块启动失败时，已经启动的模块会按逆序回滚，每个模块最多关闭一次。

模块职责与顺序：

1. `DatabaseModule`：连接数据库、初始化 schema、同步填充账号缓存。
2. `IntegrationModule`：初始化加密密钥、ProtocolLib 桥接、检查旧版失明插件冲突。
3. `ListenerModule`：注册四类监听器；关闭时注销监听器并清理临时状态、保存位置。
4. `CommandModule`：注册指令执行器与 TAB 补全。
5. `RuntimeModule`：启动代理通信与定时任务；关闭时反向停止。

## 5. 代理端

Bungee 与 Velocity 使用同一套共享抽象：

- `common.proxy.LoginSessionRegistry`：大小写不敏感的登录玩家集合，替代两份 `CopyOnWriteArrayList`。
- `common.proxy.ProxyTaskScheduler`：隔离 Bungee/Velocity 的异步任务 API，监听器不直接依赖插件单例。
- `common.communication.BaseCommunication`：Socket 协议客户端，平台只提供 host/port/auth-key 与日志实现。

两个 `PluginMain` 只负责创建配置、通信、注册表和监听器，不暴露静态实例。

## 6. 扩展方式

新增一个 Bukkit 功能时：

1. 业务逻辑放进 `player`、`twofactor` 等现有服务，或新建单一职责服务。
2. 若需要数据库，先在 `common.repository` 定义接口，再在 `database` 实现 JDBC 版本。
3. 平台入口放 `listener` 或 `command`，构造器注入所需服务。
4. 在 `CatSeedLogin` 创建对象并通过对应模块注册。
5. 为纯逻辑在 `src/test/java` 的对应包下补 JUnit 测试，再跑 `./gradlew build`。

## 7. 构建与测试

```bash
./gradlew build                                              # 编译、测试并生成 build/libs/CatSeedLogin-<版本>.jar
./gradlew test                                               # 仅运行单元测试
./gradlew test --tests "cc.baka9.catseedlogin.common.*"       # 只跑 common 包测试
```

依赖版本集中在 `gradle/libs.versions.toml`，构建参数集中在 `gradle.properties`。
