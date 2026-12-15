package cc.baka9.catseedlogin.bukkit.application;

import cc.baka9.catseedlogin.common.i18n.MessageKey;
import cc.baka9.catseedlogin.common.i18n.MessageResolver;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/** 登录前命令白名单管理子命令应用服务。 */
public final class AdminWhitelistApplicationService {
  private final Port port;
  private final MessageResolver messageResolver;

  public AdminWhitelistApplicationService(Port port, MessageResolver messageResolver) {
    this.port = port;
    this.messageResolver = messageResolver;
  }

  /** 白名单命令用例依赖的配置端口。 */
  public interface Port {
    List<Pattern> getCommandWhiteList();

    void setCommandWhiteList(List<String> patterns);

    void reload();
  }

  public boolean info(MessageSink sender) {
    sender.sendMessage(messageResolver.resolve(MessageKey.ADMIN_COMMAND_WHITELIST_INFO));
    port.getCommandWhiteList().forEach(pattern -> sender.sendMessage(pattern.toString()));
    return true;
  }

  public boolean add(MessageSink sender, String regex) {
    Pattern.compile(regex);
    if (containsRegex(regex)) {
      sender.sendMessage(
          messageResolver.resolve(MessageKey.ADMIN_COMMAND_WHITELIST_ALREADY_EXISTS, regex));
      return true;
    }
    List<String> patterns = currentPatterns();
    patterns.add(regex);
    port.setCommandWhiteList(patterns);
    port.reload();
    sender.sendMessage(messageResolver.resolve(MessageKey.ADMIN_COMMAND_WHITELIST_ADDED, regex));
    return true;
  }

  public boolean delete(MessageSink sender, String regex) {
    if (containsRegex(regex)) {
      List<String> patterns = currentPatterns();
      patterns.removeIf(pattern -> pattern.equals(regex));
      port.setCommandWhiteList(patterns);
      port.reload();
      sender.sendMessage(
          messageResolver.resolve(MessageKey.ADMIN_COMMAND_WHITELIST_REMOVED, regex));
    } else {
      sender.sendMessage(
          messageResolver.resolve(MessageKey.ADMIN_COMMAND_WHITELIST_NOT_EXISTS, regex));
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
