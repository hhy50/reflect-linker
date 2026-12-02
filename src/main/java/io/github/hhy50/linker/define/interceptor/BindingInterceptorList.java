package io.github.hhy50.linker.define.interceptor;

import io.github.hhy50.linker.define.MethodBinding;
import io.github.hhy50.linker.token.Tokens;

import java.util.ArrayList;
import java.util.List;


/**
 * The type Binding interceptor list.
 */
public final class BindingInterceptorList implements BindingInterceptor {

    private final List<BindingInterceptor> bindingInterceptors = new ArrayList<>();

    /**
     * Register.
     *
     * @param interceptor the interceptor
     */
    public void add(BindingInterceptor interceptor) {
        bindingInterceptors.add(interceptor);
    }

    @Override
    public void interceptBinding(MethodBinding binding) {
        for (BindingInterceptor interceptor : this.bindingInterceptors) {
            interceptor.interceptBinding(binding);
        }
    }

    @Override
    public void interceptTokens(MethodBinding binding, Tokens tokens) {
        for (BindingInterceptor interceptor : this.bindingInterceptors) {
            interceptor.interceptTokens(binding, tokens);
        }
    }
}
