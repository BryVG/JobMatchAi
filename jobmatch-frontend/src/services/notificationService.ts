import api, { type RequestOptions } from './api';
import type { UUID } from '../types/common.types';
import type { NotificationResponseDTO } from '../types/notification.types';

export async function listNotificationsByUser(
  userId: UUID,
  { signal }: RequestOptions = {},
): Promise<NotificationResponseDTO[]> {
  const response = await api.get<NotificationResponseDTO[]>(`/notifications/user/${userId}`, { signal });
  return response.data;
}
