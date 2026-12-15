package cc.baka9.catseedlogin.bukkit.application;

import cc.baka9.catseedlogin.common.i18n.MessageKey;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/** 登录前命令白名单管理子命令应用服务。 */
public final class AdminWhitelistApplicationService {
  private final Port port;

  public AdminWhitelistApplicationService(Port port) {
    this.port = port;
  }

  /** 管理命令的纯文本消息出口。 */
  @FunctionalInterface
  public interface MessageSink {
    void sendMessage(String message);
  }

  /** 白名单命令用例依赖的配置端口。 */
  public interface Port {
    List<Pattern> getCommandWhiteList();

    void setCommandWhiteList(List<String> patterns);

    void reload();
  }

  public boolean info(MessageSink sender) {
    sender.sendMessage(MessageKey.ADMIN_COMMAND_WHITELIST_INFO.get());
    port.getCommandWhiteList().forEach(pattern -> sender.sendMessage(pattern.toString()));
    return true;
  }

  public boolean add(MessageSink sender, String regex) {
    Pattern.compile(regex);
    if (containsRegex(regex)) {
      sender.sendMessage(MessageKey.ADMIN_COMMAND_WHITELIST_ALREADY_EXISTS.get(regex));
      return true;
    }
    List<String> patterns = currentPatterns();
    patterns.add(regex);
    port.setCommandWhiteList(patterns);
    port.reload();
    sender.sendMessage(MessageKey.ADMIN_COMMAND_WHITELIST_ADDED.get(regex));
    return true;
  }

  public boolean delete(MessageSink sender, String regex) {
    if (containsRegex(regex)) {
      List<String> patterns = currentPatterns();
      patterns.removeIf(pattern -> pattern.equals(regex));
      port.setCommandWhiteList(patterns);
      port.reload();
      sender.sendMessage(MessageKey.ADMIN_COMMAND_WHITELIST_REMOVED.get(regex));
    } else {
      sender.sendMessage(MessageKey.ADMIN_COMMAND_WHITELIST_NOT_EXISTS.get(regex));
    }
    return true;
  }

  private List<String> currentPatterns() {
    List<String> patterns = new ArrayList<>();
    for (Pattern pattern : port.getCommandWhiteList()) {
      patterns.add(pattern.toString());
    }
    return patterns;
  }

  private boolean containsRegex(String regex) {
    return port.getCommandWhiteList().stream()
        .anyMatch(pattern -> pattern.toString().equals(regex));
  }
}
