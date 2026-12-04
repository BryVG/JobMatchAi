import axios from 'axios';
import api, { type RequestOptions } from '../services/api';
import type {
  ApplicationStatus,
  ApiErrorResponse,
  DiscoveredJob,
  ResumeProfile,
  JobDiscoveryRequest,
} from './jobmatch.types';

export async function getResumeProfile(
  resumeId: string,
  userId: string,
  { signal }: RequestOptions = {},
): Promise<ResumeProfile> {
  const response = await api.get<ResumeProfile>('/jobmatch/profile', {
    signal,
    params: { resumeId, userId },
  });
  return response.data;
}

export async function getResumeVersions(
  resumeId: string,
  userId: string,
  { signal }: RequestOptions = {},
): Promise<ResumeProfile[]> {
  const response = await api.get<ResumeProfile[]>('/jobmatch/profile/versions', {
    signal,
    params: { resumeId, userId },
  });
  return response.data;
}

export async function listResumeEvaluations(
  resumeId: string,
  userId: string,
  { signal }: RequestOptions = {},
): Promise<DiscoveredJob[]> {
  const response = await api.get<DiscoveredJob[]>('/jobmatch/evaluations', {
    signal,
    params: { resumeId, userId },
  });
  return response.data;
}

export async function discoverJobs(request: JobDiscoveryRequest | undefined, { signal }: RequestOptions = {}): Promise<DiscoveredJob[]> {
  const response = await api.post<DiscoveredJob[]>('/jobmatch/discover', request, { signal });
  return response.data;
}

export async function listDiscoveredJobs({ signal }: RequestOptions = {}): Promise<DiscoveredJob[]> {
  const response = await api.get<DiscoveredJob[]>('/jobmatch/jobs', { signal });
  return response.data;
}

export async function updateJobStatus(
  id: string,
  status: ApplicationStatus,
  { signal }: RequestOptions = {},
): Promise<DiscoveredJob> {
  const response = await api.put<DiscoveredJob>(
    `/jobmatch/jobs/${id}/status`,
    { status },
    { signal },
  );
  return response.data;
}

export function getJobMatchError(error: unknown): string {
  if (axios.isAxiosError<ApiErrorResponse>(error)) {
    return error.response?.data?.message || error.message || 'Falha ao comunicar com o backend.';
  }
  if (error instanceof Error) {
    return error.message;
  }
  return 'Ocorreu um erro inesperado.';
}
