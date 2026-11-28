import type { LocalDateTime, UUID } from './common.types';

export type WorkMode = 'REMOTE' | 'HYBRID' | 'ONSITE' | 'UNKNOWN';

export interface JobResponseDTO {
  id: UUID;
  title: string;
  company: string;
  description: string | null;
  location: string;
  workMode: WorkMode;
  applicationUrl: string | null;
  sourceId: UUID;
  sourceName: string;
  externalId: string | null;
  publishedAt: LocalDateTime | null;
  createdAt: LocalDateTime;
}

export interface JobSearchFilterDTO {
  title?: string | null;
  company?: string | null;
  location?: string | null;
  workMode?: WorkMode | null;
}
