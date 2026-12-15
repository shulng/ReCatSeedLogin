package cc.baka9.catseedlogin.bukkit.application;

import cc.baka9.catseedlogin.bukkit.email.EmailCode;
import cc.baka9.catseedlogin.common.i18n.MessageKey;
import java.util.concurrent.Executor;

/** 邮箱验证码的共享有效期与发送编排。 */
public final class EmailCodeDelivery {
  /** 验证码统一有效期：5 分钟。 */
  public static final long EMAIL_CODE_DURATION = 1000 * 60 * 5;

  private final EmailSender emailSender;
  private final Executor asyncExecutor;
  private final Executor syncExecutor;

  public EmailCodeDelivery(
      EmailSender emailSender, Executor asyncExecutor, Executor syncExecutor) {
    this.emailSender = emailSender;
    this.asyncExecutor = asyncExecutor;
    this.syncExecutor = syncExecutor;
  }

  /**
   * 异步发送验证码邮件，并在同步调度线程执行对应提示回调。
   *
   * @param code 已创建的验证码
   * @param name 玩家名，用于生成邮件正文
   * @param subjectKey 邮件主题文案
   * @param contentKey 邮件正文模板
   * @param onSent 发送成功后的同步回调
   * @param onFailed 发送异常后的同步回调；异常栈仍会打印到标准错误
   */
  public void deliver(
      EmailCode code,
      String name,
      MessageKey subjectKey,
      MessageKey contentKey,
      Runnable onSent,
      Runnable onFailed) {
    asyncExecutor.execute(
        () -> {
          try {
            String content =
                contentKey.get(code.getCode(), name, code.getDurability() / (1000 * 60));
            emailSender.send(code.getEmail(), subjectKey.get(), content);
            syncExecutor.execute(onSent);
          } catch (Exception e) {
            syncExecutor.execute(onFailed);
            e.printStackTrace();
          }
        });
  }
}
