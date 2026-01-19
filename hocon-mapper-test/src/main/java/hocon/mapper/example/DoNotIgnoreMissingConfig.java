package hocon.mapper.example;

import hocon.mapper.processor.HoconMapper;
import lombok.Value;

@HoconMapper(ignoreMissingConfigs = false)
@Value
public class DoNotIgnoreMissingConfig {
  String aString;
  Nested nested;

  @Value
  public static class Nested {
    String anotherString;
  }
}
