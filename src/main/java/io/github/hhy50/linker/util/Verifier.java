package io.github.hhy50.linker.util;

import io.github.hhy50.linker.define.md.AbsMethodMetadata;

import java.lang.annotation.Annotation;

/**
 * The interface Verifier.
 * <p>
 * 注解的校验器，在方法的所有注解都解析完成后执行，可以直接使用完整的 {@link AbsMethodMetadata}。
 */
@FunctionalInterface
public interface Verifier {

    /**
     * Test boolean.
     *
     * @param annotation the annotation to verify
     * @param metadata   the method metadata
     * @return the boolean
     */
    boolean test(Annotation annotation, AbsMethodMetadata metadata);
}
