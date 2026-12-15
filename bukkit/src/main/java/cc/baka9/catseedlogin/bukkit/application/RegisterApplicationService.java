package cc.baka9.catseedlogin.bukkit.application;

import cc.baka9.catseedlogin.bukkit.util.PasswordHelper;
import cc.baka9.catseedlogin.common.i18n.MessageKey;
import cc.baka9.catseedlogin.common.i18n.MessageResolver;
import cc.baka9.catseedlogin.common.model.LoginPlayer;
import cc.baka9.catseedlogin.common.util.ValidationUtil;
import java.util.List;

/** 注册用例：同 IP 限制、建号与首次登录会话。 */
public final class RegisterApplicationService {
  private final Port port;
  private final MessageResolver messageResolver;

  public RegisterApplicationService(Port port, MessageResolver messageResolver) {
    this.port = port;
    this.messageResolver = messageResolver;
  }

  /** 注册用例依赖的平台能力端口。 */
  public interface Port
      extends AccountCachePort.Registration,
          AccountCachePort.Readiness,
          TaskDispatchPort.Sync,
          LoginStatePort,
          LoginStatePort.BedrockBypass {
    boolean isRegister(String name);

    int getIpRegisterCountLimit();

    List<LoginPlayer> findAccountsByIp(String ip);

    void addLoginSession(LoginPlayer loginPlayer);

    void recordCurrentIp(ApplicationPlayer player, LoginPlayer loginPlayer);

    void fireRegisterEvent(String name);

    void updateInventory(ApplicationPlayer player);
  }

  public boolean register(ApplicationPlayer player, String password, String confirmPassword) {
    String name = player.getName();
    if (port.isBedrockLoginBypass(player)) {
      return true;
    }
    if (port.isLogin(name)) {
      player.sendMessage(messageResolver.resolve(MessageKey.REGISTER_AFTER_LOGIN_ALREADY));
      return true;
    }
    if (port.isRegister(name)) {
      player.sendMessage(messageResolver.resolve(MessageKey.REGISTER_BEFORE_LOGIN_ALREADY));
      return true;
    }
    if (!password.equals(confirmPassword)) {
      player.sendMessage(messageResolver.resolve(MessageKey.REGISTER_PASSWORD_CONFIRM_FAIL));
      return true;
    }
    if (ValidationUtil.isPasswordTooSimple(password)) {
      player.sendMessage(messageResolver.resolve(MessageKey.COMMON_PASSWORD_SO_SIMPLE));
      return true;
    }
    if (!port.isCacheLoaded()) {
      return true;
    }
    player.sendMessage(messageResolver.resolve(MessageKey.REGISTERING));
    registerPlayerAsync(player, name, password);
    return true;
  }

  private void registerPlayerAsync(ApplicationPlayer player, String name, String password) {
    String currentIp = player.getAddress();
    if (currentIp == null) {
      player.sendMessage(messageResolver.resolve(MessageKey.INTERNAL_ERROR));
      return;
    }
    boolean loopback = ValidationUtil.isLoopbackAddress(currentIp);
    port.runAsync(
        () -> {
          try {
            processRegistration(player, name, password, currentIp, loopback);
          } catch (Exception e) {
            e.printStackTrace();
            player.sendMessage(messageResolver.resolve(MessageKey.INTERNAL_ERROR));
          }
        });
  }

  private void processRegistration(
      ApplicationPlayer player, String name, String password, String currentIp, boolean loopback) {
    List<LoginPlayer> sameIpPlayers = port.findAccountsByIp(currentIp);
    if (!loopback && sameIpPlayers.size() >= port.getIpRegisterCountLimit()) {
      player.sendMessage(
          messageResolver
              .resolve(MessageKey.REGISTER_MORE)
              .replace("{count}", String.valueOf(sameIpPlayers.size()))
              .replace(
                  "{accounts}",
                  String.join(
                      ", ",
                      sameIpPlayers.stream().map(LoginPlayer::getName).toArray(String[]::new))));
      return;
    }
    LoginPlayer loginPlayer = PasswordHelper.registerNewPlayer(name, password);
    port.addAccount(loginPlayer);
    port.refreshCache(loginPlayer.getName());
    port.addLoginSession(loginPlayer);
    port.runSync(() -> port.fireRegisterEvent(name));
    player.sendMessage(messageResolver.resolve(MessageKey.REGISTER_SUCCESS));
    port.updateInventory(player);
    port.recordCurrentIp(player, loginPlayer);
  }
}
