package com.xiaobai.ide.report;

import com.xiaobai.ide.api.AiService;
import com.xiaobai.ide.core.IoUtils;
import com.xiaobai.ide.core.Json;
import com.xiaobai.ide.core.Log;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * OpenAI 兼容的 HTTP 实现（也适用于 DeepSeek、通义、Kimi、vLLM、Ollama 等
 * 提供了 {@code /v1/chat/completions} 的服务）。
 *
 * <p>只用 {@link HttpURLConnection}，不引入任何 HTTP 客户端依赖。</p>
 *
 * <p>配置项（{@code ~/.xiaobai-ide/settings.properties}）：</p>
 * <pre>
 * ai.provider = http
 * ai.baseUrl  = https://api.deepseek.com/v1
 * ai.model    = deepseek-chat
 * ai.apiKey   = sk-xxxx
 * ai.timeoutSeconds = 60
 * </pre>
 */
public final class HttpAiService implements AiService {

    private final String baseUrl;
    private final String apiKey;
    private final String model;
    private final int timeoutSeconds;

    public HttpAiService(String baseUrl, String apiKey, String model, int timeoutSeconds) {
        String url = baseUrl == null ? "" : baseUrl.trim();
        while (url.endsWith("/")) {
            url = url.substring(0, url.length() - 1);
        }
        this.baseUrl = url;
        this.apiKey = apiKey == null ? "" : apiKey.trim();
        this.model = model == null || model.trim().isEmpty() ? "gpt-4o-mini" : model.trim();
        this.timeoutSeconds = timeoutSeconds <= 0 ? 60 : timeoutSeconds;
    }

    @Override
    public String name() {
        return "HTTP:" + model;
    }

    @Override
    public String complete(Request request) throws AiException {
        if (baseUrl.isEmpty()) {
            throw new AiException("未配置 AI 服务地址（ai.baseUrl）");
        }
        Map<String, Object> body = new LinkedHashMap<String, Object>();
        body.put("model", model);
        List<Object> messages = new ArrayList<Object>();
        Map<String, Object> system = new LinkedHashMap<String, Object>();
        system.put("role", "system");
        system.put("content", request.systemPrompt);
        messages.add(system);
        Map<String, Object> user = new LinkedHashMap<String, Object>();
        user.put("role", "user");
        user.put("content", request.userPrompt);
        messages.add(user);
        body.put("messages", messages);
        body.put("temperature", Double.valueOf(request.temperature));
        body.put("max_tokens", Integer.valueOf(request.maxTokens));
        body.put("stream", Boolean.FALSE);

        String json = Json.stringify(body);
        String endpoint = baseUrl.endsWith("/chat/completions") ? baseUrl : baseUrl + "/chat/completions";

        HttpURLConnection connection = null;
        try {
            connection = (HttpURLConnection) new URL(endpoint).openConnection();
            connection.setRequestMethod("POST");
            connection.setConnectTimeout(timeoutSeconds * 1000);
            connection.setReadTimeout(timeoutSeconds * 1000);
            connection.setDoOutput(true);
            connection.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
            connection.setRequestProperty("Accept", "application/json");
            if (!apiKey.isEmpty()) {
                connection.setRequestProperty("Authorization", "Bearer " + apiKey);
            }
            try (OutputStream out = connection.getOutputStream()) {
                out.write(json.getBytes(StandardCharsets.UTF_8));
            }
            int code = connection.getResponseCode();
            String response = readAll(code >= 400 ? connection.getErrorStream() : connection.getInputStream());
            if (code < 200 || code >= 300) {
                throw new AiException("AI 接口返回 " + code + "：" + IoUtils.decode(response.getBytes(StandardCharsets.UTF_8)));
            }
            String content = extractContent(response);
            if (content == null || content.trim().isEmpty()) {
                throw new AiException("AI 返回内容为空：" + trim(response));
            }
            return content.trim();
        } catch (IOException e) {
            throw new AiException("调用 AI 接口失败：" + e.getMessage(), e);
        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }
    }

    /** 从响应 JSON 中抽取正文，兼容 OpenAI 与部分国产网关。 */
    @SuppressWarnings("unchecked")
    static String extractContent(String response) {
        Map<String, Object> root = Json.parseObject(response);
        Object choices = root.get("choices");
        if (choices instanceof List && !((List<Object>) choices).isEmpty()) {
            Object first = ((List<Object>) choices).get(0);
            if (first instanceof Map) {
                String content = Json.stringAt((Map<String, Object>) first, "message", "content");
                if (content != null) {
                    return content;
                }
                content = Json.stringAt((Map<String, Object>) first, "text");
                if (content != null) {
                    return content;
                }
            }
        }
        // 兼容 Anthropic 风格 {content:[{type,text}]}
        Object content = root.get("content");
        if (content instanceof List && !((List<Object>) content).isEmpty()) {
            Object first = ((List<Object>) content).get(0);
            if (first instanceof Map) {
                String text = Json.stringAt((Map<String, Object>) first, "text");
                if (text != null) {
                    return text;
                }
            }
        }
        // 兼容 {output_text: "..."}
        Object output = root.get("output_text");
        return output == null ? null : String.valueOf(output);
    }

    private static String readAll(InputStream in) throws IOException {
        if (in == null) {
            return "";
        }
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buffer = new byte[4096];
        int read;
        while ((read = in.read(buffer)) > 0) {
            out.write(buffer, 0, read);
        }
        return IoUtils.decode(out.toByteArray());
    }

    private static String trim(String text) {
        return text == null ? "" : (text.length() > 200 ? text.substring(0, 200) + "…" : text);
    }

    /** 便捷工厂：从设置读取。 */
    public static HttpAiService fromSettings(com.xiaobai.ide.core.Settings settings) {
        String baseUrl = settings.getString("ai.baseUrl", "");
        Log.info("AI 服务地址: " + baseUrl);
        return new HttpAiService(baseUrl,
                settings.getString("ai.apiKey", ""),
                settings.getString("ai.model", "gpt-4o-mini"),
                settings.getInt("ai.timeoutSeconds", 60));
    }
}
