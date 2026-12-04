import type { LocalDateTime, UUID } from './common.types';

export interface ResumeResponseDTO {
  id: UUID;
  userId: UUID;
  fileName: string;
  fileUrl: string;
  createdAt: LocalDateTime;
}

export interface ResumeRequestDTO {
  userId: UUID;
  fileName: string;
  fileUrl: string;
}

export interface UploadResumePayload extends ResumeRequestDTO {
  file: File;
}
