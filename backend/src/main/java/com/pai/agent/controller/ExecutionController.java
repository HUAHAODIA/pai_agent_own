package com.pai.agent.controller;

import com.pai.agent.model.dto.ExecutionRequest;
import com.pai.agent.model.dto.ExecutionResponse;
import com.pai.agent.service.ExecutionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.List;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/executions")
@RequiredArgsConstructor
public class ExecutionController {

    private final ExecutionService executionService;

    @PostMapping
    public ResponseEntity<ExecutionResponse> startExecution(@RequestBody ExecutionRequest request) {
        log.info("Starting execution for workflow: {}", request.getWorkflowId());
        return ResponseEntity.ok(executionService.startExecution(request));
    }

    @GetMapping("/{id}")
    public ResponseEntity<Map<String, Object>> getExecutionStatus(@PathVariable Long id) {
        return ResponseEntity.ok(executionService.getExecutionStatus(id));
    }

    @PostMapping("/{id}/human-input")
    public ResponseEntity<Void> submitHumanInput(@PathVariable Long id,
                                                  @RequestBody Map<String, Object> input) {
        executionService.submitHumanInput(id, input);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/{id}/stop")
    public ResponseEntity<Void> stopExecution(@PathVariable Long id) {
        executionService.stopExecution(id);
        return ResponseEntity.ok().build();
    }

    @GetMapping(value = "/{id}/events", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter streamEvents(@PathVariable Long id) {
        log.info("SSE connection established for execution: {}", id);
        return executionService.createEmitter(id);
    }

    @GetMapping("/{id}/logs")
    public ResponseEntity<List<Map<String, Object>>> getExecutionLogs(@PathVariable Long id) {
        return ResponseEntity.ok(executionService.getExecutionLogs(id));
    }
}
