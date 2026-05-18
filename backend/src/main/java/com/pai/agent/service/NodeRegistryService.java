package com.pai.agent.service;

import com.pai.agent.model.enums.NodeType;
import com.pai.agent.model.dto.NodeDto;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class NodeRegistryService {

    private final Map<NodeType, Map<String, Object>> nodeTypeSchemas = new HashMap<>();

    public NodeRegistryService() {
        // LLM Node schema
        Map<String, Object> llmSchema = new LinkedHashMap<>();
        llmSchema.put("model", "deepseek-chat");
        llmSchema.put("systemPrompt", "");
        llmSchema.put("temperature", 0.7);
        llmSchema.put("maxTokens", 2048);
        llmSchema.put("inputMapping", new HashMap<String, String>());
        nodeTypeSchemas.put(NodeType.LLM, llmSchema);

        // Tool Node schema
        Map<String, Object> toolSchema = new LinkedHashMap<>();
        toolSchema.put("toolId", "score_calculator");
        toolSchema.put("parameters", new HashMap<String, Object>());
        toolSchema.put("timeout", 30000);
        nodeTypeSchemas.put(NodeType.TOOL, toolSchema);

        // RAG Node schema
        Map<String, Object> ragSchema = new LinkedHashMap<>();
        ragSchema.put("knowledgeBaseId", "");
        ragSchema.put("topK", 5);
        ragSchema.put("similarityThreshold", 0.7);
        ragSchema.put("model", "deepseek-chat");
        nodeTypeSchemas.put(NodeType.RAG, ragSchema);

        // Human Node schema
        Map<String, Object> humanSchema = new LinkedHashMap<>();
        humanSchema.put("prompt", "请审核此内容");
        humanSchema.put("role", "teacher");
        humanSchema.put("approvalType", "approve_reject");
        humanSchema.put("timeout", 3600000);
        nodeTypeSchemas.put(NodeType.HUMAN, humanSchema);
    }

    public List<Map<String, Object>> listNodeTypes() {
        List<Map<String, Object>> result = new ArrayList<>();
        for (Map.Entry<NodeType, Map<String, Object>> entry : nodeTypeSchemas.entrySet()) {
            Map<String, Object> typeInfo = new LinkedHashMap<>();
            typeInfo.put("type", entry.getKey().name());
            typeInfo.put("defaultConfig", entry.getValue());
            result.add(typeInfo);
        }
        return result;
    }

    public List<Map<String, String>> listAvailableTools() {
        return List.of(
                Map.of("toolId", "score_calculator", "name", "种植科评分工具", "description", "多维度评估种植科病例分析"),
                Map.of("toolId", "web_search", "name", "网络搜索", "description", "搜索互联网获取信息")
        );
    }
}
