package com.pai.agent.repository;

import com.pai.agent.model.entity.Execution;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ExecutionRepository extends JpaRepository<Execution, Long> {

    List<Execution> findByWorkflowIdOrderByCreatedAtDesc(Long workflowId);
}
