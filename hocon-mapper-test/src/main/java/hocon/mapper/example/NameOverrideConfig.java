package hocon.mapper.example;

import hocon.mapper.processor.HoconMapper;
import hocon.mapper.processor.HoconName;
import lombok.Value;

@HoconMapper
@Value
public class NameOverrideConfig {
  @HoconName("CONFIG_ITEM")
  String configItem;
}
