package com.pai.agent.model.dto;

import com.pai.agent.model.enums.NodeType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NodeDto {
    private String nodeKey;
    private NodeType nodeType;
    private String label;
    private Double positionX;
    private Double positionY;
    private String configJson;
}
