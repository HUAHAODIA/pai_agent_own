package com.pai.agent.engine;

import org.bsc.langgraph4j.state.AgentState;

import java.util.*;

/**
 * Workflow execution state that flows through the LangGraph4j StateGraph.
 * Extends AgentState to be compatible with LangGraph4j's graph execution.
 */
public class WorkflowState extends AgentState {

    public static final String CURRENT_NODE_KEY = "currentNodeKey";
    public static final String NODE_OUTPUTS = "nodeOutputs";
    public static final String INPUT_VARIABLES = "inputVariables";
    public static final String NODE_CONFIGS = "nodeConfigs";
    public static final String EXECUTION_ID = "executionId";
    public static final String HUMAN_NODE_KEYS = "humanNodeKeys";

    public WorkflowState(Map<String, Object> initData) {
        super(initData);
    }

    // --- Convenience accessors ---

    public String getCurrentNodeKey() {
        return value(CURRENT_NODE_KEY, (String) null);
    }

    @SuppressWarnings("unchecked")
    public Map<String, Object> getNodeOutputs() {
        return (Map<String, Object>) data().computeIfAbsent(NODE_OUTPUTS, k -> new HashMap<>());
    }

    public Object getNodeOutput(String nodeKey) {
        return getNodeOutputs().get(nodeKey);
    }

    @SuppressWarnings("unchecked")
    public Map<String, Object> getInputVariables() {
        return (Map<String, Object>) data().computeIfAbsent(INPUT_VARIABLES, k -> new HashMap<>());
    }

    @SuppressWarnings("unchecked")
    public Map<String, Object> getNodeConfigs() {
        return (Map<String, Object>) data().computeIfAbsent(NODE_CONFIGS, k -> new HashMap<>());
    }

    @SuppressWarnings("unchecked")
    public Map<String, Object> getNodeConfig(String nodeKey) {
        return (Map<String, Object>) getNodeConfigs().get(nodeKey);
    }

    public Long getExecutionId() {
        Object val = data().get(EXECUTION_ID);
        if (val instanceof Number) {
            return ((Number) val).longValue();
        }
        return null;
    }

    @SuppressWarnings("unchecked")
    public List<String> getHumanNodeKeys() {
        return (List<String>) data().computeIfAbsent(HUMAN_NODE_KEYS, k -> new ArrayList<>());
    }

    /**
     * Resolve input mapping - get data from previous node outputs or input variables.
     */
    public Object resolveInput(String mapping) {
        if (mapping == null || mapping.isEmpty()) {
            return null;
        }
        if (mapping.contains(".")) {
            String[] parts = mapping.split("\\.", 2);
            String sourceKey = parts[0];
            String field = parts[1];
            Object output = getNodeOutput(sourceKey);
            if (output instanceof Map) {
                return ((Map<String, Object>) output).get(field);
            }
            return output;
        }
        if (getInputVariables().containsKey(mapping)) {
            return getInputVariables().get(mapping);
        }
        return getNodeOutput(mapping);
    }
}
