package com.xiaobai.ide.editor;

import javax.swing.undo.CompoundEdit;
import javax.swing.undo.UndoManager;
import javax.swing.undo.UndoableEdit;

/**
 * 支持"把多次文档修改合并成一次撤销"的 UndoManager。
 *
 * <p>典型场景：键入 {@code QQQ} 展开成一整段注释模板、自动补全括号 {@code ()}、
 * 智能回车一次插入两行——用户按一次 Ctrl+Z 应该整体回退，而不是退回中间状态。</p>
 */
public final class GroupingUndoManager extends UndoManager {

    private static final long serialVersionUID = 1L;

    private transient CompoundEdit compound;

    @Override
    public synchronized boolean addEdit(UndoableEdit anEdit) {
        if (compound != null) {
            compound.addEdit(anEdit);
            return true;
        }
        return super.addEdit(anEdit);
    }

    /** 开启合并：其后的编辑全部归入同一个 CompoundEdit。 */
    public synchronized void beginCompound() {
        if (compound != null) {
            return;
        }
        compound = new CompoundEdit();
    }

    /** 结束合并。 */
    public synchronized void endCompound() {
        CompoundEdit current = compound;
        compound = null;
        if (current != null) {
            current.end();
            if (current.isSignificant()) {
                super.addEdit(current);
            }
        }
    }

    public synchronized boolean isCompounding() {
        return compound != null;
    }
}
