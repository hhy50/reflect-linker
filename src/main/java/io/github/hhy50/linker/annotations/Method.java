package io.github.hhy50.linker.annotations;

import io.github.hhy50.linker.define.md.AbsMethodMetadata;
import io.github.hhy50.linker.exceptions.VerifyException;
import io.github.hhy50.linker.token.TokenParser;
import io.github.hhy50.linker.util.Verifier;

import java.lang.annotation.*;
import java.lang.annotation.Target;

/**
 * <p>Method interface.</p>
 *
 * @author hanhaiyang
 * @version $Id : $Id
 */
public interface Method {

    /**
     * The interface Expr.
     */
    @Verify.Unique
    @Retention(RetentionPolicy.RUNTIME)
    @java.lang.annotation.Target({ElementType.METHOD})
    @interface Expr {
        /**
         * Value string.
         *
         * @return the string
         */
        String value();
    }

    /**
     * 调用super
     */
    @Verify.Custom(InvokeSuperVerifier.class)
    @Retention(RetentionPolicy.RUNTIME)
    @Target({ElementType.METHOD})
    public @interface InvokeSuper {
        /**
         * Value string.
         *
         * @return the string
         */
        String value() default "";
    }

    /**
     * @InvokeSuper 的校验器：该注解只能修饰一个方法调用，
     * 因此表达式中必须有且仅有一个方法 token，不允许出现第二个方法调用。
     */
    class InvokeSuperVerifier implements Verifier {
        @Override
        public boolean test(Annotation annotation, AbsMethodMetadata metadata) {
            assert annotation.annotationType() == InvokeSuper.class;
            if (metadata.isConstructor()) {
                return true;
            }
            String expr = metadata.getExpr();
            int methodCount = new TokenParser().parse(expr).countMethods();
            if (methodCount != 1) {
                throw new VerifyException("method [" + metadata.getReflect().getDeclaringClass() + "@" + metadata.getName()
                        + "], @InvokeSuper requires exactly one method call in expression \"" + expr
                        + "\", but found " + methodCount);
            }
            return true;
        }
    }


    /**
     * The interface Constructor.
     */
    @Verify.Unique
    @Verify.Custom(ConstructorVerifier.class)
    @Retention(RetentionPolicy.RUNTIME)
    @Target({ElementType.METHOD})
    public @interface Constructor {
    }

    /**
     * The type Constructor verifier.
     */
    class ConstructorVerifier implements Verifier {
        @Override
        public boolean test(Annotation annotation, AbsMethodMetadata metadata) {
            assert annotation.annotationType() == Constructor.class;
            java.lang.reflect.Method method = metadata.getReflect();
            boolean runtime = method.getDeclaringClass().getDeclaredAnnotation(Runtime.class) != null;
            if (runtime)
                throw new VerifyException("method [" + method.getDeclaringClass() + "@" + method.getName() + "], @Constructor cannot be used with @Runtime");
            if (method.getReturnType() != method.getDeclaringClass()) {
                throw new VerifyException("method [" + method.getDeclaringClass() + "@" + method.getName() + "], return type must be this class");
            }
            return true;
        }
    }
}
