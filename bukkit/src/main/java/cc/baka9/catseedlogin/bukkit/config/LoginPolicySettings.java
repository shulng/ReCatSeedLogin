package cc.baka9.catseedlogin.bukkit.config;

import java.util.List;
import java.util.regex.Pattern;
import org.bukkit.Location;

/** 登录与登录旁路相关配置的只读视图。 */
public interface LoginPolicySettings {
  int getIpRegisterCountLimit();

  int getIpCountLimit();

  Location getSpawnLocation();

  boolean isLimitChineseId();

  boolean isBedrockLoginBypass();

  boolean isLoginWithSameIp();

  boolean isEmptyBackpack();

  int getIpTimeout();

  int getMaxLengthId();

  int getMinLengthId();

  boolean isBeforeLoginNoDamage();

  long getReenterInterval();

  boolean isAfterLoginBack();

  boolean isCanTpSpawnLocation();

  List<Pattern> getCommandWhiteList();

  int getAutoKick();

  String getNamePattern();

  boolean isDeathStateQuitRecordLocation();

  boolean isFloodgatePrefixProtect();

  boolean isLoopbackLoginBypass();

  boolean isBeforeLoginAllowChat();

  boolean isBlindingBeforeLogin();
}
