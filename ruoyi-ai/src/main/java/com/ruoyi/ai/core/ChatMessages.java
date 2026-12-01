package com.ruoyi.ai.core;

import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * OpenAI Chat Completions 消息构造工具
 * 统一管理对话消息结构，兼容 OpenAI function calling 协议
 */
public class ChatMessages {

    /** role -> content 顺序敏感，用 LinkedHashMap 保存完整消息列表 */
    private final JSONArray messages = new JSONArray();

    public ChatMessages system(String content) {
        JSONObject m = new JSONObject();
        m.put("role", "system");
        m.put("content", content);
        messages.add(m);
        return this;
    }

    public ChatMessages user(String content) {
        JSONObject m = new JSONObject();
        m.put("role", "user");
        m.put("content", content);
        messages.add(m);
        return this;
    }

    /** 追加 assistant 发起的 tool_calls 消息 */
    public ChatMessages assistantToolCalls(JSONArray toolCalls) {
        JSONObject m = new JSONObject();
        m.put("role", "assistant");
        m.put("content", "");
        m.put("tool_calls", toolCalls);
        messages.add(m);
        return this;
    }

    /** 追加工具执行结果消息 */
    public ChatMessages toolResult(String toolCallId, String content) {
        JSONObject m = new JSONObject();
        m.put("role", "tool");
        m.put("tool_call_id", toolCallId);
        m.put("content", content);
        messages.add(m);
        return this;
    }

    public JSONArray toArray() {
        return messages;
    }

    /** 最近一条 user 消息文本（用于日志/调试） */
    public String lastUserText() {
        for (int i = messages.size() - 1; i >= 0; i--) {
            JSONObject m = messages.getJSONObject(i);
            if ("user".equals(m.getString("role"))) {
                return m.getString("content");
            }
        }
        return "";
    }

    /** 深拷贝，供多轮重放 */
    public ChatMessages copy() {
        ChatMessages c = new ChatMessages();
        c.messages.addAll(messages);
        return c;
    }

    /** OpenAI tools 参数格式：name/description/parameters(JSON Schema) */
    public static JSONObject toolDef(String name, String description, Map<String, Object> properties, java.util.List<String> required) {
        JSONObject params = new JSONObject();
        params.put("type", "object");
        JSONObject props = new JSONObject(new LinkedHashMap<>());
        for (Map.Entry<String, Object> e : properties.entrySet()) {
            JSONObject schema = new JSONObject(new LinkedHashMap<>());
            @SuppressWarnings("unchecked")
            Map<String, Object> def = (Map<String, Object>) e.getValue();
            for (Map.Entry<String, Object> s : def.entrySet()) {
                schema.put(s.getKey(), s.getValue());
            }
            props.put(e.getKey(), schema);
        }
        params.put("properties", props);
        if (required != null) {
            params.put("required", required);
        }
        JSONObject tool = new JSONObject();
        tool.put("type", "function");
        JSONObject fn = new JSONObject();
        fn.put("name", name);
        fn.put("description", description);
        fn.put("parameters", params);
        tool.put("function", fn);
        return tool;
    }
}
