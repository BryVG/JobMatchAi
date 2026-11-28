import type { LocalDateTime, UUID } from './common.types';

export type NotificationType = 'MATCH_RESULT' | 'JOB_ALERT' | 'SYSTEM';
export type NotificationStatus = 'PENDING' | 'SENT' | 'FAILED';

export interface NotificationResponseDTO {
  id: UUID;
  userId: UUID;
  matchResultId: UUID;
  type: NotificationType;
  status: NotificationStatus;
  sentAt: LocalDateTime | null;
  createdAt: LocalDateTime;
}
