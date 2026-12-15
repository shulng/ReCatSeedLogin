package cc.baka9.catseedlogin.bukkit.application;

import cc.baka9.catseedlogin.bukkit.player.LoginSessions;
import cc.baka9.catseedlogin.bukkit.player.PlayerCache;
import cc.baka9.catseedlogin.bukkit.platform.BukkitLoginCompletion;
import cc.baka9.catseedlogin.bukkit.scheduling.PluginScheduler;
import cc.baka9.catseedlogin.bukkit.twofactor.TwoFactorLimiter;
import cc.baka9.catseedlogin.bukkit.twofactor.TwoFactorState;
import cc.baka9.catseedlogin.bukkit.util.TwoFactorMessageUtil;
import cc.baka9.catseedlogin.common.repository.TwoFactorRepository;
import cc.baka9.catseedlogin.common.util.SecretCodec;

/** 在组合根为 package-private 的 TwoFactor 端口适配器提供唯一创建入口。 */
public final class TwoFactorApplicationPortAdapterFactory {
  private TwoFactorApplicationPortAdapterFactory() {}

  public static TwoFactorApplicationService.Port create(
      PlayerCache cache,
      LoginSessions sessions,
      BukkitLoginCompletion loginCompletion,
      TwoFactorState twoFactorState,
      TwoFactorLimiter twoFactorLimiter,
      SecretCodec secretCodec,
      TwoFactorRepository twoFactorRepository,
      TwoFactorMessageUtil twoFactorMessageUtil,
      PluginScheduler scheduler) {
    return new TwoFactorApplicationPortAdapter(
        cache,
        sessions,
        loginCompletion,
        twoFactorState,
        twoFactorLimiter,
        secretCodec,
        twoFactorRepository,
        twoFactorMessageUtil,
        scheduler);
  }
}
