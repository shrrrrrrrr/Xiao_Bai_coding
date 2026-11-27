package com.xiaobai.ide.api;

import com.xiaobai.ide.core.ServiceRegistry;

import java.util.Optional;

/**
 * 服务门面：把 {@link ServiceRegistry} 的查找收敛到一处，并提供"未接入"时的统一提示。
 *
 * <p>编辑器核心的其它代码只调用本类，不直接访问注册表，这样将来替换成
 * OSGi/Spring 之类的容器时只需改这一个文件。</p>
 */
public final class IdeServices {

    private IdeServices() {
    }

    public static <T> void register(Class<T> type, T impl) {
        ServiceRegistry.get().register(type, impl);
    }

    public static <T> Optional<T> find(Class<T> type) {
        return ServiceRegistry.get().get(type);
    }

    public static <T> T orNull(Class<T> type) {
        return ServiceRegistry.get().getOrNull(type);
    }

    public static boolean available(Class<?> type) {
        return ServiceRegistry.get().isAvailable(type);
    }

    /** 某个服务的中文名，用于占位面板与提示。 */
    public static String displayName(Class<?> type) {
        if (type == TerminalService.class) {
            return "终端";
        }
        if (type == DebugConsoleService.class) {
            return "调试控制台";
        }
        if (type == ProjectExplorerService.class) {
            return "资源管理器";
        }
        if (type == RunDebugService.class) {
            return "运行与调试";
        }
        if (type == MarkdownViewService.class) {
            return "Markdown 编辑器";
        }
        if (type == WordViewService.class) {
            return "Word 编辑器";
        }
        if (type == AiService.class) {
            return "AI 服务";
        }
        return type.getSimpleName();
    }
}
