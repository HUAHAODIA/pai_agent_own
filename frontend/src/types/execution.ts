export type ExecutionStatus = 'PENDING' | 'RUNNING' | 'PAUSED' | 'COMPLETED' | 'FAILED' | 'CANCELLED';

export interface ExecutionResponse {
  executionId: number;
  status: string;
  threadId: string;
}

export interface LogEntry {
  id: number;
  nodeKey: string | null;
  level: string;
  message: string;
  timestamp: string;
}

export interface NodeExecutionState {
  nodeKey: string;
  status: 'idle' | 'running' | 'completed' | 'failed' | 'waiting';
  output?: Record<string, unknown>;
  duration?: number;
}
