package com.pai.agent.node;

import com.pai.agent.engine.WorkflowState;
import com.pai.agent.model.enums.NodeType;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Registry that maps NodeType to NodeAction instances.
 * Spring auto-wires all NodeAction beans.
 */
@Component
public class NodeActionRegistry {

    private final Map<NodeType, NodeAction> actionMap = new HashMap<>();

    public NodeActionRegistry(List<NodeAction> actions) {
        for (NodeAction action : actions) {
            actionMap.put(action.getType(), action);
        }
    }

    public NodeAction getAction(NodeType type) {
        NodeAction action = actionMap.get(type);
        if (action == null) {
            throw new IllegalArgumentException("No NodeAction registered for type: " + type);
        }
        return action;
    }

    public boolean hasAction(NodeType type) {
        return actionMap.containsKey(type);
    }
}
