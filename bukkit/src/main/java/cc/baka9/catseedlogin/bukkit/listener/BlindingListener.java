package cc.baka9.catseedlogin.bukkit.listener;

import cc.baka9.catseedlogin.bukkit.config.LoginPolicySettings;
import cc.baka9.catseedlogin.bukkit.event.CatSeedPlayerLoginEvent;
import cc.baka9.catseedlogin.bukkit.event.CatSeedPlayerRegisterEvent;
import cc.baka9.catseedlogin.bukkit.player.LoginSessions;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

/** 登录前失明效果，登录或注册成功后移除。 */
public final class BlindingListener implements Listener {
  /** 24 小时（tick），沿用 CatSeedLoginBlinding 的时长。 */
  private static final int BLINDNESS_DURATION = 20 * 60 * 60 * 24;

  private final LoginPolicySettings settings;
  private final LoginSessions sessions;

  public BlindingListener(LoginPolicySettings settings, LoginSessions sessions) {
    this.settings = settings;
    this.sessions = sessions;
  }

  @EventHandler
  public void onJoin(PlayerJoinEvent event) {
    if (!settings.isBlindingBeforeLogin()) return;
    Player player = event.getPlayer();
    if (sessions.isLogin(player.getName())) return;
    addBlindness(player);
  }

  @EventHandler
  public void onLogin(CatSeedPlayerLoginEvent event) {
    if (event.getResult() == CatSeedPlayerLoginEvent.Result.SUCCESS)
      removeBlindness(event.getPlayer());
  }

  @EventHandler
  public void onRegister(CatSeedPlayerRegisterEvent event) {
    removeBlindness(event.getPlayer());
  }

  @SuppressWarnings("deprecation")
  private void addBlindness(Player player) {
    player.addPotionEffect(
        new PotionEffect(PotionEffectType.BLINDNESS, BLINDNESS_DURATION, 0), true);
  }

  private void removeBlindness(Player player) {
    if (player != null) player.removePotionEffect(PotionEffectType.BLINDNESS);
  }
}
