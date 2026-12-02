package io.github.hhy50.linker.define.method;

import io.github.hhy50.linker.define.parameter.ParameterLoader;

/**
 * The type Method expr step.
 */
public class MethodExprStep {

    private final MethodRef methodRef;
    private final ParameterLoader parameterLoader;

    /**
     * Instantiates a new Method expr step.
     *
     * @param methodRef       the method ref
     * @param parameterLoader the parameter loader
     */
    public MethodExprStep(MethodRef methodRef, ParameterLoader parameterLoader) {
        this.methodRef = methodRef;
        this.parameterLoader = parameterLoader;
    }

    /**
     * Gets method ref.
     *
     * @return the method ref
     */
    public MethodRef getMethodRef() {
        return methodRef;
    }

    /**
     * Gets parameter loader.
     *
     * @return the parameter loader
     */
    public ParameterLoader getParameterLoader() {
        return parameterLoader;
    }
}
