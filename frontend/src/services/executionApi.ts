import api from './api';
import type { ExecutionResponse, LogEntry } from '../types/execution';

export const executionApi = {
  start: (workflowId: number, inputVariables?: Record<string, unknown>) =>
    api.post<ExecutionResponse>('/executions', { workflowId, inputVariables }).then(r => r.data),

  getStatus: (id: number) =>
    api.get<Record<string, unknown>>(`/executions/${id}`).then(r => r.data),

  submitHumanInput: (id: number, input: Record<string, unknown>) =>
    api.post(`/executions/${id}/human-input`, input),

  stop: (id: number) => api.post(`/executions/${id}/stop`),

  getLogs: (id: number) =>
    api.get<LogEntry[]>(`/executions/${id}/logs`).then(r => r.data),
};
