import api, { type RequestOptions } from './api';
import type { UUID } from '../types/common.types';
import type { ResumeResponseDTO, UploadResumePayload } from '../types/resume.types';

export async function listResumesByUser(
  userId: UUID,
  { signal }: RequestOptions = {},
): Promise<ResumeResponseDTO[]> {
  const response = await api.get<ResumeResponseDTO[]>(`/resumes/user/${userId}`, { signal });
  return response.data;
}

export async function uploadResume(
  { file, userId, fileName, fileUrl }: UploadResumePayload,
  { signal }: RequestOptions = {},
): Promise<ResumeResponseDTO> {
  if (!file || file.size === 0) {
    throw new TypeError('Selecione um arquivo de currículo não vazio.');
  }
  if (!userId || !fileName?.trim() || !fileUrl?.trim()) {
    throw new TypeError('userId, fileName e fileUrl são obrigatórios para enviar o currículo.');
  }

  const formData = new FormData();
  formData.append('file', file);
  formData.append('userId', userId);
  formData.append('fileName', fileName);
  formData.append('fileUrl', fileUrl);

  const response = await api.post<ResumeResponseDTO>('/resumes', formData, { signal });
  return response.data;
}

export async function replaceResume(
  resumeId: UUID,
  userId: UUID,
  file: File,
  { signal }: RequestOptions = {},
): Promise<void> {
  const formData = new FormData();
  formData.append('file', file);
  formData.append('userId', userId);
  await api.put<void>(`/resumes/${resumeId}`, formData, { signal });
}

export async function deleteResume(id: UUID, { signal }: RequestOptions = {}): Promise<void> {
  const response = await api.delete<void>(`/resumes/${id}`, { signal });
  return response.data;
}
