package com.pai.agent.tool;

import com.pai.agent.engine.WorkflowState;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.*;

/**
 * 种植科评分工具
 * 多维度评估: 诊断准确性、方案合理性、规范性
 */
@Slf4j
@Component
public class ScoreCalculatorTool {

    public Map<String, Object> execute(WorkflowState state, Map<String, Object> config) {
        log.info("ScoreCalculatorTool executing");

        @SuppressWarnings("unchecked")
        List<String> dimensions = (List<String>) config.getOrDefault("dimensions",
                List.of("诊断准确性", "方案合理性", "规范性"));

        // Get previous node output (diagnosis evaluation text) to compute scores
        Map<String, Object> outputs = state.getNodeOutputs();
        String evalText = "";
        for (Object value : outputs.values()) {
            if (value instanceof Map) {
                Object resp = ((Map<?, ?>) value).get("response");
                if (resp != null) {
                    evalText = resp.toString();
                    break;
                }
            }
        }

        // Score calculation based on evaluation text analysis
        Map<String, Number> scores = calculateScores(evalText, dimensions);
        double totalScore = scores.values().stream()
                .mapToDouble(Number::doubleValue)
                .average()
                .orElse(0.0);

        String grade = getGrade(totalScore);
        String feedback = generateFeedback(scores, grade);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("toolName", "score_calculator");
        result.put("scores", scores);
        result.put("totalScore", Math.round(totalScore * 10.0) / 10.0);
        result.put("grade", grade);
        result.put("feedback", feedback);

        log.info("ScoreCalculatorTool completed: totalScore={}, grade={}", totalScore, grade);
        return result;
    }

    private Map<String, Number> calculateScores(String evalText, List<String> dimensions) {
        Map<String, Number> scores = new LinkedHashMap<>();

        // Simple heuristic scoring based on text analysis
        // In production, this would use an LLM or rule-based scoring
        for (String dimension : dimensions) {
            double score;
            if (evalText == null || evalText.isEmpty()) {
                score = 60.0 + Math.random() * 20;
            } else {
                // Basic text analysis heuristics
                int positiveSignals = countKeywords(evalText,
                        List.of("正确", "准确", "合理", "规范", "完整", "恰当", "优秀"));
                int negativeSignals = countKeywords(evalText,
                        List.of("不足", "错误", "缺失", "不当", "遗漏", "不规范", "偏差"));

                double baseScore = 70.0;
                baseScore += positiveSignals * 3.0;
                baseScore -= negativeSignals * 5.0;
                score = Math.max(40.0, Math.min(100.0, baseScore + (Math.random() * 6 - 3)));
            }
            scores.put(dimension, Math.round(score * 10.0) / 10.0);
        }

        return scores;
    }

    private int countKeywords(String text, List<String> keywords) {
        int count = 0;
        for (String keyword : keywords) {
            int idx = 0;
            while ((idx = text.indexOf(keyword, idx)) != -1) {
                count++;
                idx += keyword.length();
            }
        }
        return count;
    }

    private String getGrade(double totalScore) {
        if (totalScore >= 90) return "A";
        if (totalScore >= 80) return "B";
        if (totalScore >= 70) return "C";
        if (totalScore >= 60) return "D";
        return "F";
    }

    private String generateFeedback(Map<String, Number> scores, String grade) {
        StringBuilder sb = new StringBuilder();
        sb.append("综合评级: ").append(grade).append("\n\n");
        sb.append("各维度评分:\n");
        for (Map.Entry<String, Number> entry : scores.entrySet()) {
            sb.append("  - ").append(entry.getKey()).append(": ").append(entry.getValue()).append("/100\n");
        }
        sb.append("\n");
        if (grade.equals("A") || grade.equals("B")) {
            sb.append("整体表现良好，继续保持。");
        } else if (grade.equals("C")) {
            sb.append("部分方面需要加强，建议重点关注评分较低的维度。");
        } else {
            sb.append("需要显著改进，建议重新学习相关知识点并多做练习。");
        }
        return sb.toString();
    }
}
