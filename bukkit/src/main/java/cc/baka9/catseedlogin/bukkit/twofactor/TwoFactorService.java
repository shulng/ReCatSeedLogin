package cc.baka9.catseedlogin.bukkit.twofactor;

import cc.baka9.catseedlogin.bukkit.player.PlayerCache;
import cc.baka9.catseedlogin.common.model.LoginPlayer;
import cc.baka9.catseedlogin.common.repository.TwoFactorRepository;

/** 管理员侧的两步验证账号清理；玩家侧用例已迁至 application.TwoFactorApplicationService。 */
public final class TwoFactorService {
  private final TwoFactorRepository repository;
  private final PlayerCache cache;
  private final TwoFactorState state;

  public TwoFactorService(
      TwoFactorRepository repository, PlayerCache cache, TwoFactorState state) {
    this.repository = repository;
    this.cache = cache;
    this.state = state;
  }

  /** 管理员强制关闭，返回目标账号是否真的启用了两步验证。 */
  public boolean disableByAdmin(String name, LoginPlayer loginPlayer) {
    if (loginPlayer == null || !loginPlayer.isTotpEnabled()) {
      return false;
    }
    repository.updateSecret(name, null);
    repository.updateEnabled(name, false);
    repository.invalidateRecoveryCodes(name);
    cache.refresh(name);
    state.removePendingLogin(name);
    return true;
  }
}
