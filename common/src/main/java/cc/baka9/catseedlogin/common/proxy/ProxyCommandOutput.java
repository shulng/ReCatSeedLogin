package cc.baka9.catseedlogin.common.proxy;

/** 管理命令的输出通道，把平台命令发送者抽象为纯文本输出。 */
public interface ProxyCommandOutput {

  void send(String message);
}
