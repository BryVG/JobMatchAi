import type { LocalDateTime, UUID } from './common.types';

export type SourceType = 'JOB_BOARD' | 'COMPANY_SITE' | 'AGGREGATOR' | 'OTHER';
export type JobSourceStatus = 'ACTIVE' | 'UNDER_REVIEW' | 'UNSUPPORTED';

export interface JobSourceDTO {
  id: UUID;
  name: string;
  baseUrl: string;
  sourceType: SourceType;
  status: JobSourceStatus;
  createdAt: LocalDateTime;
}

export interface SourceMonitorRequestDTO {
  userId: UUID;
  sourceId: UUID;
}
