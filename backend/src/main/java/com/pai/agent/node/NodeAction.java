package com.pai.agent.node;

import com.pai.agent.engine.WorkflowState;
import com.pai.agent.model.enums.NodeType;

import java.util.Map;

/**
 * Interface for workflow node actions.
 * Each node type implements this to define its execution logic.
 * Compatible with LangGraph4j's functional node model.
 */
public interface NodeAction {

    /**
     * Get the node type this action handles.
     */
    NodeType getType();

    /**
     * Execute the node action with the given workflow state.
     * Returns a map of output data that will be merged into the state.
     *
     * @param state The current workflow state
     * @return Output data map to merge into state
     */
    Map<String, Object> apply(WorkflowState state);
}
