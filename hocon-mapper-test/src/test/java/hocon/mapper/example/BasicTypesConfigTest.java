package hocon.mapper.example;

import com.typesafe.config.ConfigFactory;
import hocon.mapper.util.ValidationError;
import io.vavr.control.Validation;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class BasicTypesConfigTest {
  @Test
  void validate() {
    var config = ConfigFactory.parseString("""
      config {
        a-string = "string"
        a-boolean = true
        an-int = 20
        a-double = 2.4
        a-duration = 2m
      }
      """);

    Validation<List<ValidationError>, BasicTypesConfig> validation =
      BasicTypesConfigHoconMapper.fromHocon(config, "config");
    assertThat(validation.isValid()).isTrue();
    assertThat(validation.get()).isEqualTo(
      new BasicTypesConfig(
        "string",
        20,
        2.4,
        java.time.Duration.ofMinutes(2),
        true
      ));
  }
}
