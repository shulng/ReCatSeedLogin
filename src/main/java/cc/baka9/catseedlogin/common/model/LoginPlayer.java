package cc.baka9.catseedlogin.common.model;

import cc.baka9.catseedlogin.common.util.Crypt;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

/** 账号领域对象。只包含数据与自身行为，不依赖任何平台 API。 */
public class LoginPlayer {
  private String name;
  private String password;
  private String email;
  private String ips;
  private long lastAction;
  private String location;
  private String totpSecret;
  private boolean totpEnabled;

  public LoginPlayer(String name, String password) {
    this.name = name;
    this.password = password;
  }

  public String getName() {
    return name;
  }

  public void setName(String name) {
    this.name = name;
  }

  public String getPassword() {
    return password;
  }

  public void setPassword(String password) {
    this.password = password;
  }

  public String getEmail() {
    return email;
  }

  public void setEmail(String email) {
    this.email = email;
  }

  public String getIps() {
    return ips;
  }

  public void setIps(String ips) {
    this.ips = ips;
  }

  public long getLastAction() {
    return lastAction;
  }

  public void setLastAction(long lastAction) {
    this.lastAction = lastAction;
  }

  public String getLocation() {
    return location;
  }

  public void setLocation(String location) {
    this.location = location;
  }

  public String getTotpSecret() {
    return totpSecret;
  }

  public void setTotpSecret(String totpSecret) {
    this.totpSecret = totpSecret;
  }

  public boolean isTotpEnabled() {
    return totpEnabled;
  }

  public void setTotpEnabled(boolean totpEnabled) {
    this.totpEnabled = totpEnabled;
  }

  @Override
  public boolean equals(Object o) {
    return this == o || (o instanceof LoginPlayer && Objects.equals(name, ((LoginPlayer) o).name));
  }

  @Override
  public int hashCode() {
    return Objects.hash(name);
  }

  @Override
  public String toString() {
    return "LoginPlayer{name='"
        + name
        + "', email='"
        + email
        + "', totpEnabled="
        + totpEnabled
        + '}';
  }

  public List<String> getIpsList() {
    return ips == null || ips.trim().isEmpty()
        ? new ArrayList<>()
        : new ArrayList<>(Arrays.asList(ips.split(";")));
  }

  public void crypt() {
    password = Crypt.encrypt(name, password);
  }

  public LoginPlayer copy() {
    LoginPlayer copy = new LoginPlayer(name, password);
    copy.email = email;
    copy.ips = ips;
    copy.lastAction = lastAction;
    copy.location = location;
    copy.totpSecret = totpSecret;
    copy.totpEnabled = totpEnabled;
    return copy;
  }
}
