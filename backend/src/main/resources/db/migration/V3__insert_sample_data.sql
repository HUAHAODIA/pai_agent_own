-- V3__insert_sample_data.sql
-- Pre-built dental education workflow template

INSERT INTO workflow (id, name, description, is_template, template_category, is_deleted) VALUES
(1, '种植科病例分析评分', '学生输入病例信息 → AI解析病例 → 诊断评估 → 评分计算 → 教师审核', TRUE, 'case_analysis', FALSE);

INSERT INTO workflow_node (workflow_id, node_key, node_type, label, position_x, position_y, config_json) VALUES
(1, 'student_input', 'HUMAN', '学生输入', 100, 200, '{"prompt":"请输入种植科病例信息","role":"student","approvalType":"free_text","timeout":3600000}'),
(1, 'parse_case', 'LLM', '解析病例', 350, 200, '{"model":"deepseek-chat","systemPrompt":"你是一位种植科专家。请解析以下病例信息，提取关键诊断要点、患者状况、种植方案要素。","temperature":0.3,"maxTokens":2048,"inputMapping":{"query":"student_input.input"}}'),
(1, 'diagnosis_eval', 'LLM', '诊断评估', 600, 200, '{"model":"deepseek-chat","systemPrompt":"你是一位种植科资深教授。请根据解析出的病例要点，评估诊断的准确性和完整性，指出不足之处。","temperature":0.3,"maxTokens":2048,"inputMapping":{"query":"parse_case.response"}}'),
(1, 'score_calc', 'TOOL', '评分计算', 850, 200, '{"toolId":"score_calculator","parameters":{"dimensions":["诊断准确性","方案合理性","规范性"]},"timeout":30000}'),
(1, 'teacher_review', 'HUMAN', '教师审核', 1100, 200, '{"prompt":"请审核AI评分结果，可修改评分或添加评语","role":"teacher","approvalType":"approve_reject","timeout":3600000}');

INSERT INTO workflow_edge (workflow_id, source_node_key, target_node_key, data_type) VALUES
(1, 'student_input', 'parse_case', 'text'),
(1, 'parse_case', 'diagnosis_eval', 'text'),
(1, 'diagnosis_eval', 'score_calc', 'json'),
(1, 'score_calc', 'teacher_review', 'json');
