package io.github.hhy50.linker.generate.bytecode.action;

import io.github.hhy50.linker.generate.bytecode.vars.VarInst;
import org.objectweb.asm.Label;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;

import java.util.function.Function;

import static io.github.hhy50.linker.generate.bytecode.action.Actions.empty;
import static io.github.hhy50.linker.generate.bytecode.action.Actions.withVisitor;

/**
 * The type Trycatch action.
 */
public class TrycatchAction implements LoadAction {

    /**
     * The Ts.
     */
    Label ts = new Label();
    /**
     * The Te.
     */
    Label te = new Label();
    /**
     * The Cs.
     */
    Label cs = new Label();
    /**
     * The Ce.
     */
    Label ce = new Label();

    private Action tryblock;

    private Action catchblock;

    /**
     * Instantiates a new Trycatch action.
     *
     * @param tryblock the tryblock
     */
    public TrycatchAction(Action tryblock) {
        Action trybefore = withVisitor(mv -> mv.visitLabel(ts));

        this.tryblock = withVisitor(trybefore, tryblock, mv -> {
            mv.visitLabel(te);
            mv.visitJumpInsn(Opcodes.GOTO, ce);
        });
    }

    /**
     * Catch trycatch action.
     *
     * @param e          the e
     * @param catchblock the catchblock
     * @return the trycatch action
     */
    public TrycatchAction _catch(Type e, Function<VarInst, Action> catchblock) {
        this.catchblock = withVisitor(mv -> mv.visitLabel(cs), (Action) body -> {
            body.append(catchblock.apply(body.newLocalVar(e, null, empty())));
        });
        this.catchblock = withVisitor(this.catchblock, mv -> {
            mv.visitLabel(ce);
            mv.visitTryCatchBlock(ts, te, cs, e.getInternalName());
        });
        return this;
    }

    @Override
    public Action load() {
        return tryblock.andThen(catchblock);
    }
}
