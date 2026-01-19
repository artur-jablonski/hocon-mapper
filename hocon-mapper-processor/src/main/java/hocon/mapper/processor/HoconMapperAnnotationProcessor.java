package hocon.mapper.processor;

import com.google.auto.service.AutoService;
import com.palantir.javapoet.ClassName;
import com.palantir.javapoet.CodeBlock;
import com.palantir.javapoet.JavaFile;
import com.palantir.javapoet.MethodSpec;
import com.palantir.javapoet.ParameterizedTypeName;
import com.palantir.javapoet.TypeSpec;
import com.typesafe.config.Config;
import hocon.mapper.util.ConfigContext;
import hocon.mapper.util.Util;
import hocon.mapper.util.ValidationError;
import io.vavr.Tuple;
import io.vavr.Tuple2;
import io.vavr.collection.Seq;
import io.vavr.control.Option;
import io.vavr.control.Validation;
import lombok.AllArgsConstructor;
import lombok.SneakyThrows;

import javax.annotation.processing.AbstractProcessor;
import javax.annotation.processing.Processor;
import javax.annotation.processing.RoundEnvironment;
import javax.annotation.processing.SupportedAnnotationTypes;
import javax.annotation.processing.SupportedSourceVersion;
import javax.lang.model.SourceVersion;
import javax.lang.model.element.Element;
import javax.lang.model.element.ElementKind;
import javax.lang.model.element.Modifier;
import javax.lang.model.element.TypeElement;
import javax.lang.model.type.DeclaredType;
import javax.tools.Diagnostic;
import java.io.IOException;
import java.util.Set;

@SupportedAnnotationTypes("hocon.mapper.processor.HoconMapper")
@SupportedSourceVersion(SourceVersion.RELEASE_17)
@AutoService(Processor.class)
public class HoconMapperAnnotationProcessor extends AbstractProcessor {

  @Override
  public boolean process(Set<? extends TypeElement> annotations,
                         RoundEnvironment roundEnv) {


    for (TypeElement annotation : annotations) {
      Set<? extends Element> annotatedElements
        = roundEnv.getElementsAnnotatedWith(annotation);

      annotatedElements.forEach(element -> {
        TypeElement typeElement = (TypeElement) element;

        var ignoreMissingConfigs =
          element.getAnnotation(HoconMapper.class).ignoreMissingConfigs();

        processingEnv.getMessager().printMessage(Diagnostic.Kind.NOTE,
          String.format("Generating Hocon Mapper for %s. " +
              "IgnoringMissingConfig = [%s].",
            typeElement.getQualifiedName(),
            ignoreMissingConfigs));

        var javaFie = generate(typeElement, ignoreMissingConfigs);

        try {
          javaFie.writeTo(processingEnv.getFiler());
        } catch (IOException e) {
          throw new RuntimeException(e);
        }
      });

    }
    return true;
  }

  @AllArgsConstructor
  private static class MapperRegistry {
    private final ClassName outerClassName;
    private final io.vavr.collection.Map<String, TypeSpec> mappers;

    public static MapperRegistry empty(ClassName outerClassName) {
      return new MapperRegistry(outerClassName,
        io.vavr.collection.HashMap.empty());
    }

    public MapperRegistry add(String name, TypeSpec typeSpec) {
      return new MapperRegistry(outerClassName, mappers.put(name, typeSpec));
    }

    public Option<TypeSpec> getMapper(String name) {
      return mappers.get(name);
    }

    public Seq<TypeSpec> getMappers() {
      return mappers.values();
    }

    public ClassName getValidatorClassName(TypeElement target) {
      return getValidatorClassName(ClassName.get(target).canonicalName()
        .replace(".", "_") + "HoconMapper");
    }

    public ClassName getValidatorClassName(String name) {
      return outerClassName.nestedClass(name);
    }

  }


  @SneakyThrows
  private JavaFile generate(TypeElement modelType,
                            Boolean ignoreMissingConfigs) {
    ClassName modelTypeClassName = ClassName.get(modelType);
    ClassName validatorTopClassName =
      ClassName.get(modelTypeClassName.packageName(),
        modelTypeClassName.simpleName() + "HoconMapper");
    var mapperRegistry =
      generateMapper(MapperRegistry.empty(validatorTopClassName), modelType,
        ignoreMissingConfigs);
    var validatorTypeSpec =
      mapperRegistry.getMapper(modelType.getQualifiedName().toString())
        .getOrElseThrow(() -> new RuntimeException("Mapper not found"));

    MethodSpec fromHocon = MethodSpec.methodBuilder("fromHocon")
      .addModifiers(Modifier.PUBLIC, Modifier.STATIC)
      .returns(
        ParameterizedTypeName.get(
          ClassName.get(Validation.class),
          ParameterizedTypeName.get(ClassName.get(java.util.List.class),
            ClassName.get(ValidationError.class)),
          ClassName.get(modelType)))
      .addParameter(Config.class, "config")
      .addParameter(String.class, "key")
      .addStatement("return $T.fromHocon(ConfigContext.of(config, key, $L))" +
          ".mapError(Seq::toJavaList)",
        validatorTopClassName.nestedClass(validatorTypeSpec.name()),
        ignoreMissingConfigs)
      .build();


    TypeSpec validator = TypeSpec.classBuilder(validatorTopClassName)
      .addModifiers(Modifier.PUBLIC, Modifier.FINAL)
      .addTypes(mapperRegistry.getMappers())
      .addMethod(fromHocon)
      .build();


    return JavaFile.builder(modelTypeClassName.packageName(), validator)
      .addStaticImport(Util.class,
        "combine",
        "validateBoolean",
        "validateConfig",
        "validateDuration",
        "validateInteger",
        "validateDouble",
        "validateString",
        "validateConfig",
        "validateBooleanList",
        "validateDurationList",
        "validateIntegerList",
        "validateDoubleList",
        "validateStringList",
        "validateObjectList")
      .build();
  }


  private MapperRegistry generateMapper(MapperRegistry mapperRegistry,
                                        TypeElement modelType,
                                        Boolean ignoreMissingConfigs) {
    var type = mapperRegistry.getValidatorClassName(modelType);

    var res = fromHocon(mapperRegistry, modelType, ignoreMissingConfigs);
    return res._2.add(
      modelType.getQualifiedName().toString(),
      TypeSpec.classBuilder(type)
        .addModifiers(Modifier.PRIVATE, Modifier.STATIC)
        .addMethod(res._1)
        .build());
  }

  private Tuple2<MethodSpec, MapperRegistry> fromHocon(
    MapperRegistry mapperRegistry,
    TypeElement modelType,
    Boolean ignoreMissingConfigs) {
    var methodSpecBuilder =
      MethodSpec.methodBuilder("fromHocon")
        .addModifiers(Modifier.PUBLIC, Modifier.STATIC)
        .returns(
          ParameterizedTypeName.get(
            ClassName.get(Validation.class),
            ParameterizedTypeName.get(ClassName.get(Seq.class),
              ClassName.get(ValidationError.class)),
            ClassName.get(modelType)))
        .addParameter(ConfigContext.class, "configCtx")
        .addStatement(ignoreMissingConfigs ? CodeBlock.of("if(configCtx == " +
          "null) {return Validation.valid(null);}") :
          CodeBlock.builder().build())
        .addStatement("Validation<Seq<ValidationError>, Seq<Object>> acc = " +
          "Validation.valid(io.vavr.collection.List.empty())");


    MapperRegistry updatedMapperRegistry =
      io.vavr.collection.List.ofAll(modelType
          .getEnclosedElements()
          .stream()
          .filter(e -> e.getKind() == ElementKind.FIELD))
        .foldLeft(mapperRegistry,
          (mr, e) -> {
            var hoconName = getHoconName(e);
            var nestedModelType =
              (TypeElement) ((DeclaredType) e.asType()).asElement();
            var nestedModelTypeStr =
              nestedModelType.getQualifiedName().toString();

            return switch (nestedModelTypeStr) {
              case "java.lang.String" -> {
                methodSpecBuilder.addStatement("acc = combine(validateString" +
                  "(configCtx, $S), acc)", hoconName);
                yield mr;
              }
              case "java.lang.Integer" -> {
                methodSpecBuilder.addStatement("acc = combine(validateInteger" +
                  "(configCtx, $S), acc)", hoconName);
                yield mr;
              }
              case "java.lang.Double" -> {
                methodSpecBuilder.addStatement("acc = combine(validateDouble" +
                  "(configCtx, $S), acc)", hoconName);
                yield mr;
              }
              case "java.lang.Boolean" -> {
                methodSpecBuilder.addStatement("acc = combine(validateBoolean" +
                  "(configCtx, $S), acc)", hoconName);
                yield mr;
              }
              case "java.time.Duration" -> {
                methodSpecBuilder.addStatement("acc = combine" +
                  "(validateDuration" +
                  "(configCtx, $S), acc)", hoconName);
                yield mr;
              }
              case "java.util.List" -> {
                var typeArg =
                  ((DeclaredType) (e.asType())).getTypeArguments().get(0);
                var typeArgElement =
                  (TypeElement) processingEnv.getTypeUtils().asElement(typeArg);
                var typeArgStr = typeArgElement.getQualifiedName().toString();
                yield switch (typeArgStr) {
                  case "java.lang.String" -> {
                    methodSpecBuilder.addStatement("acc = combine" +
                      "(validateStringList(configCtx, $S), acc)", hoconName);
                    yield mr;
                  }
                  case "java.lang.Integer" -> {
                    methodSpecBuilder.addStatement("acc = combine" +
                      "(validateIntegerList(configCtx, $S), acc)", hoconName);
                    yield mr;
                  }
                  case "java.lang.Double" -> {
                    methodSpecBuilder.addStatement("acc = combine" +
                      "(validateDoubleList(configCtx, $S), acc)", hoconName);
                    yield mr;
                  }
                  case "java.lang.Boolean" -> {
                    methodSpecBuilder.addStatement("acc = combine" +
                      "(validateBooleanList(configCtx, $S), acc)", hoconName);
                    yield mr;
                  }
                  case "java.time.Duration" -> {
                    methodSpecBuilder.addStatement("acc = combine" +
                      "(validateDurationList(configCtx, $S), acc)", hoconName);
                    yield mr;
                  }
                  default -> Option.of(mr)
                    .map(m ->
                      m.getMapper(typeArgStr)
                        .fold(() -> generateMapper(m, typeArgElement,
                            ignoreMissingConfigs),
                          __ -> m))
                    .peek(m -> m.getMapper(typeArgStr)
                      .forEach(ts -> methodSpecBuilder.addStatement("acc = " +
                          "combine(validateObjectList(configCtx, $S, " +
                          "$T::fromHocon), " +
                          "acc)",
                        hoconName,
                        m.getValidatorClassName(ts.name()))))
                    .getOrElseThrow(() -> new RuntimeException("Unexpected " +
                      "exception"));
                };
              }
              default -> Option.of(mr)
                .map(m ->
                  m.getMapper(nestedModelTypeStr)
                    .fold(() -> generateMapper(m, nestedModelType,
                        ignoreMissingConfigs),
                      __ -> m))
                .peek(m ->
                  m.getMapper(nestedModelTypeStr)
                    .forEach(ts -> methodSpecBuilder.addStatement("acc = " +
                        "combine(validateConfig(configCtx, $S).flatMap(c -> c" +
                        " " +
                        "== null ? " +
                        "Validation.valid(null) : $T.fromHocon(c)), " +
                        "acc)",
                      hoconName,
                      m.getValidatorClassName(ts.name()))))
                .getOrElseThrow(() -> new RuntimeException("Unexpected " +
                  "exception"));
            };
          });


    //todo what about order of declared fields vs order of args constructor.
    // Will this always work?
    var returnStatement =
      io.vavr.collection.List.ofAll(modelType
          .getEnclosedElements()
          .stream()
          .filter(e -> e.getKind() == ElementKind.FIELD)
          .map(f -> ((TypeElement) ((DeclaredType) f.asType()).asElement()).getQualifiedName()))
        .iterator()
        .zipWithIndex()
        .map((t) -> String.format("(%s) s.get(%d)", t._1, t._2))
        .mkString(
          String.format("return acc.map(s -> new %s(",
            modelType.getQualifiedName()),
          ",\n",
          "))");

    methodSpecBuilder.addStatement(returnStatement);
    return Tuple.of(methodSpecBuilder.build(), updatedMapperRegistry);
  }

  private String getHoconName(Element element) {
    return Option.of(element.getAnnotation(HoconName.class))
      .map(HoconName::value)
      .getOrElse(() -> camelToKebabCase(element.getSimpleName().toString()));
  }

  private String camelToKebabCase(String str) {
    return str.replaceAll("([a-z0-9])([A-Z])", "$1-$2").toLowerCase();
  }

}
