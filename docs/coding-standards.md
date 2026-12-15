# 编码规范

本文是 CatSeedLogin 的工程约定。目标是让代码边界清晰、依赖显式、配置只有一个事实来源，避免重构后再次退化为静态工具类和复制粘贴。

## 1. 分层与依赖

- `common` 是纯 Java 模块，禁止出现 `org.bukkit`、`net.md_5.bungee`、`com.velocitypowered` 等平台类型。需要平台能力时，在 `common` 定义接口，在平台模块实现。
- `bukkit`、`bungee`、`velocity` 只依赖 `common`，三个平台模块之间不得互相依赖。
- 依赖方向固定为：组合根 → 模块/监听器/命令 → 业务服务 → 仓储接口 → JDBC 实现。下层不得反向引用上层。
- 组合根（Bukkit 的 `CatSeedLogin`、Bungee/Velocity 的 `PluginMain`）是唯一创建并连接对象的地方。不要在业务类中调用 `getInstance()`、静态单例或自行 `new` 协作者。
- 构造函数显式列出依赖；可选依赖用重载构造函数或参数对象表达，禁止在字段初始化时隐式创建另一层服务。
- 进程级基础设施（如调度器、加密器）同样通过构造注入。只有语言资源这类无状态常量允许静态访问。

## 2. 配置

- 所有配置项必须在 `common/config/ConfigKeys` 注册为 `ConfigKey<T>`，路径引用 `ConfigConstants.Path`，默认值引用 `ConfigConstants.DEFAULT_*` 或就地声明。
- 读取配置使用 `configManager.get(ConfigKey)`，写入使用 `set(ConfigKey, value)`（立即落盘）或 `setRaw(ConfigKey, value)`（批量修改后统一保存）。
- 禁止在业务代码中硬编码 YAML 路径字符串；新增配置项时同步更新 `common/src/main/resources/config.yml` 并补测试。
- `BaseConfigManager` 中保留的具名 getter 仅为兼容旧调用方，新代码不得继续增加此类方法。
- Bukkit 的 `Settings` 是面向运行时的类型化视图，负责把配置值加载为字段；其 setter 修改后必须调用 `save()` 才会持久化。其他平台直接使用 `ConfigManager`。
- Bukkit 配置的消费方只声明自己用到的只读接口（`LoginPolicySettings`、`TwoFactorSettings`、`EmailSettings`、`ProxySettings`、`DatabaseSettings`），不得把整个 `Settings` 作为构造参数或字段类型；`Settings` 作为实现只在组合根传入。
- 配置模板头部版本号必须与 `gradle.properties` 的 `releaseVersion` 保持一致，发版时一并检查。

## 3. 服务与平台边界

- 业务服务只依赖接口和值对象，不直接调用 `Bukkit.getServer()`、`Bukkit.getPlayerExact()` 等静态入口；需要在线玩家、消息、踢出、传送等能力时，通过平台抽象接口注入。
- Bukkit 调度统一使用 `PluginScheduler` 接口（Paper 实现为 `PaperPluginScheduler`），业务类不得依赖 `CatScheduler` 静态方法。
- 加密密钥使用 `SecretCodec` 实例，由组合根创建并注入；禁止恢复 `SecretCodec.init` 之类的静态入口。
- 代理端共享流程放在 `common/proxy`：`ProxyLoginGate` 负责登录门禁，平台监听器只做事件类型转换；聊天命令拦截、服务器切换、keep-alive、断开清理不得在 Bungee 与 Velocity 各写一份。
- `ProxyLoginGate` 只依赖 `ProxyCommunication` 窄接口，不依赖具体 `BaseCommunication`；平台适配器实现 `ProxyPlatform`，平台入口不得重复传递同一个适配器的多个端口。
- 平台适配器只负责：类型转换、调用共享核心、把结果转成平台 API 调用。适配器内不写业务判断链。
- `PlayerAccessPolicy` 由组合根创建并注入 `LoginSessions`；登录旁路判断统一走 `LoginSessions` 的 `isBedrockLoginBypass`、`isLoopbackLoginBypass`、`isLoginWithSameIpBypass`、`isFloodgatePlayer` 入口，不暴露 `accessPolicy()`。

## 4. 模块生命周期

- Bukkit 功能按 `BukkitModule` 组织，`enable()` 申请资源，`disable()` 必须可重复调用且不抛异常。
- 模块启动失败时由 `BukkitModuleManager` 逆序回滚；新模块必须保证部分初始化后可以安全关闭。
- `BukkitModuleManager.getAttempts()` 记录每轮 enable 的模块级尝试；回滚时的次生异常用 `addSuppressed` 保留，日志必须带模块名。
- 监听器与命令的注册、注销集中在对应模块，不在业务服务中散落注册逻辑。

## 5. 命令与消息

- 命令和监听器只做参数校验、权限判断与转发，业务逻辑放在服务层。
- 所有面向用户的消息必须走 `MessageKey` / `I18n`，禁止硬编码中文、英文提示或 `§` 颜色代码；新增 key 时同时补充 `zh-CN.yml` 与 `en-US.yml`。
- 管理命令统一使用 `catseedlogin.admin` 权限；Bungee 与 Velocity 的子命令集合保持一致（reload/status/list）。

## 6. 测试

- 纯逻辑（配置键、会话注册表、通信签名、命令补全等）必须在 `common/src/test` 下有 JUnit 5 测试。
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
- [ ] 是否新增了静态单例或 `getInstance()` 调用？
- [ ] 监听器/命令是否只做适配，业务逻辑是否在服务层？
- [ ] 用户可见文本是否全部走 `MessageKey`？
- [ ] 是否补充了对应测试，`./gradlew build` 是否通过？
