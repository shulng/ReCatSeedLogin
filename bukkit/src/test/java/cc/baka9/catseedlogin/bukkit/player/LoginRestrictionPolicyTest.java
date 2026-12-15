package cc.baka9.catseedlogin.bukkit.player;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import cc.baka9.catseedlogin.bukkit.config.LoginPolicySettings;
import cc.baka9.catseedlogin.bukkit.player.LoginRestrictionPolicy.MoveDecision;
import java.lang.reflect.Proxy;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

class LoginRestrictionPolicyTest {
  private static final List<Pattern> NO_WHITELIST = Collections.emptyList();

  @Test
  void unloggedNonCraftPlayerIsNotRestricted() {
    assertFalse(LoginRestrictionPolicy.shouldRestrict(false, false));
  }

  @Test
  void unloggedCraftPlayerIsRestricted() {
    assertTrue(LoginRestrictionPolicy.shouldRestrict(true, false));
  }

  @Test
  void loggedInCraftPlayerIsNotRestricted() {
    assertFalse(LoginRestrictionPolicy.shouldRestrict(true, true));
  }

  @Test
  void inventoryChecksKeepTheirLegacyRuleThatIgnoresCraftPlayerFilter() {
    assertTrue(LoginRestrictionPolicy.shouldCancelInventory(false, false));
    assertTrue(LoginRestrictionPolicy.shouldCancelInventory(true, false));
    assertFalse(LoginRestrictionPolicy.shouldCancelInventory(false, true));
    assertFalse(LoginRestrictionPolicy.shouldCancelInventory(true, true));
  }

  @Test
  void twoFactorCommandsAndArgumentsAreAllowed() {
    for (String input : Arrays.asList("/2fa", "/2fa 123456", "/twofa", "/twofa code")) {
      assertTrue(LoginRestrictionPolicy.isTwoFactorCommand(input));
      assertFalse(
          LoginRestrictionPolicy.shouldCancelCommand(true, false, input, NO_WHITELIST));
    }
    for (String input : Arrays.asList("/2fa2", "/twofa!", "/2factor", "/twofactor")) {
      assertFalse(LoginRestrictionPolicy.isTwoFactorCommand(input));
      assertTrue(LoginRestrictionPolicy.shouldCancelCommand(true, false, input, NO_WHITELIST));
    }
  }

  @Test
  void commandWhitelistRegexAllowsMatchesAndRejectsOthers() {
    List<Pattern> whitelist =
        Arrays.asList(Pattern.compile("^/login( .*)?$"), Pattern.compile("^/register( .*)?$"));
    assertFalse(LoginRestrictionPolicy.shouldCancelCommand(true, false, "/login", whitelist));
    assertFalse(
        LoginRestrictionPolicy.shouldCancelCommand(true, false, "/login password", whitelist));
    assertFalse(LoginRestrictionPolicy.shouldCancelCommand(true, false, "/REGISTER me", whitelist));
    assertTrue(LoginRestrictionPolicy.shouldCancelCommand(true, false, "/home", whitelist));
    assertTrue(LoginRestrictionPolicy.shouldCancelCommand(true, false, "/loginx", whitelist));
  }

  @Test
  void commandRulesRespectLoginState() {
    assertFalse(LoginRestrictionPolicy.shouldCancelCommand(true, true, "/home", NO_WHITELIST));
    assertFalse(LoginRestrictionPolicy.shouldCancelCommand(false, false, "/home", NO_WHITELIST));
    assertTrue(LoginRestrictionPolicy.shouldCancelCommand(true, false, "/home", NO_WHITELIST));
  }

  @Test
  void sameBlockSameHeightOrDownwardMoveIsAllowed() {
    assertEquals(MoveDecision.ALLOW, move(10, 20, 64.0D, 10, 20, 64.0D, false));
    assertEquals(MoveDecision.ALLOW, move(10, 20, 64.0D, 10, 20, 63.5D, false));
    assertEquals(MoveDecision.ALLOW, move(10, 20, 64.0D, 10, 20, 0.0D, false));
  }

  @Test
  void upwardOrCrossBlockMoveIsCancelled() {
    assertEquals(MoveDecision.CANCEL, move(10, 20, 64.0D, 10, 20, 64.01D, false));
    assertEquals(MoveDecision.CANCEL, move(10, 20, 64.0D, 11, 20, 64.0D, false));
    assertEquals(MoveDecision.CANCEL, move(10, 20, 64.0D, 10, 21, 64.0D, false));
  }

  @Test
  void moveUsesTeleportInsteadOfCancelWhenConfigured() {
    assertEquals(MoveDecision.TELEPORT_TO_SPAWN, move(10, 20, 64.0D, 10, 20, 65.0D, true));
    assertEquals(MoveDecision.ALLOW, move(10, 20, 64.0D, 10, 20, 63.0D, true));
  }

  @Test
  void loggedInOrNonCraftPlayerIsAllowedToMove() {
    assertEquals(MoveDecision.ALLOW, LoginRestrictionPolicy.decideMove(
        true, true, 10, 20, 64.0D, 11, 21, 65.0D, false));
    assertEquals(MoveDecision.ALLOW, LoginRestrictionPolicy.decideMove(
        false, false, 10, 20, 64.0D, 11, 21, 65.0D, false));
  }

  @Test
  void beforeLoginAllowChatControlsChatCancellation() {
    assertFalse(LoginRestrictionPolicy.shouldCancelChat(true, false, true));
    assertTrue(LoginRestrictionPolicy.shouldCancelChat(true, false, false));
    assertFalse(LoginRestrictionPolicy.shouldCancelChat(true, true, false));
    assertFalse(LoginRestrictionPolicy.shouldCancelChat(false, false, false));
  }

  @Test
  void beforeLoginNoDamageControlsDamageCancellation() {
    assertTrue(LoginRestrictionPolicy.shouldCancelDamage(true, false, true));
    assertFalse(LoginRestrictionPolicy.shouldCancelDamage(true, false, false));
    assertFalse(LoginRestrictionPolicy.shouldCancelDamage(true, true, true));
    assertFalse(LoginRestrictionPolicy.shouldCancelDamage(false, false, true));
  }

  @Test
  void canTpSpawnLocationAllowsOnlySpawnTeleport() {
    assertTrue(LoginRestrictionPolicy.shouldCancelTeleport(true, false, false, true));
    assertTrue(LoginRestrictionPolicy.shouldCancelTeleport(true, false, true, false));
    assertFalse(LoginRestrictionPolicy.shouldCancelTeleport(true, false, true, true));
    assertFalse(LoginRestrictionPolicy.shouldCancelTeleport(true, true, false, true));
    assertFalse(LoginRestrictionPolicy.shouldCancelTeleport(false, false, true, true));
  }

  @Test
  void settingsOverloadsDelegateToTheSameRules() {
    LoginPolicySettings settings =
        settings(true, false, true, Arrays.asList(Pattern.compile("^/help$")));
    assertFalse(LoginRestrictionPolicy.shouldCancelChat(true, false, settings));
    assertFalse(LoginRestrictionPolicy.shouldCancelDamage(true, false, settings));
    assertFalse(LoginRestrictionPolicy.shouldCancelTeleport(true, false, settings, true));
    assertFalse(LoginRestrictionPolicy.shouldCancelCommand(true, false, "/help", settings));
    assertEquals(
        MoveDecision.TELEPORT_TO_SPAWN,
        LoginRestrictionPolicy.decideMove(
            true, false, 10, 20, 64.0D, 10, 20, 65.0D, settings));
  }

  private static MoveDecision move(
      int fromX, int fromZ, double fromY, int toX, int toZ, double toY, boolean canTp) {
    return LoginRestrictionPolicy.decideMove(
        true, false, fromX, fromZ, fromY, toX, toZ, toY, canTp);
  }

  private static LoginPolicySettings settings(
      boolean allowChat, boolean noDamage, boolean canTp, List<Pattern> whitelist) {
    return (LoginPolicySettings)
        Proxy.newProxyInstance(
            LoginPolicySettings.class.getClassLoader(),
            new Class<?>[] {LoginPolicySettings.class},
            (proxy, method, args) -> {
              if (method.getName().equals("isBeforeLoginAllowChat")) return allowChat;
              if (method.getName().equals("isBeforeLoginNoDamage")) return noDamage;
              if (method.getName().equals("isCanTpSpawnLocation")) return canTp;
              if (method.getName().equals("getCommandWhiteList")) return whitelist;
              if (method.getReturnType() == boolean.class) return false;
              if (method.getReturnType() == int.class) return 0;
              if (method.getReturnType() == long.class) return 0L;
              return null;
            });
  }
}
