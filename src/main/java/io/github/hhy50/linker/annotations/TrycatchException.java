package io.github.hhy50.linker.annotations;


import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;

/**
 * The interface Trycatch exception.
 */
@Retention(RetentionPolicy.RUNTIME)
@java.lang.annotation.Target({ElementType.METHOD})
public @interface TrycatchException {

    /**
     * Value class [ ].
     *
     * @return the class [ ]
     */
    Class<? extends Throwable>[] value() default {Throwable.class};
}
