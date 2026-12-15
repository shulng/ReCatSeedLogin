package cc.baka9.catseedlogin.common.model;

/** 一条可点击 / 带悬浮提示的消息，由平台端口负责转成 adventure 或纯文本。 */
public final class MessageLine {
  private final String text;
  private final String copyText;
  private final String hoverText;

  public MessageLine(String text) {
    this(text, null, null);
  }

  public MessageLine(String text, String copyText, String hoverText) {
    this.text = text == null ? "" : text;
    this.copyText = copyText;
    this.hoverText = hoverText;
  }

  public String getText() {
    return text;
  }

  public String getCopyText() {
    return copyText;
  }

  public String getHoverText() {
    return hoverText;
  }
}
