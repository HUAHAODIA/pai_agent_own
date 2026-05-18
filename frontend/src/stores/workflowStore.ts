import { create } from 'zustand';
import type { NodeType } from '../types/workflow';
import { workflowApi } from '../services/workflowApi';
import type { Node, Edge } from '@xyflow/react';

interface WorkflowState {
  workflowId: number | null;
  workflowName: string;
  nodes: Node[];
  edges: Edge[];
  isDirty: boolean;
  isLoading: boolean;

  loadWorkflow: (id: number) => Promise<void>;
  newWorkflow: () => void;
  saveWorkflow: () => Promise<void>;
  setName: (name: string) => void;
  addNode: (type: NodeType, position: { x: number; y: number }) => void;
  updateNodeConfig: (nodeId: string, config: Record<string, unknown>) => void;
  setNodes: (nodes: Node[]) => void;
  setEdges: (edges: Edge[]) => void;
}

const NODE_COLORS: Record<NodeType, string> = {
  LLM: '#4f86f7',
  TOOL: '#f59e0b',
  RAG: '#10b981',
  HUMAN: '#8b5cf6',
  START: '#6b7280',
  END: '#ef4444',
};

const DEFAULT_CONFIGS: Record<NodeType, Record<string, unknown>> = {
  LLM: { model: 'deepseek-chat', systemPrompt: '', temperature: 0.7, maxTokens: 2048, inputMapping: {} },
  TOOL: { toolId: 'score_calculator', parameters: {}, timeout: 30000 },
  RAG: { knowledgeBaseId: '', topK: 5, similarityThreshold: 0.7, model: 'deepseek-chat' },
  HUMAN: { prompt: '请审核此内容', role: 'teacher', approvalType: 'approve_reject', timeout: 3600000 },
  START: {},
  END: {},
};

const NODE_LABELS: Record<NodeType, string> = {
  LLM: '大模型',
  TOOL: '工具',
  RAG: 'RAG检索',
  HUMAN: '人工审核',
  START: '开始',
  END: '结束',
};

export const useWorkflowStore = create<WorkflowState>((set, get) => ({
  workflowId: null,
  workflowName: '未命名工作流',
  nodes: [],
  edges: [],
  isDirty: false,
  isLoading: false,

  loadWorkflow: async (id: number) => {
    set({ isLoading: true });
    try {
      const wf = await workflowApi.get(id);
      const nodes: Node[] = wf.nodes.map(n => ({
        id: n.nodeKey,
        type: n.nodeType.toLowerCase(),
        position: { x: n.positionX, y: n.positionY },
        data: {
          label: n.label,
          nodeType: n.nodeType,
          config: JSON.parse(n.configJson || '{}'),
          color: NODE_COLORS[n.nodeType],
        },
      }));
      const edges: Edge[] = wf.edges.map((e, i) => ({
        id: `e-${i}`,
        source: e.sourceNodeKey,
        target: e.targetNodeKey,
        animated: true,
      }));
      set({
        workflowId: wf.id,
        workflowName: wf.name,
        nodes,
        edges,
        isDirty: false,
      });
    } finally {
      set({ isLoading: false });
    }
  },

  newWorkflow: () => {
    set({
      workflowId: null,
      workflowName: '未命名工作流',
      nodes: [],
      edges: [],
      isDirty: false,
    });
  },

  saveWorkflow: async () => {
    const { workflowId, workflowName, nodes, edges } = get();
    const wfNodes = nodes.map(n => ({
      nodeKey: n.id,
      nodeType: (n.data as Record<string, unknown>).nodeType as NodeType,
      label: (n.data as Record<string, unknown>).label as string,
      positionX: n.position.x,
      positionY: n.position.y,
      configJson: JSON.stringify((n.data as Record<string, unknown>).config || {}),
    }));
    const wfEdges = edges.map(e => ({
      sourceNodeKey: e.source,
      targetNodeKey: e.target,
      dataType: 'text',
    }));
    const payload = { name: workflowName, nodes: wfNodes, edges: wfEdges };

    if (workflowId) {
      await workflowApi.update(workflowId, payload);
    } else {
      const created = await workflowApi.create(payload);
      set({ workflowId: created.id });
    }
    set({ isDirty: false });
  },

  setName: (name: string) => set({ workflowName: name, isDirty: true }),

  addNode: (type: NodeType, position: { x: number; y: number }) => {
    const id = `node_${Date.now()}`;
    const node: Node = {
      id,
      type: type.toLowerCase(),
      position,
      data: {
        label: NODE_LABELS[type],
        nodeType: type,
        config: DEFAULT_CONFIGS[type],
        color: NODE_COLORS[type],
      },
    };
    set(state => ({ nodes: [...state.nodes, node], isDirty: true }));
  },

  updateNodeConfig: (nodeId: string, config: Record<string, unknown>) => {
    set(state => ({
      nodes: state.nodes.map(n =>
        n.id === nodeId
          ? { ...n, data: { ...n.data as object, config: { ...((n.data as Record<string, unknown>).config as Record<string, unknown>), ...config } } }
          : n
      ),
      isDirty: true,
    }));
  },

  setNodes: (nodes: Node[]) => set({ nodes, isDirty: true }),
  setEdges: (edges: Edge[]) => set({ edges, isDirty: true }),
}));
