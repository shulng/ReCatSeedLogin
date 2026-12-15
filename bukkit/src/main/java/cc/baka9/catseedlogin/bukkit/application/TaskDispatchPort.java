package cc.baka9.catseedlogin.bukkit.application;

/** 应用服务向平台派发任务的窄能力。 */
public interface TaskDispatchPort {
  void runAsync(Runnable task);

  /** 同时支持把后续处理切回平台线程执行的服务。 */
  interface Sync extends TaskDispatchPort {
    void runSync(Runnable task);
  }
}
