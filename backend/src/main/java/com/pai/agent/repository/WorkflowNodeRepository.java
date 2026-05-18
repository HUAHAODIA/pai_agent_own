package com.pai.agent.repository;

import com.pai.agent.model.entity.WorkflowNode;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface WorkflowNodeRepository extends JpaRepository<WorkflowNode, Long> {

    List<WorkflowNode> findByWorkflowIdOrderByNodeKey(Long workflowId);

    void deleteByWorkflowId(Long workflowId);
}
