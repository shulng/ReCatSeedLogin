package cc.baka9.catseedlogin.velocity;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;

/** 把 I18n 输出的 § 颜色文本转换为 Adventure Component。 */
final class VelocityMessages {

  private static final LegacyComponentSerializer LEGACY = LegacyComponentSerializer.legacySection();

  private VelocityMessages() {}

  static Component of(String message) {
    return LEGACY.deserialize(message == null ? "" : message);
  }
}
