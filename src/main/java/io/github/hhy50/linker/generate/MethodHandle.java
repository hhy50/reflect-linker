package io.github.hhy50.linker.generate;

import io.github.hhy50.linker.generate.bytecode.ClassTypeFieldVarInst;
import io.github.hhy50.linker.generate.bytecode.MethodHandleFieldVarInst;
import io.github.hhy50.linker.generate.bytecode.action.*;
import io.github.hhy50.linker.generate.bytecode.vars.*;
import io.github.hhy50.linker.generate.type.AutoBox;
import io.github.hhy50.linker.generate.type.ContainerCast;
import io.github.hhy50.linker.generate.type.TypeCast;
import io.github.hhy50.linker.runtime.Runtime;
import io.github.hhy50.linker.util.TypeUtil;
import org.objectweb.asm.Type;

import java.util.Arrays;
import java.util.List;

import static io.github.hhy50.linker.generate.bytecode.action.Condition.*;

/**
 * The type Method handle.
 */
public abstract class MethodHandle {

    /**
     * Define.
     *
     * @param classImplBuilder the class impl builder
     */
    public final void define(InvokeClassImplBuilder classImplBuilder) {
        define0(classImplBuilder);
    }

    /**
     * Define 0.
     *
     * @param classImplBuilder the class impl builder
     */
    protected abstract void define0(InvokeClassImplBuilder classImplBuilder);

    /**
     * Invoke var inst.
     *
     * @param argsAction the args action
     * @return the var inst
     */
    public abstract ChainAction<VarInst> invoke(ChainAction<VarInst[]> argsAction);

    /**
     * Init static method handle.
     *
     * @param mhFieldVarInst the mh field
     * @param lookupClass    the lookup class
     * @param isStatic       the is static
     * @return the action
     */
    protected Action initStaticMethodHandle(MethodHandleFieldVarInst mhFieldVarInst, ClassTypeVarInst lookupClass, boolean isStatic) {
        return Actions.empty();
    }

    /**
     * Mh reassign.
     *
     * @param mhFieldVarInst          the mh field
     * @param lookupClassFieldVarInst the lookup class field var inst
     * @return the action
     */
    protected Action initRuntimeMethodHandle(MethodHandleFieldVarInst mhFieldVarInst, ClassTypeFieldVarInst lookupClassFieldVarInst) {
        return Actions.empty();
    }

    /**
     * Check look class.
     *
     * @param lookupClassFieldVarInst the lookup class field var inst
     * @param varInst                 the var inst
     * @param prevLookupClass         the prev lookup class
     * @param defaultType             the default type
     * @return the action
     */
    protected Action checkLookClass(ClassTypeFieldVarInst lookupClassFieldVarInst, VarInst varInst, VarInst prevLookupClass, VarInst defaultType) {
        Action action = new ConditionJumpAction(
                must(notNull(varInst),
                        any(isNull(lookupClassFieldVarInst), notEq(varInst.getThisClass(), lookupClassFieldVarInst))),
                lookupClassFieldVarInst.store(varInst.getThisClass()),
                null
        );
        if (prevLookupClass != null) {
            // runtime
            action = action.andThen(new ConditionJumpAction(
                    isNull(lookupClassFieldVarInst),
                    lookupClassFieldVarInst.store(prevLookupClass.cast(Type.getType(Class.class))),
                    null
            ));
        }
        if (defaultType != null) {
            action = action.andThen(new ConditionJumpAction(
                    must(isNull(lookupClassFieldVarInst), notNull(defaultType)),
                    lookupClassFieldVarInst.store(new ClassLoadAction(defaultType.cast(Type.getType(String.class)))),
                    null
            ));
        }
        return action;
    }

    /**
     * Static check class.
     *
     * @param lookupClassFieldVarInst the lookup class field var inst
     * @param prevFieldName           the prev field name
     * @param prevLookup              the prev lookup
     * @return the action
     */
    protected Action staticCheckClass(ClassTypeFieldVarInst lookupClassFieldVarInst, String prevFieldName, Action prevLookup) {
        return new ConditionJumpAction(
                isNull(lookupClassFieldVarInst),
                lookupClassFieldVarInst.store(new MethodInvokeAction(Runtime.FIND_FIELD).setArgs(prevLookup, LdcLoadAction.of(prevFieldName))),
                null
        );
    }


    /**
     * Check method handle.
     *
     * @param lookupClassFieldVarInst the lookup class field var inst
     * @param mhFieldVarInst          the mh field
     * @return the action
     */
    protected Action checkMethodHandle(ClassTypeFieldVarInst lookupClassFieldVarInst, MethodHandleFieldVarInst mhFieldVarInst) {
        return mhFieldVarInst.ifNull(initRuntimeMethodHandle(mhFieldVarInst, lookupClassFieldVarInst));
    }


    /**
     * Type cast var inst.
     *
     * @param varInst    the var inst
     * @param expectType the expect type
     * @return the var inst
     */
    public static VarInst typeCast(VarInst varInst, Type expectType) {
        if (varInst.getType().equals(expectType)) {
            return varInst;
        }
        if (expectType.equals(ObjectVar.TYPE) && !TypeUtil.isPrimitiveType(varInst.getType())) {
            return varInst;
        }
        List<TypeCast> types = Arrays.asList(new AutoBox(), new ContainerCast());
        for (TypeCast type : types) {
            varInst = type.cast(varInst, expectType);
        }
        if (!varInst.getType().equals(expectType)) {
            varInst = varInst.cast(expectType);
        }
        return varInst;
    }

    /**
     * Make runtime owner chain action.
     *
     * @param ownerAndArgs the owner and args
     * @return the chain action
     */
    protected ChainAction<VarInst[]> makeRuntimeOwner(ChainAction<VarInst[]> ownerAndArgs) {
        return ChainAction.mapOwnerAndArgs(ownerAndArgs, (owner, args) -> {
            Action lookupClass = null;
            Action defaultType = null;
            if (owner instanceof VarInstWithLookup) {
                lookupClass = ((VarInstWithLookup) owner).getLookupClass();
                Type dt = ((VarInstWithLookup) owner).defaultType();
                if (dt != null) {
                    defaultType = LdcLoadAction.of(dt.getClassName());
                }
            }
            lookupClass = lookupClass == null ? Actions.loadNull() : lookupClass;
            defaultType = defaultType == null ? Actions.loadNull() : defaultType;
            // 重写参数
            owner = VarInst.wrap(Actions.asArray(ObjectVar.TYPE, owner, lookupClass, defaultType), Type.getType(Object[].class));

            VarInst[] realArgs = new VarInst[args.length+1];
            realArgs[0] =  owner;
            System.arraycopy(args, 0, realArgs, 1, args.length);
            return realArgs;
        });
    }

    /**
     * Gets class load action.
     *
     * @param type the type
     * @return the class load action
     */
    protected ClassTypeVarInst loadClass(Type type) {
        return new ClassTypeVarInst() {
            @Override
            public Action getLookup() {
                return body -> {
                    ClassTypeVarInst classCache = body.getClassObjCache(type);
                    if (classCache == null) {
                        classCache = new CachedClassLoad(type);
                        body.putClassObjCache(type, classCache);
                    }
                    classCache.getLookup().apply(body);
                };
            }

            @Override
            public void apply(MethodBody body) {
                ClassTypeVarInst classCache = body.getClassObjCache(type);
                if (classCache == null) {
                    classCache = new CachedClassLoad(type);
                    body.putClassObjCache(type, classCache);
                }
                classCache.apply(body);
            }
        };
    }

    /**
     * The type Dynamic class load.
     */
    protected class CachedClassLoad extends ClassLoadAction {
        private LocalVarInst clazzVar;
        private LocalVarInst lookupVar;

        /**
         * Instantiates a new Dynamic class load.
         *
         * @param type the type
         */
        public CachedClassLoad(Type type) {
            super(type);
        }

        @Override
        public Action getLookup() {
            return (body) -> {
                if (this.lookupVar == null) {
                    this.lookupVar = body.newLocalVar(new MethodInvokeAction(Runtime.LOOKUP).setArgs(this));
                }
                this.lookupVar.loadToStack();
            };
        }

        @Override
        public void apply(MethodBody body) {
            if (this.clazzVar == null) {
                this.clazzVar = body.newLocalVar(VarInst.wrap(this.load(), Type.getType(Class.class)));
            }
            clazzVar.loadToStack();
        }
    }
}
