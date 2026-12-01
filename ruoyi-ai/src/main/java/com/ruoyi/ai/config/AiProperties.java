package com.ruoyi.ai.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * AI 助手配置
 *
 * 默认对接智谱开放平台 OpenAI 兼容端点（glm-4-flash 免费）。
 * 支持任何 OpenAI 协议兼容服务：DeepSeek / AIGW 网关 / OneAPI 等，
 * 只需修改 baseUrl / apiKey / model 三个配置项。
 *
 * application.yml 示例：
 * ai:
 *   assistant:
 *     enabled: true
 *     base-url: https://open.bigmodel.cn/api/paas/v4
 *     api-key: <在此填入你的 API Key>
 *     model: glm-4-flash
 */
@Component
@ConfigurationProperties(prefix = "ai.assistant")
public class AiProperties {

    /** 是否启用 AI 助手 */
    private boolean enabled = true;

    /** OpenAI 兼容端点地址 */
    private String baseUrl = "https://open.bigmodel.cn/api/paas/v4";

    /** API Key（部署时必填） */
    private String apiKey = "";

    /** 模型编号 */
    private String model = "glm-4-flash";

    /** 对话温度 */
    private double temperature = 0.3;

    /** Agent 工具调用最大轮数（防止死循环） */
    private int maxToolRounds = 5;

    /** 系统提示词 */
    private String systemPrompt =
            "你是 RuoYi-GeoServer 地理信息平台的智能助手，名叫小图。"
            + "你可以帮助用户查询平台图层、执行空间分析（缓冲区、相交、联合、差异、区域统计）。"
            + "回答使用简体中文，简洁专业。"
            + "当用户提出与 GIS 数据或分析相关的需求时，优先调用可用的工具完成任务，"
            + "不要编造图层名或分析结果；工具执行失败时如实说明原因并给出建议。";

    public boolean isEnabled() { return enabled; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; }

    public String getBaseUrl() { return baseUrl; }
    public void setBaseUrl(String baseUrl) { this.baseUrl = baseUrl; }

    public String getApiKey() { return apiKey; }
    public void setApiKey(String apiKey) { this.apiKey = apiKey; }

    public String getModel() { return model; }
    public void setModel(String model) { this.model = model; }

    public double getTemperature() { return temperature; }
    public void setTemperature(double temperature) { this.temperature = temperature; }

    public int getMaxToolRounds() { return maxToolRounds; }
    public void setMaxToolRounds(int maxToolRounds) { this.maxToolRounds = maxToolRounds; }

    public String getSystemPrompt() { return systemPrompt; }
    public void setSystemPrompt(String systemPrompt) { this.systemPrompt = systemPrompt; }
}
