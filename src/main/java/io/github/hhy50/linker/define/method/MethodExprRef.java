package io.github.hhy50.linker.define.method;

import io.github.hhy50.linker.define.MethodBinding;
import io.github.hhy50.linker.define.parameter.ParameterLoader;
import io.github.hhy50.linker.exceptions.ParseException;
import io.github.hhy50.linker.generate.bytecode.vars.ObjectVar;
import io.github.hhy50.linker.generate.invoker.MethodExprInvoker;
import io.github.hhy50.linker.token.ArgsToken;
import io.github.hhy50.linker.token.PlaceholderToken;
import io.github.hhy50.linker.token.Token;
import org.objectweb.asm.Type;

import java.util.*;
import java.util.stream.Collectors;

/**
 * The type Method expr ref.
 */
public class MethodExprRef extends MethodRef {

    private final MethodBinding binding;
    private final List<Type> exceptionTypes;
    private final List<MethodExprStep> stepMethods;
    private final Type[] parameterTypes;
    private Type returnType = Type.VOID_TYPE;

    /**
     * Instantiates a new Method ref.
     *
     * @param binding the method binding
     */
    public MethodExprRef(MethodBinding binding) {
        super(binding.getName());
        this.binding = binding;
        this.exceptionTypes = Arrays.stream(binding.getExceptions()).map(Type::getType).collect(Collectors.toList());
        this.stepMethods = new ArrayList<>();
        this.parameterTypes = Arrays.stream(binding.getParameters()).map(p -> Type.getType(p.getType())).toArray(Type[]::new);
    }

    /**
     * Add step method.
     *
     * @param methodRef the method ref
     */
    public void addStepMethod(MethodRef methodRef) {
        this.stepMethods.add(new MethodExprStep(methodRef, ParameterLoader.DEFAULT));
        this.returnType = methodRef.getReturnType();
    }

    /**
     * Add step method.
     *
     * @param methodRef the method ref
     * @param loader    the loader
     */
    public void addStepMethod(MethodRef methodRef, ParameterLoader loader) {
        this.stepMethods.add(new MethodExprStep(methodRef, loader));
        this.returnType = methodRef.getReturnType();

        Type type = methodRef.getMethodType();
        this.analyse(type, loader.getArgsToken());
    }

    /**
     * Analyse.
     *
     * @param methodType the method type
     * @param argsToken  the args token
     */
    public void analyse(Type methodType, ArgsToken argsToken) {
        Map<Integer, Type> indexTable = new HashMap<>();
        Type[] argumentTypes = methodType.getArgumentTypes();
        if (argsToken.isPlaceholderAll()) {
            for (int i = 0; i < argumentTypes.length; i++) {
                indexTable.put(i, argumentTypes[i]);
            }
        } else {
            for (int i = 0; i < argumentTypes.length; i++) {
                Type argumentType = argumentTypes[i];
                Token token = argsToken.get(i);
                if (token instanceof PlaceholderToken) {
                    indexTable.put(((PlaceholderToken) token).index, argumentType);
                }
            }
        }

        for (Map.Entry<Integer, Type> entry : indexTable.entrySet()) {
            int index = entry.getKey();
            Type type = entry.getValue();

            if (index >= this.parameterTypes.length) {
                throw new ParseException("Parameter index out of bounds for parameter: $" + index);
            }

            if (this.parameterTypes[index] != null && !this.parameterTypes[index].equals(type)) {
                this.parameterTypes[index] = ObjectVar.TYPE;
            } else {
                this.parameterTypes[index] = type;
            }
        }
    }

    /**
     * Gets exception types.
     *
     * @return the exception types
     */
    public List<Type> getExceptionTypes() {
        return exceptionTypes;
    }

    /**
     * Gets step methods.
     *
     * @return the step methods
     */
    public List<MethodExprStep> getStepMethods() {
        return stepMethods;
    }

    /**
     * Gets method type.
     *
     * @return the method type
     */
    public Type getMethodType() {
        return Type.getMethodType(this.returnType, this.parameterTypes);
    }

    @Override
    public MethodExprInvoker defineInvoker() {
        return new MethodExprInvoker(this);
    }

    /**
     * Gets decl. 方法声明
     *
     * @return the method decl
     */
    public MethodBinding getBinding() {
        return this.binding;
    }
}
