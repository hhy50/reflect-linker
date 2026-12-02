package io.github.hhy50.linker.annotations;

import io.github.hhy50.linker.define.MethodBinding;
import io.github.hhy50.linker.define.interceptor.BindingInterceptor;
import io.github.hhy50.linker.exceptions.VerifyException;
import io.github.hhy50.linker.token.Tokens;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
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
    @io.github.hhy50.linker.annotations.BindingInterceptor(InvokeSuperVerifier.class)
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
    class InvokeSuperVerifier implements BindingInterceptor {
        @Override
        public void interceptTokens(MethodBinding binding, Tokens tokens) {
            String expr = binding.getExpr();
            int methodCount = tokens.countMethods();
            if (methodCount != 1) {
                throw new VerifyException("method [" + binding.getReflect().getDeclaringClass() + "@" + binding.getName()
                        + "], @InvokeSuper requires exactly one method call in expression \"" + expr
                        + "\", but found " + methodCount);
            }
        }
    }


    /**
     * The interface Constructor.
     */
    @Verify.Unique
    @io.github.hhy50.linker.annotations.BindingInterceptor(ConstructorVerifier.class)
    @Retention(RetentionPolicy.RUNTIME)
    @Target({ElementType.METHOD})
    public @interface Constructor {
    }

    /**
     * The type Constructor verifier.
     */
    class ConstructorVerifier implements BindingInterceptor {
        @Override
        public void interceptBinding(MethodBinding binding) {
            java.lang.reflect.Method method = binding.getReflect();
            boolean runtime = method.getDeclaringClass().getDeclaredAnnotation(Runtime.class) != null;
            if (runtime)
                throw new VerifyException("method [" + method.getDeclaringClass() + "@" + method.getName() + "], @Constructor cannot be used with @Runtime");
            if (method.getReturnType() != method.getDeclaringClass()) {
                throw new VerifyException("method [" + method.getDeclaringClass() + "@" + method.getName() + "], return type must be this class");
            }
        }
    }
}
