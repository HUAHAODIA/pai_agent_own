export type NodeType = 'LLM' | 'TOOL' | 'RAG' | 'HUMAN' | 'START' | 'END';

export interface NodeConfig {
  [key: string]: unknown;
}

export interface WorkflowNode {
  nodeKey: string;
  nodeType: NodeType;
  label: string;
  positionX: number;
  positionY: number;
  configJson: string;
}

export interface WorkflowEdge {
  sourceNodeKey: string;
  targetNodeKey: string;
  sourceHandle?: string;
  targetHandle?: string;
  dataType?: string;
}

export interface Workflow {
  id: number;
  name: string;
  description: string;
  isTemplate: boolean;
  templateCategory: string;
  nodes: WorkflowNode[];
  edges: WorkflowEdge[];
}
