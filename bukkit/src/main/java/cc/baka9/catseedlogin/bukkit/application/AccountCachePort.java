package cc.baka9.catseedlogin.bukkit.application;

import cc.baka9.catseedlogin.common.model.LoginPlayer;

/**
 * 账户缓存能力的基础层：所有应用服务都需要的缓存刷新。
 *
 * <p>读取、写回、注册和加载状态各自的成员集不同，拆成独立嵌套能力接口，只有原 Port 已声明该方法的服务才 extends。
 */
public interface AccountCachePort {
  void refreshCache(String name);

  /** 按名称读取缓存中的账户。 */
  interface Lookup extends AccountCachePort {
    LoginPlayer findCachedAccount(String name);
  }

  /** 读取缓存中的账户，并把变更写回账户存储。 */
  interface Updater extends Lookup {
    void updateAccount(LoginPlayer loginPlayer);
  }

  /** 把新账户加入账户缓存。 */
  interface Registration extends AccountCachePort {
    void addAccount(LoginPlayer loginPlayer);
  }

  /** 查询账户缓存是否已完成首次加载。 */
  interface Readiness extends AccountCachePort {
    boolean isCacheLoaded();
  }
}
