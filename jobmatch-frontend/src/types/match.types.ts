import type { LocalDateTime, UUID } from './common.types';

export type MatchStatus = 'PENDING' | 'PROCESSING' | 'COMPLETED' | 'FAILED';

export interface MatchResponseDTO {
  id: UUID;
  resumeId: UUID;
  jobId: UUID;
  compatibilityScore: number | null;
  status: MatchStatus;
  strengths: string | null;
  missingRequirements: string | null;
  analysis: string | null;
  createdAt: LocalDateTime;
}

export interface MatchAnalyzeRequestDTO {
  resumeId: UUID;
  jobId: UUID;
}
