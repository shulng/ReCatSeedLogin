package cc.baka9.catseedlogin.bukkit.testing;

import cc.baka9.catseedlogin.common.i18n.MessageKey;
import java.util.Arrays;

/** 让测试直接断言消息键与参数，不受配置或运行环境的语言影响。 */
public final class TestMessages {
  private TestMessages() {}

  public static String resolve(MessageKey key, Object... arguments) {
    return arguments.length == 0 ? key.getKey() : key.getKey() + Arrays.toString(arguments);
  }
}
