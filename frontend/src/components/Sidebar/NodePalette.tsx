import type { NodeType } from '../../types/workflow';
import './NodePalette.css';

const PALETTE_ITEMS: { type: NodeType; label: string; desc: string; color: string }[] = [
  { type: 'LLM', label: '大模型节点', desc: '调用 LLM 生成内容', color: '#4f86f7' },
  { type: 'TOOL', label: '工具节点', desc: '执行评分、搜索等工具', color: '#f59e0b' },
  { type: 'RAG', label: 'RAG 检索节点', desc: '检索增强生成', color: '#10b981' },
  { type: 'HUMAN', label: '人工审核节点', desc: '等待人工输入或审批', color: '#8b5cf6' },
];

export function NodePalette() {
  const onDragStart = (e: React.DragEvent, type: NodeType) => {
    e.dataTransfer.setData('application/reactflow-type', type);
    e.dataTransfer.effectAllowed = 'move';
  };

  return (
    <div className="node-palette">
      <h3 className="palette-title">节点面板</h3>
      {PALETTE_ITEMS.map(item => (
        <div
          key={item.type}
          className="palette-card"
          style={{ borderLeftColor: item.color }}
          draggable
          onDragStart={(e) => onDragStart(e, item.type)}
        >
          <div className="palette-card-header">
            <span className="palette-dot" style={{ backgroundColor: item.color }} />
            <span className="palette-label">{item.label}</span>
          </div>
          <div className="palette-desc">{item.desc}</div>
        </div>
      ))}
    </div>
  );
}
