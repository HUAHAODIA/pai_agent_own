import { useWorkflowStore } from '../../stores/workflowStore';
import './NodeConfigPanel.css';

export function NodeConfigPanel() {
  const { nodes, updateNodeConfig } = useWorkflowStore();
  // For MVP, configure the first selected node
  const selectedNode = nodes.length > 0 ? nodes[0] : null;

  if (!selectedNode) {
    return (
      <div className="config-panel">
        <h3 className="config-title">节点配置</h3>
        <p className="config-empty">点击画布中的节点进行配置</p>
      </div>
    );
  }

  const data = selectedNode.data as Record<string, unknown>;
  const nodeType = data.nodeType as string;
  const config = (data.config || {}) as Record<string, unknown>;

  const handleChange = (key: string, value: unknown) => {
    updateNodeConfig(selectedNode.id, { [key]: value });
  };

  return (
    <div className="config-panel">
      <h3 className="config-title">节点配置</h3>
      <div className="config-field">
        <label>标签</label>
        <input
          value={data.label as string}
          onChange={() => updateNodeConfig(selectedNode.id, {})}
          className="config-input"
          disabled
        />
      </div>

      {nodeType === 'LLM' && (
        <>
          <div className="config-field">
            <label>模型</label>
            <select value={(config.model as string) || 'deepseek-chat'} onChange={e => handleChange('model', e.target.value)} className="config-input">
              <option value="deepseek-chat">DeepSeek Chat</option>
              <option value="glm-4">智谱 GLM-4</option>
            </select>
          </div>
          <div className="config-field">
            <label>系统提示词</label>
            <textarea
              value={(config.systemPrompt as string) || ''}
              onChange={e => handleChange('systemPrompt', e.target.value)}
              className="config-textarea"
              rows={4}
              placeholder="输入系统提示词..."
            />
          </div>
          <div className="config-field">
            <label>温度: {config.temperature as number ?? 0.7}</label>
            <input
              type="range" min="0" max="1" step="0.1"
              value={(config.temperature as number) ?? 0.7}
              onChange={e => handleChange('temperature', parseFloat(e.target.value))}
              className="config-slider"
            />
          </div>
        </>
      )}

      {nodeType === 'TOOL' && (
        <div className="config-field">
          <label>工具</label>
          <select value={(config.toolId as string) || 'score_calculator'} onChange={e => handleChange('toolId', e.target.value)} className="config-input">
            <option value="score_calculator">种植科评分工具</option>
            <option value="web_search">网络搜索</option>
          </select>
        </div>
      )}

      {nodeType === 'RAG' && (
        <>
          <div className="config-field">
            <label>Top K</label>
            <input type="number" value={(config.topK as number) ?? 5} onChange={e => handleChange('topK', parseInt(e.target.value))} className="config-input" />
          </div>
          <div className="config-field">
            <label>相似度阈值</label>
            <input type="number" step="0.1" value={(config.similarityThreshold as number) ?? 0.7} onChange={e => handleChange('similarityThreshold', parseFloat(e.target.value))} className="config-input" />
          </div>
        </>
      )}

      {nodeType === 'HUMAN' && (
        <>
          <div className="config-field">
            <label>提示信息</label>
            <textarea
              value={(config.prompt as string) || ''}
              onChange={e => handleChange('prompt', e.target.value)}
              className="config-textarea"
              rows={3}
            />
          </div>
          <div className="config-field">
            <label>角色</label>
            <select value={(config.role as string) || 'teacher'} onChange={e => handleChange('role', e.target.value)} className="config-input">
              <option value="teacher">教师</option>
              <option value="student">学生</option>
            </select>
          </div>
          <div className="config-field">
            <label>审批类型</label>
            <select value={(config.approvalType as string) || 'approve_reject'} onChange={e => handleChange('approvalType', e.target.value)} className="config-input">
              <option value="approve_reject">审批/拒绝</option>
              <option value="free_text">自由输入</option>
            </select>
          </div>
        </>
      )}

      <div className="config-field">
        <label>配置 JSON</label>
        <pre className="config-json">{JSON.stringify(config, null, 2)}</pre>
      </div>
    </div>
  );
}
