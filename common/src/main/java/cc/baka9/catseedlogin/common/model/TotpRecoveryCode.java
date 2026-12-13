package cc.baka9.catseedlogin.common.model;

import cc.baka9.catseedlogin.common.util.Crypt;
import java.util.Locale;

/** 一次性 TOTP 恢复码。数据库只存 Argon2id 哈希，明文只在生成时展示一次。 */
public class TotpRecoveryCode {
  private final String name;
  private final String codeHash;
  private final Long usedAt;

  public TotpRecoveryCode(String name, String codeHash, Long usedAt) {
    this.name = name;
    this.codeHash = codeHash;
    this.usedAt = usedAt;
  }

  public String getName() {
    return name;
  }

  public String getCodeHash() {
    return codeHash;
  }

  public Long getUsedAt() {
    return usedAt;
  }

  public boolean isUsed() {
    return usedAt != null;
  }

  /** 归一化玩家输入：去掉分隔符并统一大写。 */
  public static String normalize(String raw) {
    return raw == null ? "" : raw.replaceAll("[^a-zA-Z0-9]", "").toUpperCase(Locale.ROOT);
  }

  /** 恢复码哈希，生成和校验必须使用同一归一化方式。 */
  public static String hash(String name, String rawCode) {
    return Crypt.encrypt(name, normalize(rawCode));
  }

  public static boolean matches(String name, String rawCode, String storedHash) {
    if (storedHash == null || storedHash.isEmpty()) {
      return false;
    }
    return Crypt.match(name, normalize(rawCode), storedHash);
  }
}
