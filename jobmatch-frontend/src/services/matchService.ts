import api, { type RequestOptions } from './api';
import type { UUID } from '../types/common.types';
import type { MatchAnalyzeRequestDTO, MatchResponseDTO } from '../types/match.types';

export async function listMatchesByUser(
  userId: UUID,
  { signal }: RequestOptions = {},
): Promise<MatchResponseDTO[]> {
  const response = await api.get<MatchResponseDTO[]>(`/matches/user/${userId}`, { signal });
  return response.data;
}

export async function analyzeMatch(
  { resumeId, jobId }: MatchAnalyzeRequestDTO,
  { signal }: RequestOptions = {},
): Promise<MatchResponseDTO> {
  const response = await api.post<MatchResponseDTO>('/matches/analyze', null, {
    params: { resumeId, jobId },
    signal,
  });
  return response.data;
}
