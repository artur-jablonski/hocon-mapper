package hocon.mapper.example;

import hocon.mapper.processor.HoconMapper;
import lombok.Value;

import java.time.Duration;

@HoconMapper
@Value
public class BasicTypesConfig {
  String aString;
  Integer anInt;
  Double aDouble;
  Duration aDuration;
  Boolean aBoolean;
}
