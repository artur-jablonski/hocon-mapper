package hocon.mapper.example;

import com.typesafe.config.ConfigFactory;
import hocon.mapper.util.ValidationError;
import io.vavr.control.Validation;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ListConfigTest {
  @Test
  void validate() {
    var config = ConfigFactory.parseString("""
      config {
        list-of-objects = [{an-int = 10}, {an-int = 20}]
      }
      """);

    var expected = new ListConfig(List.of(new ListConfig.Model(10), new ListConfig.Model(20)));

    Validation<List<ValidationError>, ListConfig> validation =
      ListConfigHoconMapper.fromHocon(config, "config");
    assertThat(validation.isValid()).isTrue();
    assertThat(validation.get()).isEqualTo(expected);
  }
}
