package io.github.hhy50.linker.annotations;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * The interface Verify.
 */
public interface Verify {

    /**
     * The interface Unique.
     * <p>
     * 标记方法级注解里的"唯一注解"（如 {@link Method.Expr}、{@link Field.Getter}），一个方法上只能有一个。
     */
    @Retention(RetentionPolicy.RUNTIME)
    @Target(ElementType.ANNOTATION_TYPE)
    @interface Unique {

    }


}
