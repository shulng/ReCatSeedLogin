package cc.baka9.catseedlogin.bukkit.email;

import cc.baka9.catseedlogin.common.util.DateUtil;

/** 邮箱验证码的不可变数据对象。 */
public final class EmailCode {
  public enum Type {
    Bind,
    ResetPassword
  }

  private final String name;
  private final String email;
  private final String code;
  private final long durability;
  private final long createTime;

  EmailCode(String name, String email, long durability) {
    this.name = name;
    this.email = email;
    this.durability = durability;
    this.createTime = System.currentTimeMillis();
    this.code = DateUtil.generateVerificationCode();
  }

  public String getName() {
    return name;
  }

  public String getEmail() {
    return email;
  }

  public String getCode() {
    return code;
  }

  public long getDurability() {
    return durability;
  }

  public long getCreateTime() {
    return createTime;
  }

  public boolean isExpired() {
    return DateUtil.isExpired(createTime, durability);
  }

  public long getRemainingTime() {
    return DateUtil.getRemainingTime(createTime, durability);
  }
}
