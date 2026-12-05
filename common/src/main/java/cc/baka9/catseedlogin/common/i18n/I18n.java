package cc.baka9.catseedlogin.common.i18n;

import cc.baka9.catseedlogin.common.config.ConfigConstants;
import java.io.File;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.text.MessageFormat;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.yaml.snakeyaml.Yaml;

public class I18n {
  private static final String LANGUAGES_FOLDER = "languages";
  private static final Pattern PLACEHOLDER = Pattern.compile("\\{([a-zA-Z][a-zA-Z0-9_.-]*)\\}");
  private static volatile I18n instance;

  private final File dataFolder;
  private final ResourceProvider resourceProvider;
  private final Map<String, Object> placeholders = new ConcurrentHashMap<>();
  private volatile Map<String, String> messages = new LinkedHashMap<>();
  private volatile String language = ConfigConstants.DEFAULT_LANGUAGE;
  private volatile Locale locale = Locale.forLanguageTag(ConfigConstants.DEFAULT_LANGUAGE);
  private volatile char colorChar = '&';

  public interface ResourceProvider {
    InputStream getResource(String name);
  }

  public I18n(File dataFolder, ResourceProvider resourceProvider) {
    this.dataFolder = dataFolder;
    this.resourceProvider = resourceProvider;
    instance = this;
  }

  public static I18n getInstance() {
    return instance;
  }

  public synchronized void setLocale(Locale value) {
    Locale selected =
        value == null || value.getLanguage().isEmpty()
            ? Locale.forLanguageTag(ConfigConstants.DEFAULT_LANGUAGE)
            : Locale.forLanguageTag(value.toLanguageTag());
    setLocale(selected.toLanguageTag());
  }

  public synchronized void setLocale(String value) {
    language =
        value == null || value.trim().isEmpty() ? ConfigConstants.DEFAULT_LANGUAGE : value.trim();
    locale = Locale.ROOT;
    messages = load(language);
  }

  public Locale getLocale() {
    return locale;
  }

  public String get(String key) {
    if (key == null) return null;
    String value = messages.get(key);
    return value == null ? key : translateColors(resolve(value));
  }

  public String get(String key, Object... args) {
    String value = get(key);
    if (value == null || args == null || args.length == 0) return value;
    try {
      Locale formatLocale = locale == Locale.ROOT ? Locale.getDefault() : locale;
      return new MessageFormat(value, formatLocale).format(args);
    } catch (IllegalArgumentException ignored) {
      return value;
    }
  }

  public String getOrDefault(String key, String fallback) {
    String value = messages.get(key);
    return value == null ? fallback : translateColors(resolve(value));
  }

  public void setPlaceholder(String key, Object value) {
    if (key != null && value != null) placeholders.put(key, value);
  }

  public void removePlaceholder(String key) {
    if (key != null) placeholders.remove(key);
  }

  public void clearPlaceholders() {
    placeholders.clear();
  }

  public String translateColors(String value) {
    return value == null ? null : value.replace(colorChar, '\u00A7');
  }

  public void setColorChar(char value) {
    colorChar = value;
  }

  public char getColorChar() {
    return colorChar;
  }

  public synchronized void reload() {
    messages = load(language);
  }

  public static String tr(String key) {
    return instance == null ? key : instance.get(key);
  }

  public static String tr(String key, Object... args) {
    return instance == null ? key : instance.get(key, args);
  }

  private Map<String, String> load(String selected) {
    Map<String, String> result = new LinkedHashMap<>();
    loadResource(ConfigConstants.DEFAULT_LANGUAGE, result);
    loadFile(ConfigConstants.DEFAULT_LANGUAGE, result);
    if (!ConfigConstants.DEFAULT_LANGUAGE.equals(selected)) {
      loadResource(selected, result);
      loadFile(selected, result);
    }
    return result;
  }

  private void loadResource(String name, Map<String, String> target) {
    if (name == null || name.isEmpty()) return;
    try (InputStream stream =
        resourceProvider.getResource(LANGUAGES_FOLDER + "/" + name + ".yml")) {
      if (stream != null) loadYaml(new InputStreamReader(stream, StandardCharsets.UTF_8), target);
    } catch (Exception ignored) {
    }
  }

  private void loadFile(String name, Map<String, String> target) {
    if (name == null || name.isEmpty()) return;
    File file = new File(new File(dataFolder, LANGUAGES_FOLDER), name + ".yml");
    if (!file.isFile()) return;
    try (Reader reader =
        new InputStreamReader(new java.io.FileInputStream(file), StandardCharsets.UTF_8)) {
      loadYaml(reader, target);
    } catch (Exception ignored) {
    }
  }

  @SuppressWarnings("unchecked")
  private void loadYaml(Reader reader, Map<String, String> target) {
    Object root = new Yaml().load(reader);
    if (root instanceof Map) flatten(target, "", (Map<String, Object>) root);
  }

  @SuppressWarnings("unchecked")
  private void flatten(Map<String, String> target, String prefix, Map<String, Object> values) {
    for (Map.Entry<String, Object> entry : values.entrySet()) {
      String key = prefix.isEmpty() ? entry.getKey() : prefix + "." + entry.getKey();
      if (entry.getValue() instanceof Map) {
        flatten(target, key, (Map<String, Object>) entry.getValue());
      } else if (entry.getValue() != null) {
        target.put(key, String.valueOf(entry.getValue()));
      }
    }
  }

  private String resolve(String value) {
    Matcher matcher = PLACEHOLDER.matcher(value);
    StringBuffer result = new StringBuffer();
    while (matcher.find()) {
      Object replacement = placeholders.get(matcher.group(1));
      matcher.appendReplacement(
          result,
          Matcher.quoteReplacement(
              replacement == null ? matcher.group(0) : String.valueOf(replacement)));
    }
    matcher.appendTail(result);
    return result.toString();
  }
}
