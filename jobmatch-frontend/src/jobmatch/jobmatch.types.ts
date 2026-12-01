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
  compatibilityScore: number | null;
  justification: string | null;
  status: ApplicationStatus;
  updatedAt: string | null;
  location?: string | null;
  workMode?: string | null;
  experienceLevel?: string | null;
  source?: string | null;
  publicationDate?: string | null;
  verificationStatus?: string | null;
  resumeProfileId?: string | null;
  profileVersion?: string | null;
}

export interface JobDiscoveryRequest {
  userId: string;
  resumeId: string;
  targetRole: string;
  location: string;
  radiusKm: number;
  experienceLevel: string;
  limit: number;
}

export interface ApiErrorResponse {
  status: number;
  message: string;
  errors?: Record<string, string> | null;
}
