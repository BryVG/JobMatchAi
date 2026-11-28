export type ApplicationStatus = 'SALVA' | 'CANDIDATADA' | 'ENTREVISTA';

export interface ResumeProfile {
  id: string;
  targetRole: string | null;
  seniority: string | null;
  skills: string[];
  location: string | null;
  workMode: string | null;
  updatedAt: string | null;
}

export interface ResumeProfileUpdate {
  targetRole: string;
  seniority: string;
  skills: string[];
  location: string;
  workMode: string;
}

export interface DiscoveredJob {
  id: string;
  title: string;
  company: string;
  originalUrl: string;
  compatibilityScore: number;
  justification: string;
  status: ApplicationStatus;
  updatedAt: string | null;
}

export interface ApiErrorResponse {
  status: number;
  message: string;
  errors?: Record<string, string> | null;
}
