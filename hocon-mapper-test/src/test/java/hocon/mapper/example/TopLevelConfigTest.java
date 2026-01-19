package hocon.mapper.example;

import com.typesafe.config.ConfigFactory;
import hocon.mapper.util.ValidationError;
import io.vavr.control.Validation;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class TopLevelConfigTest {
  @Test
  void validate() {
    var config = ConfigFactory.parseString("""
      config {
        nested1 {
          val1 = 1m
          val2 = 2m
        }
        nested2 {
          val1 = 3m
          val2 = 4m
        }
        second-level-nested {
          nested {
            val1 = 5m
            val2 = 6m
          }
        }
      }
      """);

    var expected = new TopLevelConfig(
      new TopLevelConfig.Nested(Duration.ofMinutes(1), Duration.ofMinutes(2)),
      new TopLevelConfig.Nested(Duration.ofMinutes(3), Duration.ofMinutes(4)),
      new TopLevelConfig.SecondLevelNested(
        new TopLevelConfig.Nested(Duration.ofMinutes(5), Duration.ofMinutes(6))));

    Validation<List<ValidationError>, TopLevelConfig> validation =
      TopLevelConfigHoconMapper.fromHocon(config, "config");
    assertThat(validation.isValid()).isTrue();
    assertThat(validation.get()).isEqualTo(expected);
  }

  @Test
  void explicitNull() {
    var config = ConfigFactory.parseString("""
      config {
        nested1 = null
        nested2 {
          val1 = 3m
          val2 = 4m
        }
        second-level-nested = null
      }
      """);

    var expected = new TopLevelConfig(
      null,
      new TopLevelConfig.Nested(Duration.ofMinutes(3), Duration.ofMinutes(4)),
      null);

    Validation<List<ValidationError>, TopLevelConfig> validation =
      TopLevelConfigHoconMapper.fromHocon(config, "config");
    assertThat(validation.isValid()).isTrue();
    assertThat(validation.get()).isEqualTo(expected);
  }
}
