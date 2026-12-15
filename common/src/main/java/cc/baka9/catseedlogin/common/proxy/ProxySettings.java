package cc.baka9.catseedlogin.common.proxy;

import java.util.List;
import java.util.regex.Pattern;

/** 代理端登录门禁所需的配置视图，由平台适配器从各自配置管理器读取后注入。 */
public interface ProxySettings {

  /** 登录服务器名称，未登录玩家会被引导到该服务器。 */
  String getLoginServerName();

  /** 登录前允许执行的命令白名单，正则表达式匹配带前导 "/" 的完整命令行。 */
  List<Pattern> getCommandWhiteList();

  /** 玩家进入登录服务器后补发 keep-alive 的延迟毫秒数，0 表示立即执行。 */
  long getKeepAliveDelayMillis();

  /**
   * 玩家直接切换到登录服务器时是否异步补一次登录确认。
   *
   * <p>默认关闭：BungeeCord 的切换事件本身就是进入登录服的同步路径，不需要额外的后端请求；Velocity 在
   * {@code ServerPreConnectEvent} 阶段拿不到后端会话，需要异步确认后回填，因此由它覆盖为 true。
   */
  default boolean refreshSessionOnLoginServerConnect() {
    return false;
  }
}
