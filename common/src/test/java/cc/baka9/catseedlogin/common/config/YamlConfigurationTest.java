package cc.baka9.catseedlogin.common.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class YamlConfigurationTest {

  @Test
  @SuppressWarnings("unchecked")
  void getDataMapReturnsDeepImmutableSnapshot() {
    YamlConfiguration config = new YamlConfiguration(null);
    config.set("section.value", "one");

    Map<String, Object> snapshot = config.getDataMap();
    assertThrows(UnsupportedOperationException.class, () -> snapshot.put("other", "x"));
    Map<String, Object> section = (Map<String, Object>) snapshot.get("section");
    assertThrows(UnsupportedOperationException.class, () -> section.put("value", "two"));

    config.set("section.value", "changed");
    assertEquals("one", ((Map<String, Object>) snapshot.get("section")).get("value"));
    assertEquals("changed", config.getString("section.value"));
  }

  @Test
  @SuppressWarnings("unchecked")
  void getDataMapReturnsImmutableLists() {
    YamlConfiguration config = new YamlConfiguration(null);
    List<String> values = new ArrayList<>();
    values.add("first");
    config.set("items", values);

    List<Object> exposed = (List<Object>) config.getDataMap().get("items");
    assertThrows(UnsupportedOperationException.class, () -> exposed.add("second"));
  }
}
