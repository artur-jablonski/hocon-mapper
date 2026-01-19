package hocon.mapper.example;

import hocon.mapper.processor.HoconMapper;
import lombok.Value;

import java.util.List;

@HoconMapper
@Value
public class ListConfig {
  List<Model> listOfObjects;

  @Value
  public static class Model {
    Integer anInt;
  }
}
