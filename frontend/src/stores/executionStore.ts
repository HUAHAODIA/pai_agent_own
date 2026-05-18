import { create } from 'zustand';
import type { ExecutionStatus, LogEntry, NodeExecutionState } from '../types/execution';

interface ExecutionState {
  executionId: number | null;
  status: ExecutionStatus | null;
  logs: LogEntry[];
  nodeStates: Map<string, NodeExecutionState>;
  isRunning: boolean;

  startExecution: (executionId: number) => void;
  addLog: (log: LogEntry) => void;
  updateNodeState: (nodeKey: string, state: Partial<NodeExecutionState>) => void;
  setStatus: (status: ExecutionStatus) => void;
  reset: () => void;
}

export const useExecutionStore = create<ExecutionState>((set) => ({
  executionId: null,
  status: null,
  logs: [],
  nodeStates: new Map(),
  isRunning: false,

  startExecution: (executionId: number) =>
    set({ executionId, status: 'RUNNING', logs: [], nodeStates: new Map(), isRunning: true }),

  addLog: (log: LogEntry) =>
    set(state => ({ logs: [...state.logs, log] })),

  updateNodeState: (nodeKey: string, update: Partial<NodeExecutionState>) =>
    set(state => {
      const newMap = new Map(state.nodeStates);
      const existing = newMap.get(nodeKey) || { nodeKey, status: 'idle' as const };
      newMap.set(nodeKey, { ...existing, ...update });
      return { nodeStates: newMap };
    }),

  setStatus: (status: ExecutionStatus) =>
    set({ status, isRunning: status === 'RUNNING' || status === 'PAUSED' }),

  reset: () =>
    set({ executionId: null, status: null, logs: [], nodeStates: new Map(), isRunning: false }),
}));
