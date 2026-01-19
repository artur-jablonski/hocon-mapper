package hocon.mapper.util;

import com.typesafe.config.Config;
import lombok.Value;

@Value
public class ConfigContext {
  ConfigPath configPath;
  Config config;
  Boolean ignoreMissingConfigs;

  public ConfigContext descend(String key) {
    return new ConfigContext(configPath.descend(key), config.getConfig(key),
      ignoreMissingConfigs);
  }

  public static ConfigContext of(Config config, String key) {
    return of(config, key, false);
  }

  public static ConfigContext of(Config config, String key,
                                 Boolean ignoreMissingConfigs) {
    return new ConfigContext(ConfigPath.empty().descend(key),
      config.getConfig(key), ignoreMissingConfigs);
  }

}
