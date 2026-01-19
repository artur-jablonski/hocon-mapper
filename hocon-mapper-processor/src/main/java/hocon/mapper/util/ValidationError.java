package hocon.mapper.util;

import lombok.Value;

@Value
public class ValidationError {
  String path;
  String message;

  @Override
  public String toString() {
    return path + ": " + message;
  }
}
