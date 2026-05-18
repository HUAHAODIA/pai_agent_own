package com.pai.agent.node;

import com.pai.agent.engine.WorkflowState;
import com.pai.agent.model.enums.NodeType;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

/**
 * Human node action.
 * When executed, returns a WAITING status that signals the workflow engine
 * to pause and wait for human input via LangGraph4j's interrupt mechanism.
 */
@Slf4j
@Component
public class HumanNodeAction implements NodeAction {

    public static final String WAITING_STATUS = "WAITING";
    public static final String HUMAN_INPUT_KEY = "input";
    public static final String HUMAN_APPROVED_KEY = "approved";

    @Override
    public NodeType getType() {
        return NodeType.HUMAN;
    }

    @Override
    public Map<String, Object> apply(WorkflowState state) {
        String nodeKey = state.getCurrentNodeKey();
        Map<String, Object> config = state.getNodeConfig(nodeKey);
        log.info("HumanNodeAction executing for node: {}", nodeKey);

        // Check if human input has already been provided
        Map<String, Object> nodeOutput = (Map<String, Object>) state.getNodeOutput(nodeKey);
        if (nodeOutput != null && nodeOutput.containsKey(HUMAN_INPUT_KEY)) {
            log.info("HumanNodeAction found existing input for node: {}", nodeKey);
            return nodeOutput;
        }

        // Return waiting status - the engine will interrupt here
        Map<String, Object> output = new HashMap<>();
        output.put("status", WAITING_STATUS);
        output.put("prompt", config.getOrDefault("prompt", "请输入您的回复"));
        output.put("role", config.getOrDefault("role", "teacher"));
        output.put("approvalType", config.getOrDefault("approvalType", "approve_reject"));

        log.info("HumanNodeAction waiting for input on node: {}", nodeKey);
        return output;
    }
}
