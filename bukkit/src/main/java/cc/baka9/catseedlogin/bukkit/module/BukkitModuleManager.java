package cc.baka9.catseedlogin.bukkit.module;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

/** 按注册顺序启动、逆序关闭模块。 */
public final class BukkitModuleManager {
  private final List<BukkitModule> modules = new ArrayList<>();
  private final List<BukkitModule> started = new ArrayList<>();
  private final List<String> attempts = new ArrayList<>();
  private final Logger logger;

  public BukkitModuleManager(Logger logger) {
    this.logger = logger;
  }

  public void register(BukkitModule module) {
    modules.add(module);
  }

  /** 最近一次 enableAll 的模块尝试记录，用于定位启动失败发生在哪一步。 */
  public List<String> getAttempts() {
    return Collections.unmodifiableList(new ArrayList<>(attempts));
  }

  public void enableAll() throws Exception {
    attempts.clear();
    for (BukkitModule module : modules) {
      String name = moduleName(module);
      attempts.add("enable " + name);
      logger.info("启用模块: " + name);
      started.add(module);
      try {
        module.enable();
        attempts.add("enabled " + name);
      } catch (Exception | LinkageError error) {
        attempts.add("enable failed " + name);
        logger.log(Level.SEVERE, "启用模块失败: " + name, error);
        disableStarted(error);
        throw error;
      }
    }
  }

  public void disableAll() {
    disableStarted(null);
  }

  private void disableStarted(Throwable primaryError) {
    while (!started.isEmpty()) {
      BukkitModule module = started.remove(started.size() - 1);
      String name = moduleName(module);
      try {
        module.disable();
      } catch (Exception | LinkageError error) {
        IllegalStateException cleanupError = new IllegalStateException("关闭模块时出错: " + name);
        cleanupError.addSuppressed(error);
        if (primaryError != null) {
          primaryError.addSuppressed(cleanupError);
        }
        logger.log(Level.WARNING, "关闭模块时出错: " + name, error);
      }
    }
  }

  private static String moduleName(BukkitModule module) {
    String name = module.getClass().getSimpleName();
    return name.isEmpty() ? module.getClass().getName() : name;
  }
}
