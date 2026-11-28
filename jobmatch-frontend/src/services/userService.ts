import api, { type RequestOptions } from './api';
import type { UUID } from '../types/common.types';
import type { UserResponseDTO } from '../types/user.types';

export async function getUserById(id: UUID, { signal }: RequestOptions = {}): Promise<UserResponseDTO> {
  const response = await api.get<UserResponseDTO>(`/users/${id}`, { signal });
  return response.data;
}
