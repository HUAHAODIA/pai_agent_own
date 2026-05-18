import api from './api';
import type { Workflow } from '../types/workflow';

export const workflowApi = {
  list: () => api.get<Workflow[]>('/workflows').then(r => r.data),

  get: (id: number) => api.get<Workflow>(`/workflows/${id}`).then(r => r.data),

  create: (data: Partial<Workflow>) => api.post<Workflow>('/workflows', data).then(r => r.data),

  update: (id: number, data: Partial<Workflow>) => api.put<Workflow>(`/workflows/${id}`, data).then(r => r.data),

  delete: (id: number) => api.delete(`/workflows/${id}`),

  duplicate: (id: number) => api.post<Workflow>(`/workflows/${id}/duplicate`).then(r => r.data),

  listTemplates: () => api.get<Workflow[]>('/workflows/templates').then(r => r.data),
};
