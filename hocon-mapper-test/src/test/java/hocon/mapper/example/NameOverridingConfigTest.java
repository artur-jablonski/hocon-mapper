package hocon.mapper.example;

import com.typesafe.config.ConfigFactory;
import hocon.mapper.util.ValidationError;
import io.vavr.control.Validation;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class NameOverridingConfigTest {
  @Test
  void validate() {
    var config = ConfigFactory.parseString("""
      config {
        CONFIG_ITEM = "value"
      }
      """);

    var expected = new NameOverrideConfig("value");

    Validation<List<ValidationError>, NameOverrideConfig> validation =
      NameOverrideConfigHoconMapper.fromHocon(config, "config");
    assertThat(validation.isValid()).isTrue();
    assertThat(validation.get()).isEqualTo(expected);
  }
}
