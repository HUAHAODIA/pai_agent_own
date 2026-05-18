package com.pai.agent.config;

import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.openai.OpenAiChatModel;
import org.springframework.ai.openai.OpenAiChatOptions;
import org.springframework.ai.openai.api.OpenAiApi;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.HashMap;
import java.util.Map;

@Configuration
public class SpringAiConfig {

    @Value("${pai.ai.providers.deepseek.api-key}")
    private String deepseekApiKey;

    @Value("${pai.ai.providers.deepseek.base-url}")
    private String deepseekBaseUrl;

    @Value("${pai.ai.providers.deepseek.model}")
    private String deepseekModel;

    @Value("${pai.ai.providers.zhipu.api-key}")
    private String zhipuApiKey;

    @Value("${pai.ai.providers.zhipu.base-url}")
    private String zhipuBaseUrl;

    @Value("${pai.ai.providers.zhipu.model}")
    private String zhipuModel;

    @Bean("deepseekChatModel")
    public OpenAiChatModel deepseekChatModel() {
        OpenAiApi api = new OpenAiApi(deepseekBaseUrl, deepseekApiKey);

        OpenAiChatOptions options = OpenAiChatOptions.builder()
                .model(deepseekModel)
                .temperature(0.7)
                .build();

        return new OpenAiChatModel(api, options);
    }

    @Bean("zhipuChatModel")
    public OpenAiChatModel zhipuChatModel() {
        OpenAiApi api = new OpenAiApi(zhipuBaseUrl, zhipuApiKey);

        OpenAiChatOptions options = OpenAiChatOptions.builder()
                .model(zhipuModel)
                .temperature(0.7)
                .build();

        return new OpenAiChatModel(api, options);
    }

    @Bean
    public Map<String, ChatModel> chatModelMap(
            OpenAiChatModel deepseekChatModel,
            OpenAiChatModel zhipuChatModel) {
        Map<String, ChatModel> map = new HashMap<>();
        map.put("deepseek", deepseekChatModel);
        map.put("zhipu", zhipuChatModel);
        map.put("deepseek-chat", deepseekChatModel);
        map.put("glm-4", zhipuChatModel);
        return map;
    }
}
