package com.pai.agent.controller;

import com.pai.agent.service.NodeRegistryService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/nodes")
@RequiredArgsConstructor
public class NodeRegistryController {

    private final NodeRegistryService nodeRegistryService;

    @GetMapping("/types")
    public ResponseEntity<List<Map<String, Object>>> listNodeTypes() {
        return ResponseEntity.ok(nodeRegistryService.listNodeTypes());
    }

    @GetMapping("/tools")
    public ResponseEntity<List<Map<String, String>>> listAvailableTools() {
        return ResponseEntity.ok(nodeRegistryService.listAvailableTools());
    }
}
