package io.github.hhy50.linker.generate.bytecode.action;

import io.github.hhy50.linker.generate.MethodBody;
import io.github.hhy50.linker.generate.bytecode.vars.VarInst;

import java.lang.reflect.Array;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.function.Supplier;


/**
 * The type Chain action.
 *
 * @param <T> the type parameter
 */
public class ChainAction<T> extends AbstractChain<T> {

    /**
     * The Empty.
     */
    static final ChainAction<?> EMPTY = new ChainAction<>(__ -> null);

    /**
     * Instantiates a new Chain action.
     *
     * @param func the func
     */
    public ChainAction(Function<MethodBody, T> func) {
        super(func);
    }


    /**
     * Empty chain action.
     *
     * @param <T> the type parameter
     * @return the chain action
     */
    @SuppressWarnings("unchecked")
    public static <T> ChainAction<T> empty() {
        return (ChainAction) EMPTY;
    }

    /**
     * Join chain action.
     *
     * @param chain1 the chain 1
     * @param chain2 the chain 2
     * @return the chain action
     */
    public static ChainAction<VarInst[]> join(ChainAction<VarInst> chain1, ChainAction<VarInst[]> chain2) {
        return ChainAction.of(body -> {
            VarInst varInst = chain1.doChain(body);
            VarInst[] varInsts = chain2.doChain(body);
            if (varInsts == null) {
                varInsts = new VarInst[0];
            }
            VarInst[] newVarInsts = new VarInst[varInsts.length + 1];
            newVarInsts[0] = varInst;
            System.arraycopy(varInsts, 0, newVarInsts, 1, newVarInsts.length - 1);
            return newVarInsts;
        });
    }

    /**
     * Join 2 chain action.
     *
     * @param chain1 the chain 1
     * @param chain2 the chain 2
     * @return the chain action
     */
    public static ChainAction<VarInst[]> join2(ChainAction<VarInst[]> chain1, ChainAction<VarInst> chain2) {
        return ChainAction.of(body -> {
            VarInst[] varInsts = chain1.doChain(body);
            VarInst varInst = chain2.doChain(body);
            if (varInsts == null) {
                varInsts = new VarInst[0];
            }
            VarInst[] newVarInsts = new VarInst[varInsts.length + 1];
            System.arraycopy(varInsts, 0, newVarInsts, 0, varInsts.length);
            newVarInsts[varInsts.length] = varInst;
            return newVarInsts;
        });
    }

    @Override
    public void apply(MethodBody body) {
        T t = doChain(body);

        if (t != null) {
            if (t instanceof Action) {
                ((Action) t).apply(body);
            }
            if (t.getClass().isArray()) {
                for (int i = 0; i < Array.getLength(t); i++) {
                    Object o = Array.get(t, i);
                    if (o instanceof Action) {
                        ((Action) o).apply(body);
                    }
                }
            }
        }
    }

    /**
     * Of chain action.
     *
     * @param <T>    the type parameter
     * @param bifunc the bifunc
     * @return the chain action
     */
    public static <T> ChainAction<T> of(Function<MethodBody, T> bifunc) {
        return new ChainAction<>(bifunc);
    }

    /**
     * Of chain action.
     *
     * @param <T>      the type parameter
     * @param provider the provider
     * @return the chain action
     */
    public static <T> ChainAction<T> of(Supplier<T> provider) {
        return new ChainAction<>((__) -> provider.get());
    }

    /**
     * Map owner and args chain action.
     *
     * @param <T>         the type parameter
     * @param chainAction the chain action
     * @param func        the func
     * @return the chain action
     */
    public static <T> ChainAction<T> mapOwnerAndArgs(ChainAction<VarInst[]> chainAction, BiFunction<VarInst, VarInst[], T> func) {
        return chainAction.map(args -> {
            VarInst owner = args[0];
            VarInst[] realArgs = new VarInst[args.length - 1];
            System.arraycopy(args, 1, realArgs, 0, realArgs.length);
            return func.apply(owner, realArgs);
        });
    }

    /**
     * Then chain action.
     *
     * @param function the function
     * @return the chain action
     */
    public final ChainAction<T> then(Function<T, Action> function) {
        addConsumer((body, val) -> {
            Action then = function.apply(val);
            if (then != null) then.apply(body);
        });
        return this;
    }


    /**
     * Map chain action.
     *
     * @param <Out> the type parameter
     * @param func  the func
     * @return the chain action
     */
    public <Out> ChainAction<Out> map(Function<T, Out> func) {
        return new Next<>(this, func);
    }

    /**
     * Then chain action.
     *
     * @param <Out> the type parameter
     * @param func  the func
     * @return the chain action
     */
    public <Out> ChainAction<Out> mapBody(BiFunction<MethodBody, T, Out> func) {
        return new Next<>(this, func);
    }

    /**
     * Areturn chain action.
     *
     * @return the chain action
     */
    public ChainAction<Action> areturn() {
        return new Next<>(this, varinst -> {
            TypedAction typedAction = ((TypedAction) varinst);
            return typedAction.thenReturn();
        });
    }


    /**
     * The type Next.
     *
     * @param <In>  the type parameter
     * @param <Out> the type parameter
     */
    static class Next<In, Out> extends ChainAction<Out> {
        /**
         * Instantiates a new Next.
         *
         * @param prevAction the prev action
         * @param func       the func
         */
        public Next(ChainAction<In> prevAction, BiFunction<MethodBody, In, Out> func) {
            super((body) -> {
                In in = prevAction.doChain(body);
                return func.apply(body, in);
            });
        }

        /**
         * Instantiates a new Next.
         *
         * @param prevAction the prev action
         * @param func       the func
         */
        public Next(ChainAction<In> prevAction, Function<In, Out> func) {
            super((body) -> {
                In in = prevAction.doChain(body);
                return func.apply(in);
            });
        }
    }
}
