package cc.baka9.catseedlogin.bukkit.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** 应用服务 Port 的结构守卫：共享签名只声明一次，但每个 Port 的有效契约保持原样。 */
class ApplicationServicePortStructureTest {
  private static final List<Class<?>> APPLICATION_PORTS =
      Arrays.asList(
          AdminPlayerApplicationService.Port.class,
          BindEmailApplicationService.Port.class,
          ChangePasswordApplicationService.Port.class,
          LoginApplicationService.Port.class,
          RegisterApplicationService.Port.class,
          ResetPasswordApplicationService.Port.class,
          TwoFactorApplicationService.Port.class,
          AdminReloadApplicationService.Port.class,
          AdminWhitelistApplicationService.Port.class);

  private static final List<Class<?>> CAPABILITY_TYPES =
      Arrays.asList(
          AccountCachePort.class,
          AccountCachePort.Lookup.class,
          AccountCachePort.Updater.class,
          AccountCachePort.Registration.class,
          AccountCachePort.Readiness.class,
          TaskDispatchPort.class,
          TaskDispatchPort.Sync.class,
          PostLoginEffectPort.class,
          LoginStatePort.class,
          LoginStatePort.Completion.class,
          LoginStatePort.BedrockBypass.class,
          LoginStatePort.EmailGate.class,
          OnlinePlayerPort.class,
          OnlinePlayerPort.ByUniqueId.class,
          OnlinePlayerPort.Kick.class);

  @Test
  void applicationPortsDoNotRedeclareSharedSignatures() {
    Set<String> declarations = new HashSet<>();
    for (Class<?> port : APPLICATION_PORTS) {
      for (Method method : port.getDeclaredMethods()) {
        assertTrue(declarations.add(signature(method)), "重复的 Port 声明: " + signature(method));
      }
    }
    assertEquals(43, declarations.size());
  }

  @Test
  void capabilityInterfacesDeclareEverySharedSignatureExactlyOnce() {
    Set<String> declarations = new HashSet<>();
    for (Class<?> type : CAPABILITY_TYPES) {
      assertTrue(type.isInterface());
      for (Method method : type.getDeclaredMethods()) {
        assertTrue(declarations.add(signature(method)), "能力接口重复声明: " + signature(method));
        assertFalse(method.getReturnType().getName().startsWith("org.bukkit"));
        for (Class<?> parameter : method.getParameterTypes()) {
          assertFalse(parameter.getName().startsWith("org.bukkit"));
        }
      }
    }
    assertEquals(19, declarations.size());
  }

  @Test
  void everyPortStillExposesItsFullOriginalContract() {
    int effectiveMethodCount = 0;
    for (Class<?> port : APPLICATION_PORTS) {
      effectiveMethodCount += port.getMethods().length;
    }
    assertEquals(113, effectiveMethodCount);
  }

  private static String signature(Method method) {
    List<String> parameters = new ArrayList<>();
    for (Class<?> parameter : method.getParameterTypes()) {
      parameters.add(parameter.getName());
    }
    return method.getName() + "(" + String.join(",", parameters) + ")";
  }
}
