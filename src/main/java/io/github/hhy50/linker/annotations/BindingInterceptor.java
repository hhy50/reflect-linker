package io.github.hhy50.linker.annotations;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * <p>
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.ANNOTATION_TYPE)
public @interface BindingInterceptor {
    /**
     * Value class.
     *
     * @return the class
     */
    Class<? extends io.github.hhy50.linker.define.interceptor.BindingInterceptor> value();
}