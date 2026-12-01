package com.ruoyi.ai;

import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;

/**
 * AI 模块自动装配
 * 由 ruoyi-admin 的启动类通过扫描或此类触发加载
 */
@Configuration
@ComponentScan("com.ruoyi.ai")
public class AiApplication {
}
