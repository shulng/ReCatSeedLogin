package cc.baka9.catseedlogin.bukkit.module;

import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

/** 按注册顺序启动、逆序关闭模块。 */
public final class BukkitModuleManager {
  private final List<BukkitModule> modules = new ArrayList<>();
  private final List<BukkitModule> started = new ArrayList<>();
  private final Logger logger;

  public BukkitModuleManager(Logger logger) {
    this.logger = logger;
  }

  public void register(BukkitModule module) {
    modules.add(module);
  }

  public void enableAll() throws Exception {
    try {
      for (BukkitModule module : modules) {
        started.add(module);
        module.enable();
      }
    } catch (Exception | LinkageError error) {
      disableAll();
      throw error;
    }
  }

  public void disableAll() {
    while (!started.isEmpty()) {
      BukkitModule module = started.remove(started.size() - 1);
      try {
        module.disable();
      } catch (Exception | LinkageError error) {
        logger.log(Level.WARNING, "关闭模块时出错", error);
      }
    }
  }
}
