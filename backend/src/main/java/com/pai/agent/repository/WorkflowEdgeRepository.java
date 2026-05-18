package com.pai.agent.repository;

import com.pai.agent.model.entity.WorkflowEdge;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface WorkflowEdgeRepository extends JpaRepository<WorkflowEdge, Long> {

    List<WorkflowEdge> findByWorkflowId(Long workflowId);

    void deleteByWorkflowId(Long workflowId);
}
