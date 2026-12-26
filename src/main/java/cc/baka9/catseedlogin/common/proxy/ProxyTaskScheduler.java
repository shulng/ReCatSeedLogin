package cc.baka9.catseedlogin.common.proxy;

import java.util.concurrent.TimeUnit;

/** 代理插件异步任务调度抽象，隔离 Bungee/Velocity 的计划任务 API。 */
public interface ProxyTaskScheduler {

  void runAsync(Runnable task);

  void runDelayed(Runnable task, long delay, TimeUnit unit);
}
