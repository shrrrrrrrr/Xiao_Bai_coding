package com.xiaobai.ide.core;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

/**
 * 极简服务注册表（Service Locator）。
 *
 * <p>IDE 的各个模块（编辑器核心、终端、调试控制台、资源管理器、运行与调试、Markdown 编辑器、
 * Word 编辑器、AI 服务）都只依赖 {@code com.xiaobai.ide.api} 中的接口，通过本注册表完成装配，
 * 以便各模块可以独立开发、独立替换。</p>
 *
 * <p>典型用法：</p>
 * <pre>
 * // 其它同学在自己的模块启动时注册实现
 * ServiceRegistry.get().register(TerminalService.class, myTerminalImpl);
 *
 * // 编辑器核心在需要时获取（可能尚未实现）
 * ServiceRegistry.get().get(TerminalService.class)
 *         .ifPresent(t -&gt; t.showAndFocus());
 * </pre>
 *
 * <p>未注册时编辑器核心不会崩溃，而是降级为占位面板/提示信息，这正是"先定接口、后接实现"的关键。</p>
 */
public final class ServiceRegistry {

    private static final ServiceRegistry INSTANCE = new ServiceRegistry();

    private final Map<Class<?>, Object> services = new ConcurrentHashMap<Class<?>, Object>();
    private final CopyOnWriteArrayList<Consumer<Class<?>>> registrationListeners =
            new CopyOnWriteArrayList<Consumer<Class<?>>>();

    private ServiceRegistry() {
    }

    public static ServiceRegistry get() {
        return INSTANCE;
    }

    /**
     * 注册（或替换）某个接口的实现。
     *
     * @param type 接口类型，必须与实现类兼容
     * @param impl 实现实例
     */
    public <T> void register(Class<T> type, T impl) {
        if (type == null || impl == null) {
            throw new IllegalArgumentException("type/impl 不能为 null");
        }
        services.put(type, impl);
        Log.info("服务已注册: " + type.getSimpleName() + " -> " + impl.getClass().getName());
        for (Consumer<Class<?>> listener : registrationListeners) {
            listener.accept(type);
        }
    }

    /** 注销某个服务（主要用于测试）。 */
    public void unregister(Class<?> type) {
        services.remove(type);
    }

    /** 获取实现，未注册时返回空，调用方必须处理"未接入"的降级路径。 */
    @SuppressWarnings("unchecked")
    public <T> Optional<T> get(Class<T> type) {
        Object impl = services.get(type);
        return impl == null ? Optional.<T>empty() : Optional.of((T) impl);
    }

    /** 获取实现，未注册时返回 null。 */
    @SuppressWarnings("unchecked")
    public <T> T getOrNull(Class<T> type) {
        return (T) services.get(type);
    }

    /** 是否已经接入该服务。 */
    public boolean isAvailable(Class<?> type) {
        return services.containsKey(type);
    }

    /** 监听"某个服务被注册"事件，用于占位面板自动替换为真实实现。 */
    public void addRegistrationListener(Consumer<Class<?>> listener) {
        registrationListeners.add(listener);
    }

    public void removeRegistrationListener(Consumer<Class<?>> listener) {
        registrationListeners.remove(listener);
    }
}
