import { apiRequest } from './api';
import type { DashboardQuery, DashboardResponse } from '../types/analitica';

function buildQuery(params: DashboardQuery): string {
  const sp = new URLSearchParams();
  Object.entries(params).forEach(([key, value]) => {
    if (value !== undefined && value !== null && value !== '') {
      sp.set(key, String(value));
    }
  });
  const query = sp.toString();
  return query ? `?${query}` : '';
}

export const analiticaApi = {
  dashboard: (query: DashboardQuery) =>
    apiRequest<DashboardResponse>(`/api/analitica/dashboard${buildQuery(query)}`),
};
