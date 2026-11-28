import api, { type RequestOptions } from './api';
import type { JobSourceDTO, SourceMonitorRequestDTO } from '../types/source.types';

export async function listSources({ signal }: RequestOptions = {}): Promise<JobSourceDTO[]> {
  const response = await api.get<JobSourceDTO[]>('/sources', { signal });
  return response.data;
}

export async function monitorSource(
  { userId, sourceId }: SourceMonitorRequestDTO,
  { signal }: RequestOptions = {},
): Promise<void> {
  const response = await api.post<void>('/sources/monitor', { userId, sourceId }, { signal });
  return response.data;
}
