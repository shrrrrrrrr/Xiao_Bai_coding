package com.xiaobai.ide.core;

import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

/**
 * 进程内事件总线。
 *
 * <p>模块之间不直接持有对方引用，而是通过事件解耦：编辑器只负责发出
 * {@link com.xiaobai.ide.core.events.DocumentChangedEvent}，
 * Markdown 同步器、状态栏、AI 面板各自订阅。</p>
 *
 * <p>为保证 Swing 组件安全，发布时若当前不是事件分发线程（EDT），会
 * {@link javax.swing.SwingUtilities#invokeLater} 投递到 EDT。</p>
 */
public final class EventBus {

    private static final EventBus INSTANCE = new EventBus();

    /** 订阅者包装：类型 + 回调，保证类型安全。 */
    private static final class Subscription {
        final Class<?> type;
        final Consumer<Object> callback;

        Subscription(Class<?> type, Consumer<Object> callback) {
            this.type = type;
            this.callback = callback;
        }
    }

    private final CopyOnWriteArrayList<Subscription> subscriptions =
            new CopyOnWriteArrayList<Subscription>();

    private EventBus() {
    }

    public static EventBus get() {
        return INSTANCE;
    }

    /** 订阅某一类事件（含其子类）。 */
    public <T> void subscribe(Class<T> type, Consumer<T> consumer) {
        subscriptions.add(new Subscription(type, castConsumer(consumer)));
    }

    /** 取消订阅。 */
    public <T> void unsubscribe(Class<T> type, Consumer<T> consumer) {
        for (Subscription s : subscriptions) {
            if (s.type == type && s.callback == consumer) {
                subscriptions.remove(s);
            }
        }
    }

    /** 发布事件；异步投递到 EDT。 */
    public void publish(final Object event) {
        if (event == null) {
            return;
        }
        if (javax.swing.SwingUtilities.isEventDispatchThread()) {
            dispatch(event);
        } else {
            javax.swing.SwingUtilities.invokeLater(new Runnable() {
                @Override
                public void run() {
                    dispatch(event);
                }
            });
        }
    }

    /** 在调用线程同步分发（仅供测试与非 UI 场景使用）。 */
    public void publishSync(Object event) {
        dispatch(event);
    }

    private void dispatch(Object event) {
        for (Subscription s : subscriptions) {
            if (s.type.isInstance(event)) {
                try {
                    s.callback.accept(event);
                } catch (RuntimeException e) {
                    Log.error("事件处理失败: " + event.getClass().getSimpleName(), e);
                }
            }
        }
    }

    @SuppressWarnings("unchecked")
    private static <T> Consumer<Object> castConsumer(final Consumer<T> consumer) {
        return new Consumer<Object>() {
            @Override
            public void accept(Object o) {
                consumer.accept((T) o);
            }
        };
    }
}
