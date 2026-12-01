package com.ruoyi.ai.controller;

import com.ruoyi.ai.config.AiProperties;
import com.ruoyi.ai.core.AiAgentService;
import com.ruoyi.ai.core.LlmClient;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.utils.SecurityUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * AI 智能助手接口
 *
 * POST /ai/chat/sync  同步对话（返回完整结果）
 * GET  /ai/chat/stream 对话框 SSE 流式接口（过程步骤 + 最终回答分块推送）
 * GET  /ai/status      服务状态探测（是否已配置 Key）
 */
@RestController
@RequestMapping("/ai")
public class AiChatController extends BaseController {

    @Autowired
    private AiAgentService agentService;

    @Autowired
    private AiProperties props;

    @Autowired
    private LlmClient llmClient;

    private final ExecutorService executor = Executors.newCachedThreadPool();

    /**
     * 服务状态（前端据此决定是否展示对话框）
     */
    @GetMapping("/status")
    public AjaxResult status() {
        Map<String, Object> data = new HashMap<>();
        data.put("enabled", props.isEnabled());
        data.put("keyConfigured", llmClient.isReady());
        data.put("model", props.getModel());
        return success(data);
    }

    /**
     * 同步对话：一次返回工具调用过程与最终回答
     */
    @PreAuthorize("@ss.hasPermi('ai:chat:query')")
    @PostMapping("/chat/sync")
    public AjaxResult chatSync(@RequestBody Map<String, String> body) {
        if (!props.isEnabled()) {
            return error("AI 助手未启用");
        }
        String message = body.get("message");
        if (message == null || message.trim().isEmpty()) {
            return error("消息不能为空");
        }
        long start = System.currentTimeMillis();
        AiAgentService.AgentResult result = agentService.run(message.trim(), null);
        Map<String, Object> data = new HashMap<>();
        data.put("answer", result.answer);
        data.put("steps", result.steps);
        data.put("elapsedMs", System.currentTimeMillis() - start);
        data.put("user", currentUsername());
        return success(data);
    }

    /**
     * SSE 流式对话：先推过程步骤事件，再逐段推回答文本
     * 前端: new EventSource('/ai/chat/stream?message=...')
     */
    @PreAuthorize("@ss.hasPermi('ai:chat:query')")
    @GetMapping(value = "/chat/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter chatStream(@RequestParam("message") String message) {
        SseEmitter emitter = new SseEmitter(300_000L); // 5 分钟超时
        if (!props.isEnabled()) {
            sendErrorAndComplete(emitter, "AI 助手未启用");
            return emitter;
        }
        if (message == null || message.trim().isEmpty()) {
            sendErrorAndComplete(emitter, "消息不能为空");
            return emitter;
        }

        executor.execute(() -> {
            try {
                emitter.send(SseEmitter.event().name("start").data(
                        "{\"user\":\"" + currentUsername() + "\"}"));

                AiAgentService.AgentResult result = agentService.run(message.trim(),
                        (stepType, detail) -> {
                            try {
                                JSONObjectLike payload = new JSONObjectLike();
                                payload.put("type", stepType);
                                payload.put("detail", detail);
                                emitter.send(SseEmitter.event().name("step").data(payload.toJson()));
                            } catch (IOException ignore) {
                                // 客户端断开则静默
                            }
                        });

                // 分段推送最终回答，模拟打字机效果
                String answer = result.answer != null ? result.answer : "";
                int chunkSize = 64;
                for (int i = 0; i < answer.length(); i += chunkSize) {
                    String chunk = answer.substring(i, Math.min(answer.length(), i + chunkSize));
                    emitter.send(SseEmitter.event().name("answer").data(escapeJson(chunk)));
                    Thread.sleep(20);
                }
                emitter.send(SseEmitter.event().name("done").data("[DONE]"));
                emitter.complete();
            } catch (Exception e) {
                logger.error("AI 流式对话异常: {}", e.getMessage(), e);
                sendErrorAndComplete(emitter, e.getMessage());
            }
        });
        return emitter;
    }

    private String currentUsername() {
        try {
            return SecurityUtils.getUsername();
        } catch (Exception e) {
            return "anonymous";
        }
    }

    private void sendErrorAndComplete(SseEmitter emitter, String msg) {
        try {
            emitter.send(SseEmitter.event().name("error").data(escapeJson(msg)));
            emitter.complete();
        } catch (IOException ignore) {
        }
    }

    private String escapeJson(String s) {
        if (s == null) {
            return "";
        }
        return s.replace("\\", "\\\\").replace("\"", "\\\"")
                .replace("\n", "\\n").replace("\r", "\\r").replace("\t", "\\t");
    }

    /** 轻量 JSON 构造（避免引入额外依赖） */
    private static class JSONObjectLike {
        private final StringBuilder sb = new StringBuilder("{");

        public JSONObjectLike put(String k, String v) {
            if (sb.length() > 1) {
                sb.append(',');
            }
            sb.append('"').append(k).append("\":\"").append(
                    v == null ? "" : v.replace("\\", "\\\\").replace("\"", "\\\"")
                            .replace("\n", "\\n").replace("\r", "\\r")).append('"');
            return this;
        }

        public String toJson() {
            return sb.append('}').toString();
        }
    }
}
