package hocon.mapper.util;

import com.typesafe.config.ConfigException;
import io.vavr.collection.Seq;
import io.vavr.control.Try;
import io.vavr.control.Validation;

import java.time.Duration;
import java.util.List;
import java.util.function.Function;

public class Util {
  public static Validation<Seq<ValidationError>, Seq<Object>> combine(Validation<Seq<ValidationError>, ?> v, Validation<Seq<ValidationError>, Seq<Object>> acc) {
    Validation<Seq<Seq<ValidationError>>, ?> v1 =
      v.mapError(io.vavr.collection.List::of);

    return acc.ap(v1.flatMap(o -> Validation.<Seq<Seq<ValidationError>>,
        Function<Seq<Object>, Seq<Object>>>valid(s -> s.append(o))))
      .mapError(e -> e.flatMap(Function.identity()));
  }

  public static Validation<Seq<ValidationError>, String> validateString(ConfigContext configCtx, String key) {
    return toValidation(Try.of(() -> configCtx.getConfig().getString(key)),
      configCtx, key);
  }

  public static Validation<Seq<ValidationError>, Integer> validateInteger(ConfigContext configCtx, String key) {
    return toValidation(Try.of(() -> configCtx.getConfig().getInt(key)),
      configCtx, key);
  }

  public static Validation<Seq<ValidationError>, Boolean> validateBoolean(ConfigContext configCtx, String key) {
    return toValidation(Try.of(() -> configCtx.getConfig().getBoolean(key)),
      configCtx, key);
  }

  public static Validation<Seq<ValidationError>, Duration> validateDuration(ConfigContext configCtx, String key) {
    return toValidation(Try.of(() -> configCtx.getConfig().getDuration(key)),
      configCtx, key);
  }

  public static Validation<Seq<ValidationError>, Double> validateDouble(ConfigContext configCtx, String key) {
    return toValidation(Try.of(() -> configCtx.getConfig().getDouble(key)),
      configCtx, key);
  }

  public static Validation<Seq<ValidationError>, ConfigContext> validateConfig(ConfigContext configCtx, String key) {
    return toValidation(Try.of(() -> configCtx.getConfig().getIsNull(key) ?
      null : configCtx.descend(key)), configCtx, key);
  }

  public static Validation<Seq<ValidationError>, List<String>> validateStringList(ConfigContext configCtx, String key) {
    return toValidation(Try.of(() -> configCtx.getConfig().getStringList(key)), configCtx, key);
  }

  public static Validation<Seq<ValidationError>, List<Integer>> validateIntegerList(ConfigContext configCtx, String key) {
    return toValidation(Try.of(() -> configCtx.getConfig().getIntList(key)),
      configCtx, key);
  }

  public static Validation<Seq<ValidationError>, List<Boolean>> validateBooleanList(ConfigContext configCtx, String key) {
    return toValidation(Try.of(() -> configCtx.getConfig().getBooleanList(key)), configCtx, key);
  }

  public static Validation<Seq<ValidationError>, List<Duration>> validateDurationList(ConfigContext configCtx, String key) {
    return toValidation(Try.of(() -> configCtx.getConfig().getDurationList(key)), configCtx, key);
  }

  public static Validation<Seq<ValidationError>, List<Double>> validateDoubleList(ConfigContext configCtx, String key) {
    return toValidation(Try.of(() -> configCtx.getConfig().getDoubleList(key)), configCtx, key);
  }

  public static <T> Validation<Seq<ValidationError>, List<T>> validateObjectList(ConfigContext configCtx, String key, Function<ConfigContext, Validation<Seq<ValidationError>,
    T>> mapper) {
    return toValidation(Try.of(() -> configCtx.getConfig().getConfigList(key)), configCtx, key)
      .flatMap(l -> io.vavr.collection.List.ofAll(l)
        .zipWithIndex()
        .map(t -> new ConfigContext(configCtx.getConfigPath().descend(key +
          "[" + t._2 + "]"), t._1, configCtx.getIgnoreMissingConfigs()))
        .map(mapper)
        .foldLeft(Validation.<Seq<ValidationError>, Seq<T>>valid(io.vavr.collection.List.empty()),
          (acc, v) -> {
            if (acc.isValid()) {
              if (v.isValid()) {
                return acc.map(l1 -> l1.append(v.get()));
              } else {
                return Validation.invalid(v.getError());
              }
            } else {
              if (v.isValid()) {
                return acc;
              } else {
                return acc.mapError(s -> s.appendAll(v.getError()));
              }
            }
          }))
      .map(Seq::toJavaList);
  }

  private static <T> Validation<Seq<ValidationError>, T> toValidation(Try<T> tryV, ConfigContext configCtx, String key) {
    return (configCtx.getIgnoreMissingConfigs() ?
      tryV.recover(ConfigException.Missing.class, (T) null) : tryV)
      .toValidation()
      .mapError(t -> mapThrowableToValidationError(configCtx.getConfigPath().descend(key), t))
      .mapError(io.vavr.collection.List::of);
  }

  private static ValidationError mapThrowableToValidationError(ConfigPath configPath, Throwable throwable) {
    return new ValidationError(configPath.toString(), throwable.getMessage());
  }
}
