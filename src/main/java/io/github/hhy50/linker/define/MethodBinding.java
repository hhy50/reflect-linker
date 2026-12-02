package io.github.hhy50.linker.define;

import io.github.hhy50.linker.annotations.*;
import io.github.hhy50.linker.annotations.Runtime;
import io.github.hhy50.linker.define.interceptor.BindingInterceptor;
import io.github.hhy50.linker.define.interceptor.BindingInterceptorList;
import io.github.hhy50.linker.exceptions.VerifyException;
import io.github.hhy50.linker.token.Tokens;
import io.github.hhy50.linker.util.AnnotationUtils;
import io.github.hhy50.linker.util.ReflectUtil;
import io.github.hhy50.linker.util.StringUtil;

import java.lang.annotation.Annotation;
import java.lang.reflect.Parameter;
import java.util.*;
import java.util.stream.Stream;

/**
 * The type Method binding.
 */
public class MethodBinding {

    private final InterfaceDecl parent;

    /**
     *
     */
    private final java.lang.reflect.Method reflect;

    /**
     *
     */
    private Annotation uniqueAnno;

    private List<Annotation> annotations = new ArrayList<>();

    private Map<String, String> typedToken = new HashMap<>();

    private String invokeSuper;

    /**
     * 方法级 @ImportStatic
     */
    private ImportStatic importStatic;

    /**
     */
    private final BindingInterceptorList interceptors = new BindingInterceptorList();

    /**
     */
    private String exprOverride;

    /**
     * Instantiates a new Method decl.
     *
     * @param parent  the parent
     * @param reflect the reflect
     */
    public MethodBinding(InterfaceDecl parent, java.lang.reflect.Method reflect) {
        this.parent = parent;
        this.reflect = reflect;
    }

    /**
     * Sets unique annotation.
     *
     * @param uniqueAnno the unique anno
     */
    public void setUniqueAnnotation(Annotation uniqueAnno) {
        if (this.uniqueAnno != null) {
            throw new VerifyException("method [" + reflect.getDeclaringClass() + "@" + reflect.getName() + "] cannot have two annotations [" +
                    this.uniqueAnno.annotationType() + ", " + uniqueAnno.annotationType() + "]");
        }
        if (uniqueAnno instanceof Field.StaticGetter) {
            String f = ((Field.StaticGetter) uniqueAnno).value();
            parent.staticToken.put(f, true);
        }  else if (uniqueAnno instanceof Field.StaticSetter) {
            String f = ((Field.StaticSetter) uniqueAnno).value();
            parent.staticToken.put(f, true);
        }
        this.uniqueAnno = uniqueAnno;
    }

    /**
     * Add annotation.
     *
     * @param annotation the annotation
     */
    public void addAnnotation(Annotation annotation) {
        if (annotation instanceof Typed) {
            Typed typed = (Typed) annotation;
            String type = this.typedToken.put(typed.name(), typed.value());
            if (type != null && !type.equals(typed.value())) {
                throw new VerifyException(
                        "@Typed of field '" + typed.name() + "' defined twice is inconsistent");
            }
            this.annotations.add(annotation);
        }
        if (annotation instanceof Runtime.Static) {
            Runtime.Static staticAnno = (Runtime.Static) annotation;
            for (String s : staticAnno.name()) {
                Boolean isStatic = parent.staticToken.put(s, staticAnno.value());
                if (isStatic != null && !isStatic.equals(staticAnno.value())) {
                    throw new VerifyException("@Static of field '" + s + "' defined twice is inconsistent");
                }
            }
            this.annotations.add(annotation);
        }
        if (annotation instanceof Method.InvokeSuper) {
            this.invokeSuper = ((Method.InvokeSuper) annotation).value();
        }
        if (annotation instanceof ImportStatic) {
            this.importStatic = (ImportStatic) annotation;
            this.annotations.add(annotation);
        }

        io.github.hhy50.linker.annotations.BindingInterceptor bindingInterceptorAnno = annotation.annotationType().getDeclaredAnnotation(io.github.hhy50.linker.annotations.BindingInterceptor.class);
        if (bindingInterceptorAnno != null) {
            BindingInterceptor interceptor = ReflectUtil.newInstance(bindingInterceptorAnno.value());
            this.interceptors.add(interceptor);
        }
    }

    /**
     * Gets import static. 方法级优先，否则用类级
     *
     * @return the import static
     */
    public ImportStatic getImportStatic() {
        return importStatic != null ? importStatic : parent.getImportStatic();
    }

    /**
     * Is autolink boolean.
     *
     * @return the boolean
     */
    public boolean isAutolink() {
        if (AnnotationUtils.isAutolink(reflect)) {
            return true;
        }
        for (Class<?> parameterType : reflect.getParameterTypes()) {
            if (AnnotationUtils.isAutolink(parameterType)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Gets reflect.
     *
     * @return the reflect
     */
    public java.lang.reflect.Method getReflect() {
        return reflect;
    }

    /**
     * Gets expr. 拦截器在 BEFORE_PARSE 阶段替换过的表达式优先，其次是注解里的表达式。
     *
     * @return the expr
     */
    public String getExpr() {
        if (exprOverride != null) {
            return exprOverride;
        }
        if (uniqueAnno instanceof Method.Expr) {
            return ((Method.Expr) uniqueAnno).value();
        } else if (uniqueAnno instanceof Field.Getter) {
            return ((Field.Getter) uniqueAnno).value();
        } else if (uniqueAnno instanceof Field.Setter) {
            return ((Field.Setter) uniqueAnno).value();
        } else if (uniqueAnno instanceof Field.StaticGetter) {
            return ((Field.StaticGetter) uniqueAnno).value();
        } else if (uniqueAnno instanceof Field.StaticSetter) {
            return ((Field.StaticSetter) uniqueAnno).value();
        }

        return reflect.getName()+"(..)";
    }

    /**
     * Sets expr.
     *
     * @param expr the expr
     */
    public void setExpr(String expr) {
        this.exprOverride = expr;
    }

    /**
     * Gets name.
     *
     * @return the name
     */
    public String getName() {
        return reflect.getName();
    }

    /**
     * Gets invoke super.
     *
     * @return the invoke super
     */
    public String getInvokeSuper() {
        return invokeSuper;
    }

    /**
     * Get parameters parameter [ ].
     *
     * @return the parameter [ ]
     */
    public Parameter[] getParameters() {
        return reflect.getParameters();
    }

    /**
     * Is designate static boolean.
     *
     * @param tokenVal the token val
     * @return the boolean
     */
    public Boolean isDesignateStatic(String tokenVal) {
        Boolean b = parent.staticToken.get(tokenVal);
        if (b == null) {
            b = parent.isDesignateStatic(tokenVal);
        }
        return b;
    }

    /**
     * Gets typed.
     *
     * @param full     the full
     * @param tokenVal the token val
     * @return the typed
     */
    public String getTyped(String full, String tokenVal) {
        String typed = Stream.of(full, tokenVal)
                .filter(StringUtil::isNotEmpty)
                .map(this.typedToken::get)
                .filter(Objects::nonNull)
                .findFirst().orElse(null);
        if (typed == null) {
            typed = parent.getTyped(full, tokenVal);
        }
        return typed;
    }

    /**
     * Is setter boolean.
     *
     * @return the boolean
     */
    public boolean isSetter() {
        return uniqueAnno instanceof Field.Setter || uniqueAnno instanceof Field.StaticSetter;
    }

    /**
     * Is constructor boolean.
     *
     * @return the boolean
     */
    public boolean isConstructor() {
        return uniqueAnno instanceof io.github.hhy50.linker.annotations.Method.Constructor;
    }

    /**
     * Get exceptions class [ ].
     *
     * @return the class [ ]
     */
    public Class<? extends Throwable>[] getExceptions() {
        TrycatchException declaredAnnotation = this.reflect.getDeclaredAnnotation(TrycatchException.class);
        if (declaredAnnotation != null) {
            return declaredAnnotation.value();
        }
        return new Class[0];
    }

    /**
     * Intercept binding.
     */
    public void interceptBinding() {
        this.interceptors.interceptBinding(this);
    }

    /**
     * Intercept tokens.
     *
     * @param tokens the tokens
     */
    public void interceptTokens(Tokens tokens) {
        this.interceptors.interceptTokens(this, tokens);
    }
}
