export type UUID = string;
export type LocalDateTime = string;

export interface ApiErrorResponse {
  status: number;
  message: string;
  errors: Record<string, string> | null;
}
