import axios from 'axios';
import api, { type RequestOptions } from '../services/api';
import type {
  ApplicationStatus,
  ApiErrorResponse,
  DiscoveredJob,
  ResumeProfile,
  ResumeProfileUpdate,
  JobDiscoveryRequest,
} from './jobmatch.types';

export async function uploadResumeProfile(
  file: File | null,
  text: string,
  { signal }: RequestOptions = {},
): Promise<ResumeProfile> {
  if ((file === null) === !text.trim()) {
    throw new TypeError('Selecione um PDF ou informe o texto do currículo.');
  }
  if (file && file.size > 1024 * 1024) {
    throw new TypeError('O PDF deve ter no máximo 1 MB.');
  }

  const formData = new FormData();
  if (file) {
    formData.append('file', file);
  } else {
    formData.append('text', text);
  }
  const response = await api.post<ResumeProfile>('/jobmatch/profile', formData, { signal });
  return response.data;
}

export async function getResumeProfile(
  resumeId?: string,
  userId?: string,
  { signal }: RequestOptions = {},
): Promise<ResumeProfile> {
  const response = await api.get<ResumeProfile>('/jobmatch/profile', {
    signal,
    params: resumeId && userId ? { resumeId, userId } : undefined,
  });
  return response.data;
}

export async function updateResumeProfile(
  profile: ResumeProfileUpdate,
  resumeId?: string,
  userId?: string,
  { signal }: RequestOptions = {},
): Promise<ResumeProfile> {
  const response = await api.put<ResumeProfile>('/jobmatch/profile', profile, {
    signal,
    params: resumeId && userId ? { resumeId, userId } : undefined,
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
