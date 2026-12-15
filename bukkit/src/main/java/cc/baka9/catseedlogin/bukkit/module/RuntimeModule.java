package cc.baka9.catseedlogin.bukkit.module;

import cc.baka9.catseedlogin.bukkit.Communication;
import cc.baka9.catseedlogin.bukkit.config.ProxySettings;
import cc.baka9.catseedlogin.bukkit.task.TaskRegistry;

/** 通信服务与周期任务的生命周期。 */
public final class RuntimeModule implements BukkitModule {
  private final ProxySettings settings;
  private final Communication communication;
  private final TaskRegistry taskRegistry;

  public RuntimeModule(
      ProxySettings settings, Communication communication, TaskRegistry taskRegistry) {
    this.settings = settings;
    this.communication = communication;
    this.taskRegistry = taskRegistry;
  }

  @Override
  public void enable() {
    if (settings.isProxyEnabled()) communication.startAsync();
    taskRegistry.startAll();
  }

  @Override
  public void disable() {
    taskRegistry.cancelAll();
    communication.stop();
  }
}
