package io.github.hhy50.linker.define;

import io.github.hhy50.linker.annotations.Builtin;
import io.github.hhy50.linker.annotations.ImportStatic;
import io.github.hhy50.linker.annotations.Verify;
import io.github.hhy50.linker.define.field.EarlyFieldRef;
import io.github.hhy50.linker.define.field.FieldRef;
import io.github.hhy50.linker.define.field.RuntimeFieldRef;
import io.github.hhy50.linker.define.method.*;
import io.github.hhy50.linker.define.method.buildin.ClassBuildinMethodRef;
import io.github.hhy50.linker.define.parameter.ParameterLoader;
import io.github.hhy50.linker.define.parameter.ParameterParser;
import io.github.hhy50.linker.exceptions.ClassTypeNotMatchException;
import io.github.hhy50.linker.exceptions.ParseException;
import io.github.hhy50.linker.exceptions.VerifyException;
import io.github.hhy50.linker.token.*;
import io.github.hhy50.linker.util.AnnotationUtils;
import io.github.hhy50.linker.util.ClassUtil;
import io.github.hhy50.linker.util.ReflectUtil;
import io.github.hhy50.linker.util.Util;

import java.lang.annotation.Annotation;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.*;

/**
 * The type Binding context.
 */
public class BindingProcessor {

    /**
     * The Class loader.
     */
    ClassLoader classLoader;

    /**
     * The Target root.
     */
    Class<?> rootType;

    /**
     * The Class binding.
     */
    InterfaceDecl interfaceDecl;

    /**
     * The Token parser.
     */
    TokenParser tokenParser = new TokenParser();

    /**
     * @ImportStatic 注解 -> 导入的静态类 缓存
     */
    private final Map<ImportStatic, List<Class<?>>> importStaticCache = new IdentityHashMap<>();

    /**
     * Instantiates a new BindingProcessor.
     *
     * @param interfaceDecl the interface decl
     * @param targetClass   the target class
     */
    BindingProcessor(InterfaceDecl interfaceDecl, Class<?> targetClass) {
        this.interfaceDecl = interfaceDecl;
        this.rootType = targetClass;
    }

    /**
     * Process list.
     *
     * @return the list
     * @throws ClassNotFoundException the class not found exception
     * @throws ParseException         the parse exception
     */
    public List<MethodExprRef> process() throws ClassNotFoundException, ParseException {
        List<Method> methods = new ArrayList<>();
        for (Method method : this.interfaceDecl.getMethods()) {
            if (!Modifier.isAbstract(method.getModifiers()))
                continue;
            if (AnnotationUtils.hasAnnotation(method.getDeclaringClass(), Builtin.class)) {
                continue;
            }

            methods.add(method);
        }

        List<MethodExprRef> methodRefs = new ArrayList<>();
        for (Method method : methods) {
            MethodBinding binding = newBinding(interfaceDecl, method);
            binding.interceptBinding();

            MethodExprRef methodExprRef = resolveMethodRef(binding);
            methodRefs.add(methodExprRef);
        }
        return methodRefs;
    }

    /**
     * Pre bind.
     *
     * @param interfaceDecl the interface desc
     * @param method        the method
     * @return the abs method binding
     */
    MethodBinding newBinding(InterfaceDecl interfaceDecl, Method method) {
        MethodBinding binding = new MethodBinding(interfaceDecl, method);
        for (Annotation annotation : method.getDeclaredAnnotations()) {
            if (annotation.annotationType().getDeclaredAnnotation(Verify.Unique.class) != null) {
                binding.setUniqueAnnotation(annotation);
            }
            binding.addAnnotation(annotation);
        }
        return binding;
    }

    /**
     * Sets class loader.
     *
     * @param classLoader the class loader
     */
    void setClassLoader(ClassLoader classLoader) {
        if (classLoader == null) {
            classLoader = ClassLoader.getSystemClassLoader();
        }
        this.classLoader = classLoader;
    }

    /**
     * Resolve method ref method expr ref.
     *
     * @param binding the method binding
     * @return the method expr ref
     * @throws VerifyException        the verify exception
     * @throws ClassNotFoundException the class not found exception
     * @throws ParseException         the parse exception
     */
    public MethodExprRef resolveMethodRef(MethodBinding binding) throws VerifyException, ClassNotFoundException, ParseException {
        if (binding.isConstructor()) {
            ParameterParser parametersParser = new ParameterParser(this, binding, ArgsToken.ofAll());
            String[] types = parametersParser.getParameterTypes();
            Constructor<?> constructor = ReflectUtil.matchConstructor(rootType, types);
            if (constructor == null) {
                throw new ParseException(
                        "Constructor not found in class '" + rootType + "' with args " + Arrays.toString(types));
            }
            MethodExprRef methodExprRef = new MethodExprRef(binding);
            methodExprRef.addStepMethod(new ConstructorRef(binding.getName(), constructor), ParameterLoader.DEFAULT);
            return methodExprRef;
        } else {
            String expr = binding.getExpr();
            Tokens tokens = tokenParser.parse(expr);
            binding.interceptTokens(tokens);
            return binding.isSetter() ? resolveSetter(binding, tokens) : resolveExpr(binding, tokens);
        }
    }

    /**
     * Resolve Setter
     *
     * @param binding the method binding
     * @param tokens  the tokens
     * @return the method expr ref
     * @throws ClassNotFoundException the class not found exception
     */
    public MethodExprRef resolveSetter(MethodBinding binding, final Tokens tokens) throws ClassNotFoundException {
        List<FieldRef> fieldRefs = this.bindFieldExpr(binding, this.rootType, tokens);
        MethodExprRef methodExprRef = new MethodExprRef(binding);
        for (int i = 0; i < fieldRefs.size() - 1; i++) {
            methodExprRef.addStepMethod(new FieldGetterMethodRef(fieldRefs.get(i)));
        }
        methodExprRef.addStepMethod(new FieldSetterMethodRef(fieldRefs.get(fieldRefs.size() - 1)), ParameterLoader.DEFAULT);
        return methodExprRef;
    }

    /**
     * Resolve method expr ref：把 tokens 里的字段名/方法名逐级绑定到 curType 上的真实成员。
     *
     * @param binding the method binding
     * @param tokens  the tokens
     * @return the method expr ref
     * @throws ClassNotFoundException the class not found exception
     */
    public MethodExprRef resolveExpr(MethodBinding binding, final Tokens tokens) throws ClassNotFoundException {
        // Bind all steps first.
        Iterator<SplitToken> tokensIterator = tokens.splitWithMethod();
        ArrayList<SplitToken> tokenList = new ArrayList<>();
        while (tokensIterator.hasNext()) {
            tokenList.add(tokensIterator.next());
        }

        MethodExprRef methodExprRef = new MethodExprRef(binding);
        Class<?> curType = this.rootType;
        for (SplitToken splitToken : tokenList) {
            Tokens fieldsToken = (Tokens) splitToken.prefix;
            MethodToken methodToken = (MethodToken) splitToken.suffix;

            if (fieldsToken != null && fieldsToken.size() > 0) {
                List<FieldRef> fieldRefs = bindFieldExpr(binding, curType, fieldsToken);
                for (FieldRef fieldRef : fieldRefs) {
                    methodExprRef.addStepMethod(new FieldGetterMethodRef(fieldRef));
                    curType = fieldRef.getReturnType();
                }
            }
            if (methodToken != null) {
                MethodExprStep step = bindMethodStep(binding, curType, methodToken);
                methodExprRef.addStepMethod(step.getMethodRef(), step.getParameterLoader());
                curType = Util.getClass(this.classLoader, methodExprRef.getReturnType().getClassName());
            }
        }
        return methodExprRef;
    }

    /**
     * Bind method step method expr step.
     *
     * @param binding     the method binding
     * @param curType     当前链路上的类型
     * @param methodToken the method token
     * @return the method expr step
     * @throws ClassNotFoundException the class not found exception
     */
    MethodExprStep bindMethodStep(MethodBinding binding, Class<?> curType, MethodToken methodToken) throws ClassNotFoundException {
        ParameterParser parametersParser = new ParameterParser(this, binding, methodToken.getArgsToken());
        String[] types = parametersParser.getParameterTypes();

        MethodRef methodRef = matchesBuildinFunction(methodToken.methodName, types);
        if (methodRef == null) {
            methodRef = matchMethodRef(binding, curType, methodToken.methodName, types);
        }
        methodRef.setSuperClass(binding.getInvokeSuper());
        methodRef.setIndexs(methodToken.getIndexs());
        methodRef.setNullable(methodToken.isNullable());
        return new MethodExprStep(methodRef, parametersParser.getParameterLoader());
    }

    /**
     *
     * @param binding    the method binding
     * @param curType    当前链路上的类型
     * @param methodName the method name
     * @param types      the arg types
     * @return the method ref
     */
    private MethodRef matchMethodRef(MethodBinding binding, Class<?> curType, String methodName, String[] types) {
        Method method = ReflectUtil.matchMethod(curType, methodName, binding.getInvokeSuper(), types);
        if (method != null) {
            return new EarlyMethodRef(method);
        }

        // this 的方法列表里找不到，再到 @ImportStatic 导入的类里找静态方法
        Method importMethod = matchImportStaticMethod(binding, methodName, types);
        if (importMethod != null) {
            return new ImportedStaticMethodRef(importMethod);
        }

        Boolean designateStatic = binding.isDesignateStatic(methodName);
        RuntimeMethodRef runtimeMethodRef = new RuntimeMethodRef(methodName, types).setAutolink(binding.isAutolink());
        runtimeMethodRef.setStatic(designateStatic);
        return runtimeMethodRef;
    }


    /**
     * Bind field expr list.
     *
     * @param binding  the method binding
     * @param rootType the root type
     * @param tokens   the tokens
     * @return the list
     * @throws ClassNotFoundException the class not found exception
     */
    public List<FieldRef> bindFieldExpr(MethodBinding binding, Class<?> rootType, final Tokens tokens) throws ClassNotFoundException {
        Class<?> currentType = rootType;
        String fullField = null;

        List<FieldRef> fields = new ArrayList<>();
        for (Token item : tokens) {
            if (item.kind() != Token.Kind.Field) {
                throw new ParseException("Field token expected, but " + item.getClass().getSimpleName() + " found");
            }
            FieldToken token = (FieldToken) item;
            String fieldName = token.name;
            List<Object> index = token.getIndexVal();
            Field earlyField = token.getField(currentType);
            if (earlyField == null) {
                // this 的字段列表里找不到，再到 @ImportStatic 导入的类里找静态字段
                earlyField = findImportStaticField(binding, fieldName);
            }
            fullField = Optional.ofNullable(fullField).map(i -> i + "." + fieldName).orElse(fieldName);

            // 使用@Typed指定的类型
            Class<?> assignedType = Optional.ofNullable(binding.getTyped(fullField, fieldName))
                    .map(t -> Util.getClass(this.classLoader, t))
                    .orElse(null);
            if (assignedType != null) {
                if (earlyField != null && !ClassUtil.isAssignableFrom(assignedType, earlyField.getType())) {
                    throw new ClassTypeNotMatchException(assignedType.getName(), earlyField.getType().getName());
                }
            }

            Boolean designateStatic = binding.isDesignateStatic(fullField);
            FieldRef fieldRef = earlyField != null ? new EarlyFieldRef(earlyField)
                    : new RuntimeFieldRef(fieldName);
            fieldRef.setNullable(token.isNullable());
            fieldRef.setIndex(index);
            if (designateStatic != null) {
                fieldRef.setStatic(designateStatic);
            }
            fields.add(fieldRef);
            currentType = assignedType == null ? fieldRef.getReturnType() : assignedType;
        }
        return fields;
    }


    /**
     * Matches buildin function method ref.
     *
     * @param name  the name
     * @param types the types
     * @return the method ref
     */
    static MethodRef matchesBuildinFunction(String name, String[] types) {
        if (name.equals("class")) {
            return new ClassBuildinMethodRef();
        }
        return null;
    }

    /**
     * 在 @ImportStatic 导入的类中查找静态方法（按声明顺序）
     *
     * @param binding    the method binding
     * @param methodName the method name
     * @param types      the arg types
     * @return 匹配到的静态方法，找不到返回 null
     */
    Method matchImportStaticMethod(MethodBinding binding, String methodName, String[] types) {
        for (Class<?> clazz : getImportStaticClasses(binding)) {
            Method method = ReflectUtil.matchMethod(clazz, methodName, null, types);
            if (method != null && Modifier.isStatic(method.getModifiers())) {
                return method;
            }
        }
        return null;
    }

    /**
     * 在 @ImportStatic 导入的类中查找静态字段（按声明顺序）
     *
     * @param binding   the method binding
     * @param fieldName the field name
     * @return 匹配到的静态字段，找不到返回 null
     */
    Field findImportStaticField(MethodBinding binding, String fieldName) {
        for (Class<?> clazz : getImportStaticClasses(binding)) {
            Field field = ReflectUtil.getField(clazz, fieldName);
            if (field != null && Modifier.isStatic(field.getModifiers())) {
                return field;
            }
        }
        return null;
    }

    /**
     * 解析方法/接口上 @ImportStatic 导入的类（带缓存）
     *
     * @param binding the method binding
     * @return the imported classes
     */
    List<Class<?>> getImportStaticClasses(MethodBinding binding) {
        ImportStatic anno = binding.getImportStatic();
        if (anno == null) {
            return Collections.emptyList();
        }
        return importStaticCache.computeIfAbsent(anno, this::resolveImportStaticClasses);
    }

    private List<Class<?>> resolveImportStaticClasses(ImportStatic anno) {
        List<Class<?>> classes = new ArrayList<>();
        if (anno.value().length > 0) {
            classes.addAll(Arrays.asList(anno.value()));
        }
        for (String names : anno.classes()) {
            // 每个元素内支持逗号分割多个类名
            for (String name : names.split(",")) {
                name = name.trim();
                if (!name.isEmpty()) {
                    classes.add(loadImportClass(name));
                }
            }
        }
        return classes;
    }

    private Class<?> loadImportClass(String name) {
        // 生成的实现类定义在接口的类加载器里，优先用它解析，保证 invokestatic 直调可解析
        ClassLoader defineLoader = interfaceDecl.getDefineClass().getClassLoader();
        try {
            return defineLoader.loadClass(name);
        } catch (ClassNotFoundException e) {
            try {
                return this.classLoader.loadClass(name);
            } catch (ClassNotFoundException e2) {
                throw new ParseException("@ImportStatic class not found: " + name);
            }
        }
    }
}
