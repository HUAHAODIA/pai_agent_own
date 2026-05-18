package com.pai.agent.engine;

import com.pai.agent.model.entity.Workflow;
import com.pai.agent.model.entity.WorkflowEdge;
import com.pai.agent.model.entity.WorkflowNode;
import com.pai.agent.model.enums.NodeType;
import com.pai.agent.node.NodeAction;
import com.pai.agent.node.NodeActionRegistry;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bsc.langgraph4j.CompileConfig;
import org.bsc.langgraph4j.CompiledGraph;
import org.bsc.langgraph4j.GraphStateException;
import org.bsc.langgraph4j.StateGraph;
import org.bsc.langgraph4j.action.AsyncNodeAction;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.stream.Collectors;

import static org.bsc.langgraph4j.StateGraph.END;
import static org.bsc.langgraph4j.StateGraph.START;

/**
 * Core engine component: builds a LangGraph4j StateGraph from a Workflow entity.
 * This is the bridge between the database model and the execution engine.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class WorkflowGraphBuilder {

    private final NodeActionRegistry nodeActionRegistry;
    private final ObjectMapper objectMapper;

    /**
     * Build a LangGraph4j CompiledGraph from a Workflow entity.
     */
    public CompiledGraph<WorkflowState> buildGraph(Workflow workflow) throws GraphStateException {
        List<WorkflowNode> nodes = workflow.getNodes();
        List<WorkflowEdge> edges = workflow.getEdges();

        log.info("Building StateGraph for workflow '{}' with {} nodes and {} edges",
                workflow.getName(), nodes.size(), edges.size());

        // 1. Find human nodes for interrupt configuration
        List<String> humanNodeKeys = nodes.stream()
                .filter(n -> n.getNodeType() == NodeType.HUMAN)
                .map(WorkflowNode::getNodeKey)
                .collect(Collectors.toList());

        // 2. Build node configs map
        Map<String, Map<String, Object>> nodeConfigs = new HashMap<>();
        for (WorkflowNode node : nodes) {
            try {
                @SuppressWarnings("unchecked")
                Map<String, Object> config = objectMapper.readValue(node.getConfigJson(), Map.class);
                nodeConfigs.put(node.getNodeKey(), config);
            } catch (Exception e) {
                log.warn("Failed to parse config for node {}: {}", node.getNodeKey(), e.getMessage());
                nodeConfigs.put(node.getNodeKey(), new HashMap<>());
            }
        }

        // 3. Build adjacency and find start/end nodes
        Set<String> hasIncoming = new HashSet<>();
        for (WorkflowEdge edge : edges) {
            hasIncoming.add(edge.getTargetNodeKey());
        }

        List<String> startNodes = nodes.stream()
                .map(WorkflowNode::getNodeKey)
                .filter(key -> !hasIncoming.contains(key))
                .collect(Collectors.toList());

        Set<String> hasOutgoing = edges.stream()
                .map(WorkflowEdge::getSourceNodeKey)
                .collect(Collectors.toSet());

        List<String> endNodes = nodes.stream()
                .map(WorkflowNode::getNodeKey)
                .filter(key -> !hasOutgoing.contains(key))
                .collect(Collectors.toList());

        log.info("Start nodes: {}, End nodes: {}, Human nodes: {}", startNodes, endNodes, humanNodeKeys);

        // 4. Create StateGraph with AgentStateFactory
        StateGraph<WorkflowState> graph = new StateGraph<>(
                WorkflowState::new
        );

        // 5. Add nodes — use NodeAction<WorkflowState> wrapped as AsyncNodeAction
        for (WorkflowNode node : nodes) {
            String nodeKey = node.getNodeKey();
            NodeType nodeType = node.getNodeType();
            Map<String, Object> config = nodeConfigs.get(nodeKey);

            if (nodeActionRegistry.hasAction(nodeType)) {
                NodeAction action = nodeActionRegistry.getAction(nodeType);

                // Wrap our NodeAction as LangGraph4j NodeAction
                org.bsc.langgraph4j.action.NodeAction<WorkflowState> lg4jAction = (state) -> {
                    // Store node config and key into state data
                    state.data().put(WorkflowState.CURRENT_NODE_KEY, nodeKey);
                    state.data().put(WorkflowState.NODE_CONFIGS, nodeConfigs);

                    // Execute the node action
                    Map<String, Object> result = action.apply(state);

                    // Store output in state
                    state.getNodeOutputs().put(nodeKey, result);

                    log.info("Node '{}' ({}) completed", nodeKey, nodeType);
                    return result;
                };

                // Convert sync NodeAction to AsyncNodeAction
                graph.addNode(nodeKey, AsyncNodeAction.node_async(lg4jAction));

                log.info("Added node: {} (type: {})", nodeKey, nodeType);
            } else {
                log.warn("No action registered for node type: {}, skipping node: {}", nodeType, nodeKey);
            }
        }

        // 6. Add edges
        for (String startNode : startNodes) {
            graph.addEdge(START, startNode);
            log.info("Added edge: START → {}", startNode);
        }

        for (WorkflowEdge edge : edges) {
            graph.addEdge(edge.getSourceNodeKey(), edge.getTargetNodeKey());
            log.info("Added edge: {} → {}", edge.getSourceNodeKey(), edge.getTargetNodeKey());
        }

        for (String endNode : endNodes) {
            graph.addEdge(endNode, END);
            log.info("Added edge: {} → END", endNode);
        }

        // 7. Compile with interrupts before human nodes
        CompileConfig.Builder configBuilder = CompileConfig.builder();

        if (!humanNodeKeys.isEmpty()) {
            log.info("Configuring interrupt before human nodes: {}", humanNodeKeys);
            configBuilder.interruptsBefore(humanNodeKeys);
        }

        CompiledGraph<WorkflowState> compiled = graph.compile(configBuilder.build());

        log.info("StateGraph compiled successfully for workflow '{}'", workflow.getName());
        return compiled;
    }

    /**
     * Build initial workflow state from input variables and node configs.
     */
    public WorkflowState buildInitialState(Long executionId,
                                            Map<String, Object> inputVariables,
                                            Map<String, Map<String, Object>> nodeConfigs,
                                            List<String> humanNodeKeys) {
        Map<String, Object> initData = new HashMap<>();
        initData.put(WorkflowState.EXECUTION_ID, executionId);
        initData.put(WorkflowState.INPUT_VARIABLES, inputVariables != null ? inputVariables : new HashMap<>());
        initData.put(WorkflowState.NODE_OUTPUTS, new HashMap<>());
        initData.put(WorkflowState.NODE_CONFIGS, nodeConfigs);
        initData.put(WorkflowState.HUMAN_NODE_KEYS, humanNodeKeys);

        return new WorkflowState(initData);
    }
}
