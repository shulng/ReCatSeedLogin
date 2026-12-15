package cc.baka9.catseedlogin.common.config;

import java.util.List;
import java.util.Objects;

/**
 * 类型化配置键。
 *
 * <p>把“配置路径 + 默认值 + 读写方式”收敛为一个不可变对象：默认值只在 {@link ConfigKeys} 中声明一次，
 * 运行时读取与保存都通过同一个键完成，避免配置项在多个类中重复维护。
 *
 * @param <T> 配置值类型
 */
public final class ConfigKey<T> {

  private final String path;
  private final T defaultValue;
  private final ValueReader<T> reader;
  private final ValueWriter<T> writer;

  private ConfigKey(String path, T defaultValue, ValueReader<T> reader, ValueWriter<T> writer) {
    this.path = Objects.requireNonNull(path, "path");
    this.defaultValue = Objects.requireNonNull(defaultValue, "defaultValue");
    this.reader = Objects.requireNonNull(reader, "reader");
    this.writer = Objects.requireNonNull(writer, "writer");
  }

  public String path() {
    return path;
  }

  public T defaultValue() {
    return defaultValue;
  }

  /** 从配置树读取该键的值；配置缺失或类型不正确时返回默认值。 */
  public T read(YamlConfiguration config) {
    return config == null ? defaultValue : reader.read(config, path, defaultValue);
  }

  /** 写入配置树；传入 null 时写回默认值，避免产生空节点。 */
  public void write(YamlConfiguration config, T value) {
    if (config != null) {
      writer.write(config, path, value == null ? defaultValue : value);
    }
  }

  public static ConfigKey<Boolean> bool(String path, boolean defaultValue) {
    return new ConfigKey<>(
        path, defaultValue, YamlConfiguration::getBoolean, YamlConfiguration::set);
  }

  public static ConfigKey<Integer> integer(String path, int defaultValue) {
    return new ConfigKey<>(path, defaultValue, YamlConfiguration::getInt, YamlConfiguration::set);
  }

  public static ConfigKey<Long> longValue(String path, long defaultValue) {
    return new ConfigKey<>(path, defaultValue, YamlConfiguration::getLong, YamlConfiguration::set);
  }

  public static ConfigKey<String> string(String path, String defaultValue) {
    return new ConfigKey<>(
        path, defaultValue, YamlConfiguration::getString, YamlConfiguration::set);
  }

  public static ConfigKey<List<String>> stringList(String path, List<String> defaultValue) {
    return new ConfigKey<>(
        path,
        defaultValue,
        (config, keyPath, fallback) -> {
          // 显式写成空列表表示“清空”，只有路径缺失时才回退默认值。
          return config.contains(keyPath) ? config.getStringList(keyPath) : fallback;
        },
        YamlConfiguration::set);
  }

  @FunctionalInterface
  private interface ValueReader<T> {
    T read(YamlConfiguration config, String path, T defaultValue);
  }

  @FunctionalInterface
  private interface ValueWriter<T> {
    void write(YamlConfiguration config, String path, T value);
  }
}
