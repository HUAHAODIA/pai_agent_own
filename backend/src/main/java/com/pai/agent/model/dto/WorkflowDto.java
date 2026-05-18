package com.pai.agent.model.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WorkflowDto {
    private Long id;
    private String name;
    private String description;
    private Boolean isTemplate;
    private String templateCategory;
    private List<NodeDto> nodes;
    private List<EdgeDto> edges;
}
