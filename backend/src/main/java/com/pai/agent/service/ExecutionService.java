package com.pai.agent.service;

import com.pai.agent.engine.WorkflowGraphBuilder;
import com.pai.agent.engine.WorkflowState;
import com.pai.agent.model.dto.ExecutionRequest;
import com.pai.agent.model.dto.ExecutionResponse;
import com.pai.agent.model.entity.Execution;
import com.pai.agent.model.entity.ExecutionLog;
import com.pai.agent.model.entity.Workflow;
import com.pai.agent.model.entity.WorkflowNode;
import com.pai.agent.model.enums.ExecutionStatus;
import com.pai.agent.model.enums.NodeType;
import com.pai.agent.repository.ExecutionLogRepository;
import com.pai.agent.repository.ExecutionRepository;
import com.pai.agent.repository.WorkflowRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bsc.langgraph4j.CompiledGraph;
import org.bsc.langgraph4j.NodeOutput;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@Slf4j
@Service
@RequiredArgsConstructor
public class ExecutionService {

    private final WorkflowRepository workflowRepository;
    private final ExecutionRepository executionRepository;
    private final ExecutionLogRepository executionLogRepository;
    private final WorkflowGraphBuilder graphBuilder;
    private final ObjectMapper objectMapper;

    private final ExecutorService executorService = Executors.newCachedThreadPool();
    private final Map<Long, SseEmitter> emitters = new ConcurrentHashMap<>();
    private final Map<Long, Thread> runningThreads = new ConcurrentHashMap<>();

    public ExecutionResponse startExecution(ExecutionRequest request) {
        Workflow workflow = workflowRepository.findById(request.getWorkflowId())
                .filter(w -> !w.getIsDeleted())
                .orElseThrow(() -> new RuntimeException("Workflow not found: " + request.getWorkflowId()));

        Execution execution = Execution.builder()
                .workflow(workflow)
                .status(ExecutionStatus.PENDING)
                .build();

        try {
            execution.setInputVariables(objectMapper.writeValueAsString(request.getInputVariables()));
        } catch (Exception e) {
            execution.setInputVariables("{}");
        }

        execution = executionRepository.save(execution);
        String threadId = "exec_" + execution.getId();
        execution.setThreadId(threadId);
        execution = executionRepository.save(execution);

        log.info("Created execution {} for workflow '{}'", execution.getId(), workflow.getName());

        final Long executionId = execution.getId();
        executorService.submit(() -> executeWorkflow(executionId, workflow, request.getInputVariables()));

        return ExecutionResponse.builder()
                .executionId(executionId)
                .status(ExecutionStatus.RUNNING.name())
                .threadId(threadId)
                .build();
    }

    public Map<String, Object> getExecutionStatus(Long executionId) {
        Execution execution = executionRepository.findById(executionId)
                .orElseThrow(() -> new RuntimeException("Execution not found: " + executionId));

        Map<String, Object> status = new LinkedHashMap<>();
        status.put("executionId", execution.getId());
        status.put("workflowId", execution.getWorkflow().getId());
        status.put("status", execution.getStatus().name());
        status.put("startedAt", execution.getStartedAt());
        status.put("completedAt", execution.getCompletedAt());

        try {
            if (execution.getInputVariables() != null) {
                status.put("inputVariables", objectMapper.readValue(execution.getInputVariables(), Map.class));
            }
            if (execution.getOutputVariables() != null) {
                status.put("outputVariables", objectMapper.readValue(execution.getOutputVariables(), Map.class));
            }
            if (execution.getNodeStates() != null) {
                status.put("nodeStates", objectMapper.readValue(execution.getNodeStates(), Map.class));
            }
        } catch (Exception e) {
            log.warn("Failed to parse execution JSON: {}", e.getMessage());
        }

        return status;
    }

    public void submitHumanInput(Long executionId, Map<String, Object> input) {
        Execution execution = executionRepository.findById(executionId)
                .orElseThrow(() -> new RuntimeException("Execution not found: " + executionId));

        if (execution.getStatus() != ExecutionStatus.PAUSED) {
            throw new RuntimeException("Execution is not waiting for human input. Current status: " + execution.getStatus());
        }

        log.info("Received human input for execution {}: {}", executionId, input);
        execution.setStatus(ExecutionStatus.RUNNING);
        executionRepository.save(execution);

        emitEvent(executionId, "human_input_received", Map.of(
                "executionId", executionId,
                "input", input,
                "timestamp", LocalDateTime.now().toString()
        ));
    }

    public void stopExecution(Long executionId) {
        Execution execution = executionRepository.findById(executionId)
                .orElseThrow(() -> new RuntimeException("Execution not found: " + executionId));

        execution.setStatus(ExecutionStatus.CANCELLED);
        execution.setCompletedAt(LocalDateTime.now());
        executionRepository.save(execution);

        Thread t = runningThreads.get(executionId);
        if (t != null) {
            t.interrupt();
            runningThreads.remove(executionId);
        }

        emitEvent(executionId, "execution_cancelled", Map.of("executionId", executionId));
        closeEmitter(executionId);
        log.info("Execution {} cancelled", executionId);
    }

    public SseEmitter createEmitter(Long executionId) {
        SseEmitter emitter = new SseEmitter(30 * 60 * 1000L);
        emitters.put(executionId, emitter);
        emitter.onCompletion(() -> emitters.remove(executionId));
        emitter.onTimeout(() -> emitters.remove(executionId));
        emitter.onError(e -> emitters.remove(executionId));
        return emitter;
    }

    public List<Map<String, Object>> getExecutionLogs(Long executionId) {
        return executionLogRepository.findByExecutionIdOrderByTimestampAsc(executionId).stream()
                .map(logEntry -> {
                    Map<String, Object> entry = new LinkedHashMap<>();
                    entry.put("id", logEntry.getId());
                    entry.put("nodeKey", logEntry.getNodeKey());
                    entry.put("level", logEntry.getLevel());
                    entry.put("message", logEntry.getMessage());
                    entry.put("timestamp", logEntry.getTimestamp().toString());
                    return entry;
                })
                .toList();
    }

    // --- Private ---

    private void executeWorkflow(Long executionId, Workflow workflow, Map<String, Object> inputVariables) {
        Thread currentThread = Thread.currentThread();
        runningThreads.put(executionId, currentThread);

        Execution execution = executionRepository.findById(executionId).orElseThrow();
        execution.setStatus(ExecutionStatus.RUNNING);
        execution.setStartedAt(LocalDateTime.now());
        executionRepository.save(execution);

        saveLog(execution, null, "INFO", "Workflow execution started");

        try {
            // Build node configs
            Map<String, Map<String, Object>> nodeConfigs = new HashMap<>();
            List<String> humanNodeKeys = new ArrayList<>();

            for (WorkflowNode node : workflow.getNodes()) {
                try {
                    @SuppressWarnings("unchecked")
                    Map<String, Object> config = objectMapper.readValue(node.getConfigJson(), Map.class);
                    nodeConfigs.put(node.getNodeKey(), config);
                } catch (Exception e) {
                    nodeConfigs.put(node.getNodeKey(), new HashMap<>());
                }
                if (node.getNodeType() == NodeType.HUMAN) {
                    humanNodeKeys.add(node.getNodeKey());
                }
            }

            // Build graph
            CompiledGraph<WorkflowState> compiledGraph = graphBuilder.buildGraph(workflow);

            // Build initial state data as Map (LangGraph4j stream() takes Map)
            WorkflowState initialState = graphBuilder.buildInitialState(
                    executionId, inputVariables, nodeConfigs, humanNodeKeys);
            Map<String, Object> initialData = initialState.data();

            emitEvent(executionId, "execution_started", Map.of(
                    "executionId", executionId,
                    "workflowName", workflow.getName()
            ));

            // Execute graph with streaming
            // stream(Map<String, Object>) returns AsyncGenerator<NodeOutput<WorkflowState>>
            var stream = compiledGraph.stream(initialData);

            // Collect final outputs from stream
            Map<String, Object> finalOutputs = new HashMap<>();

            for (NodeOutput<WorkflowState> nodeOutput : stream) {
                if (currentThread.isInterrupted()) {
                    log.info("Execution {} interrupted", executionId);
                    return;
                }

                String nodeName = nodeOutput.node();
                WorkflowState nodeState = nodeOutput.state();

                log.info("Node '{}' completed in execution {}", nodeName, executionId);

                // Get the output for this node
                Object nodeOutputData = nodeState.getNodeOutput(nodeName);

                Map<String, Object> eventData = new LinkedHashMap<>();
                eventData.put("nodeKey", nodeName);
                eventData.put("timestamp", LocalDateTime.now().toString());

                if (nodeOutputData != null) {
                    eventData.put("output", nodeOutputData);
                }

                // Check if it's a human node waiting
                if (nodeOutputData instanceof Map) {
                    @SuppressWarnings("unchecked")
                    Map<String, Object> outputMap = (Map<String, Object>) nodeOutputData;
                    if ("WAITING".equals(outputMap.get("status"))) {
                        execution.setStatus(ExecutionStatus.PAUSED);
                        try {
                            execution.setNodeStates(objectMapper.writeValueAsString(Map.of(nodeName, outputMap)));
                        } catch (Exception e) {
                            execution.setNodeStates("{}");
                        }
                        executionRepository.save(execution);

                        saveLog(execution, nodeName, "INFO",
                                "Waiting for human input: " + outputMap.get("prompt"));

                        emitEvent(executionId, "node_waiting", Map.of(
                                "nodeKey", nodeName,
                                "prompt", outputMap.getOrDefault("prompt", ""),
                                "role", outputMap.getOrDefault("role", ""),
                                "timestamp", LocalDateTime.now().toString()
                        ));
                        return;
                    }
                }

                // Collect outputs
                finalOutputs.putAll(nodeState.getNodeOutputs());

                emitEvent(executionId, "node_completed", eventData);
                saveLog(execution, nodeName, "INFO", "Node completed successfully");
            }

            // Mark execution as completed
            execution.setStatus(ExecutionStatus.COMPLETED);
            execution.setCompletedAt(LocalDateTime.now());
            try {
                execution.setOutputVariables(objectMapper.writeValueAsString(finalOutputs));
                execution.setNodeStates(objectMapper.writeValueAsString(finalOutputs));
            } catch (Exception e) {
                execution.setOutputVariables("{}");
                execution.setNodeStates("{}");
            }
            executionRepository.save(execution);

            saveLog(execution, null, "INFO", "Workflow execution completed");

            emitEvent(executionId, "execution_completed", Map.of(
                    "executionId", executionId,
                    "status", "COMPLETED",
                    "output", finalOutputs
            ));

        } catch (Exception e) {
            log.error("Execution {} failed: {}", executionId, e.getMessage(), e);

            execution.setStatus(ExecutionStatus.FAILED);
            execution.setCompletedAt(LocalDateTime.now());
            executionRepository.save(execution);

            saveLog(execution, null, "ERROR", "Execution failed: " + e.getMessage());

            emitEvent(executionId, "execution_failed", Map.of(
                    "executionId", executionId,
                    "error", e.getMessage()
            ));
        } finally {
            runningThreads.remove(executionId);
            closeEmitter(executionId);
        }
    }

    private void saveLog(Execution execution, String nodeKey, String level, String message) {
        ExecutionLog logEntry = ExecutionLog.builder()
                .execution(execution)
                .nodeKey(nodeKey)
                .level(level)
                .message(message)
                .build();
        executionLogRepository.save(logEntry);
    }

    private void emitEvent(Long executionId, String eventName, Map<String, Object> data) {
        SseEmitter emitter = emitters.get(executionId);
        if (emitter != null) {
            try {
                SseEmitter.SseEventBuilder event = SseEmitter.event()
                        .name(eventName)
                        .data(objectMapper.writeValueAsString(data));
                emitter.send(event);
            } catch (Exception e) {
                log.warn("Failed to send SSE event for execution {}: {}", executionId, e.getMessage());
                emitters.remove(executionId);
            }
        }
    }

    private void closeEmitter(Long executionId) {
        SseEmitter emitter = emitters.remove(executionId);
        if (emitter != null) {
            try {
                emitter.complete();
            } catch (Exception e) {
                log.debug("Error closing emitter: {}", e.getMessage());
            }
        }
    }
}
