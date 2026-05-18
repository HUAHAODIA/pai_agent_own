package com.pai.agent.node;

import com.pai.agent.engine.WorkflowState;
import com.pai.agent.model.enums.NodeType;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

@Slf4j
@Component
public class LLMNodeAction implements NodeAction {

    private final Map<String, ChatModel> chatModelMap;

    public LLMNodeAction(@Qualifier("chatModelMap") Map<String, ChatModel> chatModelMap) {
        this.chatModelMap = chatModelMap;
    }

    @Override
    public NodeType getType() {
        return NodeType.LLM;
    }

    @Override
    public Map<String, Object> apply(WorkflowState state) {
        String nodeKey = state.getCurrentNodeKey();
        Map<String, Object> config = state.getNodeConfig(nodeKey);
        log.info("LLMNodeAction executing for node: {}", nodeKey);

        // Read config
        String model = (String) config.getOrDefault("model", "deepseek-chat");
        String systemPrompt = (String) config.getOrDefault("systemPrompt", "You are a helpful assistant.");

        // Resolve input
        @SuppressWarnings("unchecked")
        Map<String, String> inputMapping = (Map<String, String>) config.getOrDefault("inputMapping", new HashMap<>());
        String userMessage = resolveUserMessage(state, inputMapping);

        // Get the appropriate ChatModel
        ChatModel chatModel = chatModelMap.get(model);
        if (chatModel == null) {
            chatModel = chatModelMap.get("deepseek");  // fallback
        }

        if (chatModel == null) {
            log.error("No ChatModel available for model: {}", model);
            return Map.of("response", "Error: No ChatModel configured for " + model);
        }

        // Call LLM
        var systemMessage = new SystemMessage(systemPrompt);
        var userMsg = new UserMessage(userMessage);
        var prompt = new Prompt(java.util.List.of(systemMessage, userMsg));

        var response = chatModel.call(prompt);
        String responseText = response.getResult().getOutput().getText();

        log.info("LLMNodeAction completed for node: {}, response length: {}", nodeKey, responseText.length());

        Map<String, Object> output = new HashMap<>();
        output.put("response", responseText);
        return output;
    }

    private String resolveUserMessage(WorkflowState state, Map<String, String> inputMapping) {
        if (inputMapping == null || inputMapping.isEmpty()) {
            Map<String, Object> outputs = state.getNodeOutputs();
            if (!outputs.isEmpty()) {
                Object lastOutput = outputs.values().stream().reduce((first, second) -> second).orElse("");
                if (lastOutput instanceof Map) {
                    Object resp = ((Map<?, ?>) lastOutput).get("response");
                    return resp != null ? String.valueOf(resp) : String.valueOf(lastOutput);
                }
                return String.valueOf(lastOutput);
            }
            return "请开始分析";
        }

        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, String> entry : inputMapping.entrySet()) {
            Object value = state.resolveInput(entry.getValue());
            if (value != null) {
                if (sb.length() > 0) sb.append("\n");
                sb.append(entry.getKey()).append(": ").append(value);
            }
        }
        return sb.length() > 0 ? sb.toString() : "请开始分析";
    }
}
