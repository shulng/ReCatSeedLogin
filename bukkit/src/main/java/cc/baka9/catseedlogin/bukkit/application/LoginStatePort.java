package cc.baka9.catseedlogin.bukkit.application;

import cc.baka9.catseedlogin.common.model.LoginPlayer;

/** 登录态查询能力。 */
public interface LoginStatePort {
  boolean isLogin(String name);

  /** 在登录态查询之上完成登录交接。 */
  interface Completion extends LoginStatePort {
    void completeLogin(ApplicationPlayer player, LoginPlayer loginPlayer);
  }

  /** 基岩版登录绕过判断。 */
  interface BedrockBypass {
    boolean isBedrockLoginBypass(ApplicationPlayer player);
  }

  /** 邮箱功能的启用开关。 */
  interface EmailGate {
    boolean isEmailEnabled();
  }
}
