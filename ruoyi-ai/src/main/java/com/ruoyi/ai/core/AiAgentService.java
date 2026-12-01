package com.ruoyi.ai.core;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.ruoyi.ai.config.AiProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * Agent 编排服务
 *
 * 实现 ReAct 风格工具调用循环：
 * 1. 将用户消息 + 系统提示词 + 工具定义发给 LLM
 * 2. 若 LLM 返回 tool_calls -> 本地执行工具 -> 结果回灌 -> 回到 1
 * 3. 若 LLM 返回纯文本 -> 作为最终回答返回
 * 4. 超过最大轮数强制收敛，返回已有信息
 *
 * 所有中间步骤通过 StepListener 回调，供前端实时展示"正在调用 XX 工具"
 */
@Service
public class AiAgentService {

    private static final Logger log = LoggerFactory.getLogger(AiAgentService.class);

    @Autowired
    private AiProperties props;

    @Autowired
    private LlmClient llmClient;

    @Autowired
    private GisToolRegistry toolRegistry;

    /** 一轮 Agent 执行结果 */
    public static class AgentResult {
        public final String answer;
        public final List<String> steps;

        public AgentResult(String answer, List<String> steps) {
            this.answer = answer;
            this.steps = steps;
        }
    }

    public interface StepListener {
        /** stepType: tool_start / tool_result / round */
        void onStep(String stepType, String detail);
    }

    /**
     * 执行一次完整 Agent 推理（非流式，供 SSE 接口与测试使用）
     */
    public AgentResult run(String userMessage, StepListener listener) {
        if (listener == null) {
            listener = (t, d) -> {};
        }
        List<String> steps = new ArrayList<>();

        ChatMessages messages = new ChatMessages();
        messages.system(props.getSystemPrompt());
        messages.user(userMessage);

        JSONArray tools = toolRegistry.getToolDefs();
        int maxRounds = props.getMaxToolRounds();

        for (int round = 1; round <= maxRounds; round++) {
            listener.onStep("round", "第 " + round + " 轮推理");
            JSONObject assistantMsg = llmClient.chat(messages.toArray(), tools);

            JSONArray toolCalls = assistantMsg.getJSONArray("tool_calls");
            String content = assistantMsg.getString("content");

            // 无工具调用 => 最终回答
            if (toolCalls == null || toolCalls.isEmpty()) {
                String answer = content != null ? content : "（模型未返回内容，请重试）";
                return new AgentResult(answer, steps);
            }

            // 记录 assistant tool_calls 消息
            messages.assistantToolCalls(toolCalls);

            // 逐个执行工具并回灌
            for (int i = 0; i < toolCalls.size(); i++) {
                JSONObject call = toolCalls.getJSONObject(i);
                String callId = call.getString("id");
                JSONObject fn = call.getJSONObject("function");
                String fnName = fn.getString("name");
                String fnArgs = fn.getString("arguments");

                String stepDesc = "调用工具 " + fnName + "(" + fnArgs + ")";
                log.info("Agent round {} {}", round, stepDesc);
                steps.add(stepDesc);
                listener.onStep("tool_start", stepDesc);

                String result = toolRegistry.execute(fnName, fnArgs);
                steps.add(fnName + " 完成");
                listener.onStep("tool_result", abbreviate(result));

                messages.toolResult(callId, result);
            }
        }

        // 达到最大轮数，让模型基于已有信息总结
        log.warn("Agent 达到最大工具轮数 {}，强制收敛", maxRounds);
        messages.user("已达到最大工具调用轮数，请基于以上已获取的信息直接给出最终回答。");
        JSONObject finalMsg = llmClient.chat(messages.toArray(), null);
        return new AgentResult(finalMsg.getString("content"), steps);
    }

    private String abbreviate(String s) {
        if (s == null) {
            return "";
        }
        return s.length() > 200 ? s.substring(0, 200) + "..." : s;
    }
}
