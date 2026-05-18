package com.pai.agent.model.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EdgeDto {
    private String sourceNodeKey;
    private String targetNodeKey;
    private String sourceHandle;
    private String targetHandle;
    private String dataType;
}
