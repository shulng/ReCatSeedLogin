package cc.baka9.catseedlogin.bukkit.scheduling;

/** 已提交调度任务的取消句柄，隔离底层调度库类型。 */
public interface ScheduledHandle {

  /** 取消任务；重复调用应保持幂等。 */
  void cancel();
}
