package io.github.hhy50.linker.define.interceptor;


import io.github.hhy50.linker.define.MethodBinding;
import io.github.hhy50.linker.token.Tokens;

/**
 * The interface Binding interceptor.
 */
public interface BindingInterceptor {


    /**
     * Intercept binding.
     *
     * @param binding the binding
     */
    default void interceptBinding(MethodBinding binding) {
    }

    /**
     * Intercept tokens.
     *
     * @param methodBinding the method binding
     * @param tokens        the tokens
     */
    default void interceptTokens(MethodBinding methodBinding, Tokens tokens) {

    }
}
