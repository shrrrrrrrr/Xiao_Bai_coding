package com.xiaobai.ide.api;

/**
 * 【对接接口 · AI 服务】由"AI 接入"模块的同学实现，或直接使用本仓库自带的
 * {@code com.xiaobai.ide.report.HttpAiService}。
 *
 * <p>IDE 只依赖"给一段提示词，返回一段文字"这一最小契约，因此无论后端是
 * OpenAI 兼容接口、学校自建网关还是本地大模型，都可以直接接入。</p>
 *
 * <h3>接入方式</h3>
 * <pre>
 * ServiceRegistry.get().register(AiService.class, new MyAiService());
 * </pre>
 */
public interface AiService {

    /** 一次对话请求。 */
    final class Request {
        /** 系统提示词，用于约束输出格式。 */
        public final String systemPrompt;
        /** 用户提示词，包含从注释中提取的素材。 */
        public final String userPrompt;
        /** 采样温度，0 表示尽量稳定。 */
        public final double temperature;
        /** 最大输出 token 数。 */
        public final int maxTokens;

        public Request(String systemPrompt, String userPrompt) {
            this(systemPrompt, userPrompt, 0.4, 1200);
        }

        public Request(String systemPrompt, String userPrompt, double temperature, int maxTokens) {
            this.systemPrompt = systemPrompt;
            this.userPrompt = userPrompt;
            this.temperature = temperature;
            this.maxTokens = maxTokens;
        }
    }

    /** AI 调用失败。 */
    class AiException extends Exception {
        private static final long serialVersionUID = 1L;

        public AiException(String message) {
            super(message);
        }

        public AiException(String message, Throwable cause) {
            super(message, cause);
        }
    }

    /**
     * 同步调用，返回模型输出文本。
     * <p>注意：实现方无需切线程，IDE 会在后台线程调用本方法。</p>
     */
    String complete(Request request) throws AiException;

    /** 服务名，用于状态栏显示（例如 "OpenAI:gpt-4o-mini" / "离线启发式"）。 */
    String name();
}
