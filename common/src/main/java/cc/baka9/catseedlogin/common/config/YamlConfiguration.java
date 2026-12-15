package cc.baka9.catseedlogin.common.config;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import org.yaml.snakeyaml.DumperOptions;
import org.yaml.snakeyaml.Yaml;

public class YamlConfiguration {

  private final Yaml yaml;
  private final Yaml yamlDumper;
  private Map<String, Object> data = new HashMap<>();
  private final File file;

  public YamlConfiguration(File file) {
    this.file = file;
    this.yaml = new Yaml();
    this.yamlDumper = createDumper();
  }

  private static Yaml createDumper() {
    DumperOptions options = new DumperOptions();
    options.setDefaultFlowStyle(DumperOptions.FlowStyle.BLOCK);
    options.setPrettyFlow(true);
    options.setIndent(2);
    options.setAllowUnicode(true);
    options.setSplitLines(true);
    options.setLineBreak(DumperOptions.LineBreak.UNIX);
    return new Yaml(options);
  }

  public static YamlConfiguration loadConfiguration(File file) {
    YamlConfiguration config = new YamlConfiguration(file);
    if (file != null && file.exists()) {
      try {
        config.load();
      } catch (IOException e) {
        e.printStackTrace();
      }
    }
    return config;
  }

  @SuppressWarnings("unchecked")
  public void load() throws IOException {
    if (file != null && file.exists()) {
      try (InputStreamReader reader =
          new InputStreamReader(new FileInputStream(file), StandardCharsets.UTF_8)) {
        Object loaded = yaml.load(reader);
        if (loaded instanceof Map) {
          this.data = (Map<String, Object>) loaded;
        }
      }
    }
  }

  public void loadFromResource(InputStream inputStream) {
    if (inputStream != null) {
      try (InputStreamReader reader = new InputStreamReader(inputStream, StandardCharsets.UTF_8)) {
        @SuppressWarnings("unchecked")
        Object loaded = yaml.load(reader);
        if (loaded instanceof Map) {
          this.data = new HashMap<>((Map<String, Object>) loaded);
        }
      } catch (IOException e) {
        e.printStackTrace();
      }
    }
  }

  public void save() throws IOException {
    if (file == null) return;
    if (file.getParentFile() != null && !file.getParentFile().exists()) {
      file.getParentFile().mkdirs();
    }
    try (Writer writer =
        new OutputStreamWriter(new FileOutputStream(file), StandardCharsets.UTF_8)) {
      yamlDumper.dump(data, writer);
    }
  }

  /** 返回配置树的只读快照；调用方无法通过返回的 Map 修改内部数据。 */
  public Map<String, Object> getDataMap() {
    @SuppressWarnings("unchecked")
    Map<String, Object> snapshot = (Map<String, Object>) immutableValue(data);
    return snapshot;
  }

  /** 同包配置管理代码使用的内部可变视图；外部调用方应使用 {@link #getDataMap()}。 */
  Map<String, Object> internalData() {
    return data;
  }

  private static Object immutableValue(Object value) {
    if (value instanceof Map) {
      Map<String, Object> copy = new LinkedHashMap<>();
      for (Map.Entry<?, ?> entry : ((Map<?, ?>) value).entrySet()) {
        copy.put(String.valueOf(entry.getKey()), immutableValue(entry.getValue()));
      }
      return Collections.unmodifiableMap(copy);
    }
    if (value instanceof List) {
      List<Object> copy = new ArrayList<>();
      for (Object item : (List<?>) value) {
        copy.add(immutableValue(item));
      }
      return Collections.unmodifiableList(copy);
    }
    return value;
  }

  @SuppressWarnings("unchecked")
  public boolean getBoolean(String path, boolean defaultValue) {
    Object value = get(path);
    if (value instanceof Boolean) {
      return (Boolean) value;
    }
    if (value instanceof String) {
      return Boolean.parseBoolean((String) value);
    }
    return defaultValue;
  }

  private <T> T parseNumeric(
      String path,
      T defaultValue,
      java.util.function.Function<Number, T> numberFn,
      java.util.function.Function<String, T> stringFn) {
    Object value = getNumeric(path);
    if (value == null) return defaultValue;
    if (value instanceof Number) return numberFn.apply((Number) value);
    try {
      return stringFn.apply((String) value);
    } catch (NumberFormatException e) {
      return defaultValue;
    }
  }

  private Object getNumeric(String path) {
    Object value = get(path);
    if (value instanceof Number) return value;
    if (value instanceof String) return value;
    return null;
  }

  public int getInt(String path, int defaultValue) {
    return parseNumeric(path, defaultValue, Number::intValue, Integer::parseInt);
  }

  public long getLong(String path, long defaultValue) {
    return parseNumeric(path, defaultValue, Number::longValue, Long::parseLong);
  }

  public double getDouble(String path, double defaultValue) {
    return parseNumeric(path, defaultValue, Number::doubleValue, Double::parseDouble);
  }

  @SuppressWarnings("unchecked")
  public String getString(String path, String defaultValue) {
    Object value = get(path);
    return value != null ? String.valueOf(value) : defaultValue;
  }

  public String getString(String path) {
    return getString(path, "");
  }

  @SuppressWarnings("unchecked")
  public List<String> getStringList(String path) {
    Object value = get(path);
    if (value instanceof List) {
      return ((List<?>) value)
          .stream().map(String::valueOf).collect(java.util.stream.Collectors.toList());
    }
    return Collections.emptyList();
  }

  public void set(String path, Object value) {
    setNestedValue(data, path.split("\\."), 0, value);
  }

  public boolean contains(String path) {
    return get(path) != null;
  }

  @SuppressWarnings("unchecked")
  public Object get(String path) {
    try {
      String[] parts = path.split("\\.");
      Map<String, Object> current = data;
      for (int i = 0; i < parts.length - 1; i++) {
        Object next = current.get(parts[i]);
        if (!(next instanceof Map)) {
          return null;
        }
        current = (Map<String, Object>) next;
      }
      return current.get(parts[parts.length - 1]);
    } catch (Exception e) {
      return null;
    }
  }

  @SuppressWarnings("unchecked")
  private void setNestedValue(Map<String, Object> map, String[] keys, int index, Object value) {
    try {
      if (index == keys.length - 1) {
        if (value == null) {
          map.remove(keys[index]);
        } else {
          map.put(keys[index], value);
        }
        return;
      }
      Object next = map.computeIfAbsent(keys[index], k -> new HashMap<>());
      if (!(next instanceof Map)) {
        next = new HashMap<>();
        map.put(keys[index], next);
      }
      setNestedValue((Map<String, Object>) next, keys, index + 1, value);
    } catch (Exception e) {
      // ignore
    }
  }

  public File getFile() {
    return file;
  }
}
