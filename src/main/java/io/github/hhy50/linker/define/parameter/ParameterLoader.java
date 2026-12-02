package io.github.hhy50.linker.define.parameter;

import io.github.hhy50.linker.generate.InvokeClassImplBuilder;
import io.github.hhy50.linker.generate.MethodBody;
import io.github.hhy50.linker.generate.MethodHandle;
import io.github.hhy50.linker.generate.bytecode.action.ChainAction;
import io.github.hhy50.linker.generate.bytecode.vars.VarInst;
import io.github.hhy50.linker.generate.invoker.Getter;
import io.github.hhy50.linker.token.ArgsToken;

/**
 * The interface Parameter loader.
 */
public interface ParameterLoader {

    /**
     * Define.
     *
     * @param classImplBuilder the class impl builder
     */
    default void define(InvokeClassImplBuilder classImplBuilder) {
    }

    /**
     * Load step args chain action.
     *
     * @param mh              the mh
     * @param argsChainAction the args chain action
     * @return the chain action
     */
    public ChainAction<VarInst[]> loadStepArgs(MethodHandle mh, ChainAction<VarInst[]> argsChainAction);

    /**
     * Gets args token.
     *
     * @return the args token
     */
    public ArgsToken getArgsToken();


    /**
     * The constant DEFAULT.
     */
    public static final ParameterLoader DEFAULT = new  ParameterLoader() {
        @Override
        public ChainAction<VarInst[]> loadStepArgs(MethodHandle mh, ChainAction<VarInst[]> argsChainAction) {
            if (mh instanceof Getter) {
                return ChainAction.empty();
            }
            return ChainAction.of(MethodBody::getArgs);
        }

        @Override
        public ArgsToken getArgsToken() {
            return ArgsToken.ALL;
        }
    };
}
