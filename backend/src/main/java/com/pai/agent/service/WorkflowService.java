package com.pai.agent.service;

import com.pai.agent.model.dto.*;
import com.pai.agent.model.entity.Workflow;
import com.pai.agent.model.entity.WorkflowEdge;
import com.pai.agent.model.entity.WorkflowNode;
import com.pai.agent.model.enums.NodeType;
import com.pai.agent.repository.WorkflowEdgeRepository;
import com.pai.agent.repository.WorkflowNodeRepository;
import com.pai.agent.repository.WorkflowRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class WorkflowService {

    private final WorkflowRepository workflowRepository;
    private final WorkflowNodeRepository nodeRepository;
    private final WorkflowEdgeRepository edgeRepository;
    private final ObjectMapper objectMapper;

    @Transactional(readOnly = true)
    public List<WorkflowDto> listWorkflows() {
        return workflowRepository.findByIsDeletedFalse().stream()
                .map(this::toDto)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<WorkflowDto> listTemplates() {
        return workflowRepository.findByIsTemplateTrueAndIsDeletedFalse().stream()
                .map(this::toDto)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public WorkflowDto getWorkflow(Long id) {
        Workflow workflow = workflowRepository.findById(id)
                .filter(w -> !w.getIsDeleted())
                .orElseThrow(() -> new RuntimeException("Workflow not found: " + id));
        return toDto(workflow);
    }

    @Transactional
    public WorkflowDto createWorkflow(WorkflowDto dto) {
        Workflow workflow = Workflow.builder()
                .name(dto.getName())
                .description(dto.getDescription())
                .isTemplate(dto.getIsTemplate() != null ? dto.getIsTemplate() : false)
                .templateCategory(dto.getTemplateCategory())
                .isDeleted(false)
                .build();

        workflow = workflowRepository.save(workflow);

        if (dto.getNodes() != null) {
            for (NodeDto nodeDto : dto.getNodes()) {
                WorkflowNode node = toNodeEntity(nodeDto, workflow);
                workflow.getNodes().add(node);
            }
            nodeRepository.saveAll(workflow.getNodes());
        }

        if (dto.getEdges() != null) {
            for (EdgeDto edgeDto : dto.getEdges()) {
                WorkflowEdge edge = toEdgeEntity(edgeDto, workflow);
                workflow.getEdges().add(edge);
            }
            edgeRepository.saveAll(workflow.getEdges());
        }

        return toDto(workflow);
    }

    @Transactional
    public WorkflowDto updateWorkflow(Long id, WorkflowDto dto) {
        Workflow workflow = workflowRepository.findById(id)
                .filter(w -> !w.getIsDeleted())
                .orElseThrow(() -> new RuntimeException("Workflow not found: " + id));

        workflow.setName(dto.getName());
        workflow.setDescription(dto.getDescription());
        if (dto.getIsTemplate() != null) {
            workflow.setIsTemplate(dto.getIsTemplate());
        }
        workflow.setTemplateCategory(dto.getTemplateCategory());

        // Replace nodes
        nodeRepository.deleteByWorkflowId(id);
        workflow.getNodes().clear();
        if (dto.getNodes() != null) {
            for (NodeDto nodeDto : dto.getNodes()) {
                WorkflowNode node = toNodeEntity(nodeDto, workflow);
                workflow.getNodes().add(node);
            }
            nodeRepository.saveAll(workflow.getNodes());
        }

        // Replace edges
        edgeRepository.deleteByWorkflowId(id);
        workflow.getEdges().clear();
        if (dto.getEdges() != null) {
            for (EdgeDto edgeDto : dto.getEdges()) {
                WorkflowEdge edge = toEdgeEntity(edgeDto, workflow);
                workflow.getEdges().add(edge);
            }
            edgeRepository.saveAll(workflow.getEdges());
        }

        workflow = workflowRepository.save(workflow);
        return toDto(workflow);
    }

    @Transactional
    public void deleteWorkflow(Long id) {
        Workflow workflow = workflowRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Workflow not found: " + id));
        workflow.setIsDeleted(true);
        workflowRepository.save(workflow);
    }

    @Transactional
    public WorkflowDto duplicateWorkflow(Long id) {
        WorkflowDto original = getWorkflow(id);
        original.setId(null);
        original.setName(original.getName() + " (Copy)");
        original.setIsTemplate(false);
        return createWorkflow(original);
    }

    // --- Mapping ---

    private WorkflowDto toDto(Workflow workflow) {
        // Force load lazy collections
        List<NodeDto> nodes = workflow.getNodes().stream()
                .map(this::toNodeDto)
                .collect(Collectors.toList());

        List<EdgeDto> edges = workflow.getEdges().stream()
                .map(this::toEdgeDto)
                .collect(Collectors.toList());

        return WorkflowDto.builder()
                .id(workflow.getId())
                .name(workflow.getName())
                .description(workflow.getDescription())
                .isTemplate(workflow.getIsTemplate())
                .templateCategory(workflow.getTemplateCategory())
                .nodes(nodes)
                .edges(edges)
                .build();
    }

    private NodeDto toNodeDto(WorkflowNode node) {
        return NodeDto.builder()
                .nodeKey(node.getNodeKey())
                .nodeType(node.getNodeType())
                .label(node.getLabel())
                .positionX(node.getPositionX())
                .positionY(node.getPositionY())
                .configJson(node.getConfigJson())
                .build();
    }

    private EdgeDto toEdgeDto(WorkflowEdge edge) {
        return EdgeDto.builder()
                .sourceNodeKey(edge.getSourceNodeKey())
                .targetNodeKey(edge.getTargetNodeKey())
                .sourceHandle(edge.getSourceHandle())
                .targetHandle(edge.getTargetHandle())
                .dataType(edge.getDataType())
                .build();
    }

    private WorkflowNode toNodeEntity(NodeDto dto, Workflow workflow) {
        return WorkflowNode.builder()
                .workflow(workflow)
                .nodeKey(dto.getNodeKey())
                .nodeType(dto.getNodeType())
                .label(dto.getLabel())
                .positionX(dto.getPositionX() != null ? dto.getPositionX() : 0.0)
                .positionY(dto.getPositionY() != null ? dto.getPositionY() : 0.0)
                .configJson(dto.getConfigJson() != null ? dto.getConfigJson() : "{}")
                .build();
    }

    private WorkflowEdge toEdgeEntity(EdgeDto dto, Workflow workflow) {
        return WorkflowEdge.builder()
                .workflow(workflow)
                .sourceNodeKey(dto.getSourceNodeKey())
                .targetNodeKey(dto.getTargetNodeKey())
                .sourceHandle(dto.getSourceHandle())
                .targetHandle(dto.getTargetHandle())
                .dataType(dto.getDataType() != null ? dto.getDataType() : "text")
                .build();
    }
}
