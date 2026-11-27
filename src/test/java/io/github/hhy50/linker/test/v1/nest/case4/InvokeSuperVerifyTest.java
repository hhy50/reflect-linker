package io.github.hhy50.linker.test.v1.nest.case4;

import io.github.hhy50.linker.LinkerFactory;
import io.github.hhy50.linker.annotations.Method;
import io.github.hhy50.linker.exceptions.LinkerException;
import io.github.hhy50.linker.exceptions.VerifyException;
import org.junit.Assert;
import org.junit.Test;

/**
 * 校验 @Method.InvokeSuper 只能修饰表达式中的一个方法调用
 */
public class InvokeSuperVerifyTest {

    public static class Base {
        public String aaa() {
            return "Base";
        }
    }

    public static class Target extends Base {
        @Override
        public String aaa() {
            return "Target";
        }

        public String call(String arg) {
            return arg;
        }
    }

    interface SingleMethodVisitor {
        @Method.InvokeSuper("io.github.hhy50.linker.test.v1.nest.case4.InvokeSuperVerifyTest$Base")
        @Method.Expr("aaa()")
        String aaa();
    }

    interface TwoMethodsVisitor {
        @Method.InvokeSuper
        @Method.Expr("aaa().toString()")
        String twoMethods();
    }

    interface NestedMethodVisitor {
        @Method.InvokeSuper
        @Method.Expr("call(aaa())")
        String nestedMethod();
    }

    interface NoMethodVisitor {
        @Method.InvokeSuper
        @Method.Expr("name")
        String noMethod();
    }

    @Test
    public void testSingleMethodAllowed() throws LinkerException {
        SingleMethodVisitor linker = LinkerFactory.createLinker(SingleMethodVisitor.class, new Target());
        Assert.assertEquals("Base", linker.aaa());
    }

    @Test
    public void testSecondMethodRejected() {
        assertInvokeSuperVerifyFailed(TwoMethodsVisitor.class,
                "requires exactly one method call in expression \"aaa().toString()\", but found 2");
    }

    @Test
    public void testNestedMethodRejected() {
        assertInvokeSuperVerifyFailed(NestedMethodVisitor.class,
                "requires exactly one method call in expression \"call(aaa())\", but found 2");
    }

    @Test
    public void testNoMethodRejected() {
        assertInvokeSuperVerifyFailed(NoMethodVisitor.class,
                "requires exactly one method call in expression \"name\", but found 0");
    }

    private <T> void assertInvokeSuperVerifyFailed(Class<T> define, String expectedMessage) {
        LinkerException exception = Assert.assertThrows(LinkerException.class,
                () -> LinkerFactory.createLinker(define, new Target()));
        Throwable cause = exception.getCause();
        Assert.assertTrue(cause instanceof VerifyException);
        Assert.assertTrue("actual message: " + cause.getMessage(),
                cause.getMessage().contains(expectedMessage));
    }
}
