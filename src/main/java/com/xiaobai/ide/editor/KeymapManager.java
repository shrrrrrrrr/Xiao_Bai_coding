package com.xiaobai.ide.editor;

import com.xiaobai.ide.core.ActionRegistry;
import com.xiaobai.ide.core.IdeAction;
import com.xiaobai.ide.core.Log;

import javax.swing.AbstractAction;
import javax.swing.Action;
import javax.swing.JComponent;
import javax.swing.KeyStroke;
import java.awt.event.ActionEvent;
import java.util.HashMap;
import java.util.Map;

/**
 * 快捷键绑定器：把 {@link ActionRegistry} 里声明了键位的动作装进某个组件的
 * InputMap / ActionMap。
 *
 * <p>编辑器、主窗口共用同一份键位定义，避免"同一个功能在两个地方键位不同"。</p>
 */
public final class KeymapManager {

    private KeymapManager() {
    }

    /**
     * 把动作表中所有带快捷键的动作绑定到组件上（WHEN_FOCUSED）。
     */
    public static void bind(JComponent component) {
        Map<String, Action> actionMap = new HashMap<String, Action>();
        for (IdeAction ideAction : ActionRegistry.get().all()) {
            KeyStroke ks = ideAction.keyStroke;
            if (ks == null) {
                continue;
            }
            String actionKey = "ide." + ideAction.id;
            if (!actionMap.containsKey(actionKey)) {
                actionMap.put(actionKey, new RegistryAction(ideAction));
            }
            try {
                component.getInputMap(JComponent.WHEN_FOCUSED).put(ks, actionKey);
            } catch (RuntimeException e) {
                Log.warn("绑定快捷键失败: " + ideAction.id + " -> " + ks);
            }
        }
        for (Map.Entry<String, Action> e : actionMap.entrySet()) {
            component.getActionMap().put(e.getKey(), e.getValue());
        }
    }

    /** 包装成 Swing Action，便于 ActionMap 调用。 */
    private static final class RegistryAction extends AbstractAction {
        private static final long serialVersionUID = 1L;
        private final transient IdeAction delegate;

        RegistryAction(IdeAction delegate) {
            this.delegate = delegate;
            putValue(Action.NAME, delegate.title);
        }

        @Override
        public void actionPerformed(ActionEvent e) {
            if (!delegate.isEnabled()) {
                return;
            }
            try {
                delegate.body.run();
            } catch (RuntimeException ex) {
                Log.error("执行动作失败: " + delegate.id, ex);
            }
        }
    }
}
