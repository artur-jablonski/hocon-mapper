package hocon.mapper.example;

import com.typesafe.config.ConfigFactory;
import hocon.mapper.util.ValidationError;
import io.vavr.control.Validation;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class IgnoreMissingConfigTest {
  @Test
  void validateIgnoreMissingConfig() {
    var config = ConfigFactory.parseString("""
      config {
      }
      """);

    Validation<List<ValidationError>, IgnoreMissingConfig> validation =
      IgnoreMissingConfigHoconMapper.fromHocon(config, "config");
    assertThat(validation.isValid()).isTrue();
    assertThat(validation.get()).isEqualTo(
      new IgnoreMissingConfig(
        null,
        null
      ));
  }

  @Test
  void validateDoNotIgnoreMissingConfig() {
    var config = ConfigFactory.parseString("""
      config {
      }
      """);

    Validation<List<ValidationError>, DoNotIgnoreMissingConfig> validation =
      DoNotIgnoreMissingConfigHoconMapper.fromHocon(config, "config");
    assertThat(validation.isValid()).isFalse();
  }

}
