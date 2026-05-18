package com.pai.agent.node;

import com.pai.agent.engine.WorkflowState;
import com.pai.agent.model.enums.NodeType;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Component
public class RAGNodeAction implements NodeAction {

    private final Map<String, ChatModel> chatModelMap;

    @Autowired(required = false)
    private VectorStore vectorStore;

    public RAGNodeAction(@Qualifier("chatModelMap") Map<String, ChatModel> chatModelMap) {
        this.chatModelMap = chatModelMap;
    }

    @Override
    public NodeType getType() {
        return NodeType.RAG;
    }

    @Override
    public Map<String, Object> apply(WorkflowState state) {
        String nodeKey = state.getCurrentNodeKey();
        Map<String, Object> config = state.getNodeConfig(nodeKey);
        log.info("RAGNodeAction executing for node: {}", nodeKey);

        String model = (String) config.getOrDefault("model", "deepseek-chat");

        @SuppressWarnings("unchecked")
        Map<String, String> inputMapping = (Map<String, String>) config.getOrDefault("inputMapping", new HashMap<>());
        String query = resolveQuery(state, inputMapping);

        String context = "";

        // Vector search (if VectorStore is available)
        if (vectorStore != null) {
            try {
                List<org.springframework.ai.document.Document> docs = vectorStore.similaritySearch(
                        SearchRequest.query(query).withTopK(5)
                );
                context = docs.stream()
                        .map(doc -> doc.getText())
                        .collect(Collectors.joining("\n\n"));
                log.info("RAGNodeAction retrieved {} documents for node: {}", docs.size(), nodeKey);
            } catch (Exception e) {
                log.warn("VectorStore search failed: {}", e.getMessage());
            }
        } else {
            log.info("VectorStore not available, using LLM without RAG context");
        }

        String systemPrompt = context.isEmpty()
                ? "你是一位种植科医学专家，请根据你的专业知识回答问题。"
                : "基于以下检索到的参考资料回答问题。如果资料中没有相关内容，请说明。\n\n参考资料：\n" + context;

        ChatModel chatModel = chatModelMap.get(model);
        if (chatModel == null) {
            chatModel = chatModelMap.get("deepseek");
        }

        if (chatModel == null) {
            return Map.of("response", "Error: No ChatModel configured for " + model);
        }

        var prompt = new Prompt(List.of(
                new SystemMessage(systemPrompt),
                new UserMessage(query)
        ));

        var response = chatModel.call(prompt);
        String responseText = response.getResult().getOutput().getText();

        Map<String, Object> output = new HashMap<>();
        output.put("response", responseText);
        return output;
    }

    private String resolveQuery(WorkflowState state, Map<String, String> inputMapping) {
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
            return "种植科";
        }

        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, String> entry : inputMapping.entrySet()) {
            Object value = state.resolveInput(entry.getValue());
            if (value != null) {
                if (sb.length() > 0) sb.append(" ");
                sb.append(value);
            }
        }
        return sb.length() > 0 ? sb.toString() : "种植科";
    }
}
