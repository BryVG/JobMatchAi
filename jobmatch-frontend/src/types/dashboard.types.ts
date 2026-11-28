import type { ReactNode } from 'react';
import type { JobResponseDTO } from './job.types';
import type { MatchResponseDTO, MatchStatus } from './match.types';
import type { ResumeResponseDTO } from './resume.types';
import type { UserResponseDTO } from './user.types';
import type { UUID, LocalDateTime } from './common.types';

export type MetricAccent = 'blue' | 'violet' | 'green';

export interface NavItem {
  label: string;
  active?: boolean;
}

export interface DashboardMetric {
  title: string;
  value: string;
  trend: string;
  accent: MetricAccent;
}

export interface DashboardDataState {
  jobs: JobResponseDTO[];
  resumes: ResumeResponseDTO[];
  matches: MatchResponseDTO[];
  user: UserResponseDTO | null;
  jobsLoading: boolean;
  resumesLoading: boolean;
  matchesLoading: boolean;
  userLoading: boolean;
  jobsError: string | null;
  resumesError: string | null;
  matchesError: string | null;
  userError: string | null;
}

export interface DashboardHookResult extends DashboardDataState {
  hasValidUserId: boolean;
  userIdMessage: string | null;
}

export interface JobCardViewModel {
  id: UUID;
  company: string;
  initial: string;
  role: string;
  location: string;
  mode: string;
  applicationUrl: string | null;
}

export interface DashboardActivity {
  id: UUID;
  resumeName: string;
  jobLabel: string;
  score: number | null;
  status: MatchStatus;
  createdAt: LocalDateTime;
}

export interface DashboardStateMessageProps {
  children: ReactNode;
  isError?: boolean;
}

export interface HeaderProps {
  user: UserResponseDTO | null;
}

export interface SidebarProps extends HeaderProps {
  userLoading: boolean;
}

export interface MetricCardProps extends DashboardMetric {}

export interface JobCardProps {
  job: JobCardViewModel;
  featured: boolean;
}

export interface RecommendedJobsProps {
  jobs: JobResponseDTO[];
  loading: boolean;
  error: string | null;
}

export interface RecentActivityProps {
  matches: MatchResponseDTO[];
  resumes: ResumeResponseDTO[];
  jobs: JobResponseDTO[];
  loading: boolean;
  error: string | null;
  userIdMessage: string | null;
}

export interface ActivityRowProps {
  activity: DashboardActivity;
}
