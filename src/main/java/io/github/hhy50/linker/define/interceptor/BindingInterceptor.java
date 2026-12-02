package io.github.hhy50.linker.define.interceptor;


import io.github.hhy50.linker.define.MethodBinding;
import io.github.hhy50.linker.token.Tokens;

/**
 *
 */
public interface BindingInterceptor {


    default void interceptBinding(MethodBinding binding) {
    }

    default void interceptTokens(MethodBinding methodBinding, Tokens tokens) {

    }
}
