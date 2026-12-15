package cc.baka9.catseedlogin.bukkit.player;

import cc.baka9.catseedlogin.bukkit.config.LoginPolicySettings;
import java.util.List;
import java.util.regex.Pattern;

/** 登录前交互限制的纯判定策略：只接收布尔、字符串和坐标，不接触 Bukkit 事件类型。 */
public final class LoginRestrictionPolicy {
  /** 玩家移动时的处置结果。 */
  public enum MoveDecision {
    ALLOW,
    CANCEL,
    TELEPORT_TO_SPAWN
  }

  private LoginRestrictionPolicy() {}

  /** 只有未登录的 CraftPlayer 才受限。 */
  public static boolean shouldRestrict(boolean isCraftPlayer, boolean loggedIn) {
    return isCraftPlayer && !loggedIn;
  }

  /**
   * 物品栏事件沿用历史判据：只检查登录态，不套用 CraftPlayer 过滤。
   *
   * <p>该行为与其它交互的 {@link #shouldRestrict(boolean, boolean)} 不一致；为保持既有行为完整保留，并由测试固定。
   */
  public static boolean shouldCancelInventory(boolean isCraftPlayer, boolean loggedIn) {
    return !loggedIn;
  }

  /** 判断规范化后的命令是否为两步验证命令（允许带空格参数）。 */
  public static boolean isTwoFactorCommand(String input) {
    return input.equals("/2fa")
        || input.startsWith("/2fa ")
        || input.equals("/twofa")
        || input.startsWith("/twofa ");
  }

  /** 未登录 CraftPlayer 的命令是否应取消：两步验证命令和命令白名单放行。 */
  public static boolean shouldCancelCommand(
      boolean isCraftPlayer,
      boolean loggedIn,
      String command,
      List<Pattern> commandWhiteList) {
    if (!shouldRestrict(isCraftPlayer, loggedIn)) {
      return false;
    }
    String input = command.toLowerCase();
    if (isTwoFactorCommand(input)) {
      return false;
    }
    for (Pattern regex : commandWhiteList) {
      if (regex.matcher(input).matches()) {
        return false;
      }
    }
    return true;
  }

  /** 从只读配置取命令白名单后走同一纯判定，避免监听器保留白名单循环。 */
  public static boolean shouldCancelCommand(
      boolean isCraftPlayer, boolean loggedIn, String command, LoginPolicySettings settings) {
    return shouldCancelCommand(
        isCraftPlayer, loggedIn, command, settings.getCommandWhiteList());
  }

  /** 未登录 CraftPlayer 的聊天是否应取消；配置允许登录前聊天时不取消。 */
  public static boolean shouldCancelChat(
      boolean isCraftPlayer, boolean loggedIn, boolean beforeLoginAllowChat) {
    return !beforeLoginAllowChat && shouldRestrict(isCraftPlayer, loggedIn);
  }

  /** 从配置读取 beforeLoginAllowChat 的重载。 */
  public static boolean shouldCancelChat(
      boolean isCraftPlayer, boolean loggedIn, LoginPolicySettings settings) {
    return shouldCancelChat(isCraftPlayer, loggedIn, settings.isBeforeLoginAllowChat());
  }

  /** 未登录 CraftPlayer 是否应免疫伤害；只有开启登录前保护时才取消伤害事件。 */
  public static boolean shouldCancelDamage(
      boolean isCraftPlayer, boolean loggedIn, boolean beforeLoginNoDamage) {
    return beforeLoginNoDamage && shouldRestrict(isCraftPlayer, loggedIn);
  }

  /** 从配置读取 beforeLoginNoDamage 的重载。 */
  public static boolean shouldCancelDamage(
      boolean isCraftPlayer, boolean loggedIn, LoginPolicySettings settings) {
    return shouldCancelDamage(isCraftPlayer, loggedIn, settings.isBeforeLoginNoDamage());
  }

  /** 未登录 CraftPlayer 的传送是否应取消；开启传送到登录点且目标即登录点时放行。 */
  public static boolean shouldCancelTeleport(
      boolean isCraftPlayer,
      boolean loggedIn,
      boolean canTpSpawnLocation,
      boolean toIsSpawnLocation) {
    return shouldRestrict(isCraftPlayer, loggedIn)
        && !(canTpSpawnLocation && toIsSpawnLocation);
  }

  /** 从配置读取 canTpSpawnLocation 的重载。 */
  public static boolean shouldCancelTeleport(
      boolean isCraftPlayer,
      boolean loggedIn,
      LoginPolicySettings settings,
      boolean toIsSpawnLocation) {
    return shouldCancelTeleport(
        isCraftPlayer, loggedIn, settings.isCanTpSpawnLocation(), toIsSpawnLocation);
  }

  /**
   * 玩家移动的处置：同方块同层或下移放行；其余按 canTpSpawnLocation 决定传送到登录点或取消。
   */
  public static MoveDecision decideMove(
      boolean isCraftPlayer,
      boolean loggedIn,
      int fromBlockX,
      int fromBlockZ,
      double fromY,
      int toBlockX,
      int toBlockZ,
      double toY,
      boolean canTpSpawnLocation) {
    if (!shouldRestrict(isCraftPlayer, loggedIn)) {
      return MoveDecision.ALLOW;
    }
    if (fromBlockX == toBlockX
        && fromBlockZ == toBlockZ
        && fromY - toY >= 0.0D) {
      return MoveDecision.ALLOW;
    }
    return canTpSpawnLocation ? MoveDecision.TELEPORT_TO_SPAWN : MoveDecision.CANCEL;
  }

  /** 从配置读取 canTpSpawnLocation 的移动判定重载。 */
  public static MoveDecision decideMove(
      boolean isCraftPlayer,
      boolean loggedIn,
      int fromBlockX,
      int fromBlockZ,
      double fromY,
      int toBlockX,
      int toBlockZ,
      double toY,
      LoginPolicySettings settings) {
    return decideMove(
        isCraftPlayer,
        loggedIn,
        fromBlockX,
        fromBlockZ,
        fromY,
        toBlockX,
        toBlockZ,
        toY,
        settings.isCanTpSpawnLocation());
  }
}
