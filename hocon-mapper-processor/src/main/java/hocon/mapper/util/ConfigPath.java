package hocon.mapper.util;

import io.vavr.collection.Seq;
import lombok.Value;

@Value
public class ConfigPath {
  Seq<String> keys;

  public ConfigPath descend(String key) {
    return new ConfigPath(keys.append(key));
  }

  public static ConfigPath empty() {
    return new ConfigPath(io.vavr.collection.List.empty());
  }

  public String toString() {
    return keys.mkString(".");
  }
}