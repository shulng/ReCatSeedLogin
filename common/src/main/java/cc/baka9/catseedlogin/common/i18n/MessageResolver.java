package cc.baka9.catseedlogin.common.i18n;

/** 根据所属插件的语言资源解析消息。 */
@FunctionalInterface
public interface MessageResolver {
  /** 解析消息键，并在模板中应用可选参数。 */
  String resolve(MessageKey key, Object... arguments);
}
