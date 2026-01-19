package hocon.mapper.example;

import hocon.mapper.processor.HoconMapper;
import lombok.Value;

import java.time.Duration;


@HoconMapper
@Value
public class TopLevelConfig {
  Nested nested1;
  Nested nested2;
  SecondLevelNested secondLevelNested;

  @Value
  public static class Nested {
    Duration val1;
    Duration val2;
  }

  @Value
  public static class SecondLevelNested {
    Nested nested;
  }
}
