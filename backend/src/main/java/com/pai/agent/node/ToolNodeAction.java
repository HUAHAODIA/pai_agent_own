package com.pai.agent.node;

import com.pai.agent.engine.WorkflowState;
import com.pai.agent.model.enums.NodeType;
import com.pai.agent.tool.ScoreCalculatorTool;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

@Slf4j
@Component
@RequiredArgsConstructor
public class ToolNodeAction implements NodeAction {

    private final ScoreCalculatorTool scoreCalculatorTool;

    @Override
    public NodeType getType() {
        return NodeType.TOOL;
    }

    @Override
    public Map<String, Object> apply(WorkflowState state) {
        String nodeKey = state.getCurrentNodeKey();
        Map<String, Object> config = state.getNodeConfig(nodeKey);
        log.info("ToolNodeAction executing for node: {}", nodeKey);

        String toolId = (String) config.getOrDefault("toolId", "score_calculator");

        Map<String, Object> output;
        switch (toolId) {
            case "score_calculator":
                output = scoreCalculatorTool.execute(state, config);
                break;
            case "web_search":
                output = Map.of("result", "Web search not implemented in MVP", "toolName", "web_search");
                break;
            default:
                output = Map.of("result", "Unknown tool: " + toolId, "toolName", toolId);
        }

        log.info("ToolNodeAction completed for node: {}, toolId: {}", nodeKey, toolId);
        return output;
    }
}
