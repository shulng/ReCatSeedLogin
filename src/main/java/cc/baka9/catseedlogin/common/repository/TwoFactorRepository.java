package cc.baka9.catseedlogin.common.repository;

import cc.baka9.catseedlogin.common.model.TotpRecoveryCode;
import java.util.List;

/** 两步验证密钥与恢复码的持久化边界。 */
public interface TwoFactorRepository {
  void updateSecret(String name, String secret);

  void updateEnabled(String name, boolean enabled);

  void saveRecoveryCodes(String name, List<TotpRecoveryCode> codes);

  List<TotpRecoveryCode> findRecoveryCodes(String name);

  TotpRecoveryCode findUnusedRecoveryCode(String name, String rawCode);

  void markRecoveryCodeUsed(String name, String codeHash);

  void invalidateRecoveryCodes(String name);
}
