package hocon.mapper.example;

import hocon.mapper.processor.HoconMapper;
import lombok.Value;

@HoconMapper(ignoreMissingConfigs = true)
@Value
public class IgnoreMissingConfig {
  String aString;
  Nested nested;

  @Value
  public static class Nested {
    String anotherString;
  }
}
