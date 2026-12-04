export type ApplicationStatus = 'SALVA' | 'CANDIDATADA' | 'ENTREVISTA';

export interface ResumeProfile {
  id: string;
  resumeId: string | null;
  versionNumber: number | null;
  fileName: string | null;
  fileHash: string | null;
  fileSize: number | null;
  mimeType: string | null;
  fileState: string | null;
  createdAt: string | null;
  updatedAt: string | null;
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
  summary?: string | null;
  matchedRequirements?: string[] | null;
  missingRequirements?: string[] | null;
  strengths?: string[] | null;
  gaps?: string[] | null;
  recommendation?: 'STRONGLY_RECOMMENDED' | 'RECOMMENDED' | 'CONSIDER' | 'NOT_RECOMMENDED' | null;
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
