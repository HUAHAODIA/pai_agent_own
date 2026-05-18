package com.pai.agent.repository;

import com.pai.agent.model.entity.Workflow;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface WorkflowRepository extends JpaRepository<Workflow, Long> {

    List<Workflow> findByIsDeletedFalse();

    List<Workflow> findByIsTemplateTrueAndIsDeletedFalse();
}
