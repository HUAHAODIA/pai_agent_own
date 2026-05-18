import { Handle, Position, type NodeProps } from '@xyflow/react';
import './BaseNode.css';

interface BaseNodeData {
  label: string;
  nodeType: string;
  color: string;
  config?: Record<string, unknown>;
  executionStatus?: string;
}

export function BaseNode({ data }: NodeProps) {
  const { label, nodeType, color, executionStatus } = data as unknown as BaseNodeData;

  const statusIcon = () => {
    switch (executionStatus) {
      case 'running': return '⏳';
      case 'completed': return '✓';
      case 'failed': return '✗';
      case 'waiting': return '🖐';
      default: return '';
    }
  };

  return (
    <div className="base-node" style={{ borderColor: color }}>
      <div className="base-node-header" style={{ backgroundColor: color }}>
        <span className="base-node-type">{nodeType}</span>
        <span className="base-node-status">{statusIcon()}</span>
      </div>
      <div className="base-node-body">
        <span className="base-node-label">{label}</span>
      </div>
      <Handle type="target" position={Position.Left} className="base-node-handle" />
      <Handle type="source" position={Position.Right} className="base-node-handle" />
    </div>
  );
}
