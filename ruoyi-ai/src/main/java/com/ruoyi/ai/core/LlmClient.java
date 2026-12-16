package com.ruoyi.ai.core;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.ruoyi.ai.config.AiProperties;
import okhttp3.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.util.concurrent.TimeUnit;

/**
 * OpenAI 兼容协议 LLM 客户端
 * 支持 chat completions 与流式输出，兼容智谱/DeepSeek/AIGW/OneAPI 等网关
 */
@Component
public class LlmClient {

    private static final Logger log = LoggerFactory.getLogger(LlmClient.class);

    @Autowired
    private AiProperties props;

    private final OkHttpClient http = new OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(180, TimeUnit.SECONDS)
            .writeTimeout(60, TimeUnit.SECONDS)
            .build();

    /** 请求体是否配置完整 */
    public boolean isReady() {
        return props.getApiKey() != null && !props.getApiKey().trim().isEmpty()
                && !props.getApiKey().contains("<");
    }

    /**
     * 非流式对话（Agent 工具循环内部使用）
     *
     * @param messages 完整消息数组
     * @param tools    tools 定义，可为 null
     * @return 助手消息 JSON（含 content 与 tool_calls）
     */
    public JSONObject chat(JSONArray messages, JSONArray tools) {
        if (!isReady()) {
            throw new IllegalStateException("AI 助手未配置 API Key，请在 application.yml 的 ai.assistant.api-key 中填入");
        }
        JSONObject body = new JSONObject();
        body.put("model", props.getModel());
        body.put("messages", messages);
        body.put("temperature", props.getTemperature());
        if (tools != null && !tools.isEmpty()) {
            body.put("tools", tools);
            body.put("tool_choice", "auto");
        }

        Request request = new Request.Builder()
                .url(props.getBaseUrl() + "/chat/completions")
                .header("Authorization", "Bearer " + props.getApiKey())
                .header("Content-Type", "application/json")
                .post(RequestBody.create(body.toJSONString(), MediaType.parse("application/json")))
                .build();

        log.info("LLM 请求: url={}, bodyLen={}, body={}", request.url(), body.toJSONString().length(), abbreviate(body.toJSONString(), 800));

        try (Response resp = http.newCall(request).execute()) {
            String respBody = resp.body() != null ? resp.body().string() : "";
            if (!resp.isSuccessful()) {
                log.error("LLM 调用失败 http={} body={}", resp.code(), abbreviate(respBody));
                throw new IllegalStateException("LLM 调用失败 HTTP " + resp.code() + ": " + abbreviate(respBody));
            }
            JSONObject respJson = JSON.parseObject(respBody);
            JSONArray choices = respJson.getJSONArray("choices");
            if (choices == null || choices.isEmpty()) {
                throw new IllegalStateException("LLM 返回为空: " + abbreviate(respBody));
            }
            return choices.getJSONObject(0).getJSONObject("message");
        } catch (IllegalStateException e) {
            throw e;
        } catch (IOException e) {
            throw new RuntimeException("调用大模型失败: " + e.getMessage(), e);
        }
    }

    /**
     * 流式对话接口：通过 callback 逐段返回文本
     *
     * @param messages 消息数组
     * @param onDelta  每段文本回调
     */
    public void chatStream(JSONArray messages, StreamCallback onDelta) {
        if (!isReady()) {
            throw new IllegalStateException("AI 助手未配置 API Key，请在 application.yml 的 ai.assistant.api-key 中填入");
        }
        JSONObject body = new JSONObject();
        body.put("model", props.getModel());
        body.put("messages", messages);
        body.put("temperature", props.getTemperature());
        body.put("stream", true);

        Request request = new Request.Builder()
                .url(props.getBaseUrl() + "/chat/completions")
                .header("Authorization", "Bearer " + props.getApiKey())
                .header("Content-Type", "application/json")
                .header("Accept", "text/event-stream")
                .post(RequestBody.create(body.toJSONString(), MediaType.parse("application/json")))
                .build();

        try (Response resp = http.newCall(request).execute()) {
            if (!resp.isSuccessful()) {
                String err = resp.body() != null ? resp.body().string() : "";
                throw new IOException("LLM 流式调用失败 HTTP " + resp.code() + ": " + abbreviate(err));
            }
            if (resp.body() == null) {
                throw new IOException("LLM 流式响应为空");
            }
            BufferedReader reader = new BufferedReader(new InputStreamReader(resp.body().byteStream(), "UTF-8"));
            String line;
            while ((line = reader.readLine()) != null) {
                if (!line.startsWith("data:")) {
                    continue;
                }
                String data = line.substring(5).trim();
                if ("[DONE]".equals(data)) {
                    break;
                }
                try {
                    JSONObject chunk = JSON.parseObject(data);
                    JSONArray choices = chunk.getJSONArray("choices");
                    if (choices == null || choices.isEmpty()) {
                        continue;
                    }
                    JSONObject delta = choices.getJSONObject(0).getJSONObject("delta");
                    if (delta != null) {
                        String content = delta.getString("content");
                        if (content != null && !content.isEmpty()) {
                            onDelta.onDelta(content);
                        }
                    }
                } catch (Exception parseErr) {
                    log.debug("跳过无法解析的流式分片: {}", abbreviate(data));
                }
            }
        } catch (IOException e) {
            throw new RuntimeException("LLM 流式调用失败: " + e.getMessage(), e);
        }
    }

    public interface StreamCallback {
        void onDelta(String text);
    }

    private String abbreviate(String s) {
        return abbreviate(s, 300);
    }

    private String abbreviate(String s, int max) {
        if (s == null) {
            return "";
        }
        return s.length() > max ? s.substring(0, max) + "..." : s;
    }
}
