import type { LocalDateTime, UUID } from './common.types';

export interface UserResponseDTO {
  id: UUID;
  name: string;
  email: string;
  createdAt: LocalDateTime;
}
