package com.xiaobai.ide.core;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 全局动作表。
 *
 * <p>菜单、工具栏、快捷键绑定、Ctrl+Shift+A 动作搜索都从这里取数据，
 * 保证"能看到的功能"与"能按出来的快捷键"始终一致。</p>
 */
public final class ActionRegistry {

    private static final ActionRegistry INSTANCE = new ActionRegistry();

    private final Map<String, IdeAction> actions = new LinkedHashMap<String, IdeAction>();
    private final List<Runnable> listeners = new ArrayList<Runnable>();

    private ActionRegistry() {
    }

    public static ActionRegistry get() {
        return INSTANCE;
    }

    /** 注册动作（同 id 覆盖）。 */
    public void register(IdeAction action) {
        actions.put(action.id, action);
        for (Runnable l : listeners) {
            l.run();
        }
    }

    public void registerAll(List<IdeAction> list) {
        for (IdeAction a : list) {
            actions.put(a.id, a);
        }
        for (Runnable l : listeners) {
            l.run();
        }
    }

    public IdeAction find(String id) {
        return actions.get(id);
    }

    public void run(String id) {
        IdeAction a = actions.get(id);
        if (a != null) {
            a.run();
        }
    }

    /** 按分组归类，用于生成菜单。 */
    public Map<String, List<IdeAction>> byGroup() {
        Map<String, List<IdeAction>> map = new LinkedHashMap<String, List<IdeAction>>();
        for (IdeAction a : actions.values()) {
            List<IdeAction> list = map.get(a.group);
            if (list == null) {
                list = new ArrayList<IdeAction>();
                map.put(a.group, list);
            }
            list.add(a);
        }
        return map;
    }

    /** 全部动作（按注册顺序）。 */
    public List<IdeAction> all() {
        return Collections.unmodifiableList(new ArrayList<IdeAction>(actions.values()));
    }

    /** 按标题/额外关键字模糊搜索，用于 Ctrl+Shift+A。 */
    public List<IdeAction> search(String keyword) {
        List<IdeAction> result = new ArrayList<IdeAction>();
        if (keyword == null || keyword.trim().isEmpty()) {
            return all();
        }
        String k = keyword.trim().toLowerCase();
        for (IdeAction a : actions.values()) {
            if (a.title.toLowerCase().contains(k) || a.id.toLowerCase().contains(k)
                    || a.group.toLowerCase().contains(k)
                    || (a.keyText != null && a.keyText.toLowerCase().replace("+", "").contains(k.replace("+", "")))) {
                result.add(a);
            }
        }
        return result;
    }

    public void addChangeListener(Runnable r) {
        listeners.add(r);
    }
}
