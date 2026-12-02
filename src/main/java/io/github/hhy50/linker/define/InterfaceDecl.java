package io.github.hhy50.linker.define;

import io.github.hhy50.linker.annotations.ImportStatic;
import io.github.hhy50.linker.annotations.Runtime;
import io.github.hhy50.linker.annotations.Typed;
import io.github.hhy50.linker.exceptions.VerifyException;
import io.github.hhy50.linker.generate.builtin.SetTargetProvider;
import io.github.hhy50.linker.util.AnnotationUtils;
import io.github.hhy50.linker.util.StringUtil;

import java.lang.annotation.Annotation;
import java.lang.reflect.Method;
import java.util.*;
import java.util.stream.Stream;

/**
 * 接口声明：linker 接口类本身 + 类级注解（@Typed、@Runtime.Static、@ImportStatic），以及绑定时依赖的目标类信息。
 */
public class InterfaceDecl {

    /**
     *
     */
    private final java.lang.Class<?> interfaceClass;

    private final List<Annotation> annotations = new ArrayList<>();

    /**
     * The Typed token.
     */
    protected final Map<String, String> typedToken = new HashMap<>();

    /**
     * The constant staticToken.
     */
    protected final Map<String, Boolean> staticToken = new HashMap<>();

    /**
     * 类级 @ImportStatic
     */
    private ImportStatic importStatic;

    private final boolean runtime;

    private final Class<?> targetClass;

    /**
     * Instantiates a new Interface decl.
     *
     * @param define      the define
     * @param targetClass the target class
     */
    public InterfaceDecl(Class<?> define, Class<?> targetClass) {
        this.interfaceClass = define;
        this.runtime = AnnotationUtils.isRuntime(define)
                || SetTargetProvider.class.isAssignableFrom(define)
                || define == Object.class;
        this.targetClass = targetClass;
        for (Annotation anno : define.getDeclaredAnnotations()) {
            addAnnotation(anno);
        }
    }

    /**
     * Add annotation.
     *
     * @param annotation the annotation
     */
    public void addAnnotation(Annotation annotation) {
        if (annotation instanceof Typed) {
            Typed typed = (Typed) annotation;
            String type = this.typedToken.put(typed.name(), typed.value());
            if (type != null && !type.equals(typed.value())) {
                throw new VerifyException(
                        "@Typed of field '" + typed.name() + "' defined twice is inconsistent");
            }
            this.annotations.add(annotation);
        }
        if (annotation instanceof io.github.hhy50.linker.annotations.Runtime.Static) {
            io.github.hhy50.linker.annotations.Runtime.Static staticAnno = (Runtime.Static) annotation;
            for (String s : staticAnno.name()) {
                Boolean isStatic = this.staticToken.put(s, staticAnno.value());
                if (isStatic != null && !isStatic.equals(staticAnno.value())) {
                    throw new VerifyException("@Static of field '" + s + "' defined twice is inconsistent");
                }
            }
            this.annotations.add(annotation);
        }
        if (annotation instanceof ImportStatic) {
            this.importStatic = (ImportStatic) annotation;
            this.annotations.add(annotation);
        }
    }

    /**
     * Gets define class.
     *
     * @return the interface class
     */
    public Class<?> getDefineClass() {
        return interfaceClass;
    }

    /**
     * Gets class level import static.
     *
     * @return the import static
     */
    public ImportStatic getImportStatic() {
        return importStatic;
    }

    /**
     * Is runtime boolean.
     *
     * @return the boolean
     */
    public boolean isRuntime() {
        return this.runtime;
    }

    /**
     * Gets methods.
     *
     * @return the methods
     */
    public List<Method> getMethods() {
        return Arrays.asList(interfaceClass.getMethods());
    }

    /**
     * Gets target class.
     *
     * @return the target class
     */
    public Class<?> getTargetClass() {
        return targetClass;
    }

    /**
     * Is designate static boolean.
     *
     * @param tokenVal the token val
     * @return the boolean
     */
    public Boolean isDesignateStatic(String tokenVal) {
        return staticToken.get(tokenVal);
    }

    /**
     * Gets typed.
     *
     * @param full     the full
     * @param tokenVal the token val
     * @return the typed
     */
    public String getTyped(String full, String tokenVal) {
        return Stream.of(full, tokenVal)
                .filter(StringUtil::isNotEmpty)
                .map(this.typedToken::get)
                .filter(Objects::nonNull)
                .findFirst().orElse(null);
    }
}
