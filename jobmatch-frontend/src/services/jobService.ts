import api, { type RequestOptions } from './api';
import type { JobResponseDTO, JobSearchFilterDTO } from '../types/job.types';
import type { UUID } from '../types/common.types';

export async function listJobs(params: JobSearchFilterDTO = {}, { signal }: RequestOptions = {}): Promise<JobResponseDTO[]> {
 
  const response = await api.get<JobResponseDTO[]>('/jobs', { params, signal });
  
  return response.data;
}

export async function getJobById(id: UUID, { signal }: RequestOptions = {}): Promise<JobResponseDTO> {
  const response = await api.get<JobResponseDTO>(`/jobs/${id}`, { signal });
  return response.data;
}

export async function searchJobs(
  filters: JobSearchFilterDTO,
  { signal }: RequestOptions = {},
): Promise<JobResponseDTO[]> {
  const response = await api.post<JobResponseDTO[]>('/jobs/search', filters, { signal });
  return response.data;
}
