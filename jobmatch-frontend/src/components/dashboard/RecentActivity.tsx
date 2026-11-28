import ActivityRow from './ActivityRow';
import type {
  DashboardActivity,
  DashboardStateMessageProps,
  RecentActivityProps,
} from '../../types/dashboard.types';
import type { UUID } from '../../types/common.types';
import type { MatchResponseDTO } from '../../types/match.types';
import type { ResumeResponseDTO } from '../../types/resume.types';

function getCompletedScore(match: MatchResponseDTO): number | null {
  if (match.status !== 'COMPLETED' || match.compatibilityScore == null) {
    return null;
  }

  const score = Number(match.compatibilityScore);
  return Number.isFinite(score) ? score : null;
}

function StateMessage({ children, isError = false }: DashboardStateMessageProps) {
  return (
    <p
      role={isError ? 'alert' : 'status'}
      style={{ margin: '0', padding: '16px 0', color: isError ? '#9b2c2c' : 'var(--muted)', fontSize: '12px' }}
    >
      {children}
    </p>
  );
}

export default function RecentActivity({
  matches,
  resumes,
  jobs,
  loading,
  error,
  userIdMessage,
}: RecentActivityProps) {
  
  const resumesById = new Map<UUID, ResumeResponseDTO>();
  resumes.forEach((resume) => resumesById.set(resume.id, resume));
  
  const jobsById = new Map<UUID, (typeof jobs)[number]>();
  jobs.forEach((job) => jobsById.set(job.id, job));

  const activities: DashboardActivity[] = matches.map((match) => {
    const resume = resumesById.get(match.resumeId);
    const job = jobsById.get(match.jobId);
    const resumeName = resume?.fileName || `Currículo (${match.resumeId})`;
    const jobTitle = job?.title || `Vaga (${match.jobId})`;
    const jobLabel = job?.company ? `${jobTitle} - ${job.company}` : jobTitle;

    return {
      id: match.id,
      resumeName,
      jobLabel,
      score: getCompletedScore(match),
      status: match.status,
      createdAt: match.createdAt,
    };
  });

  return (
    <section className="activity-card">
      <div className="section-heading activity-heading">
        <h2>Atividade recente</h2>
        <button type="button">Ver histórico</button>
      </div>
      <div className="activity-table-header">
        <span>Análise</span>
        <span>Compatibilidade</span>
        <span>Data</span>
      </div>
      {loading ? (
        <StateMessage>Carregando análises…</StateMessage>
      ) : userIdMessage ? (
        <StateMessage>{userIdMessage}</StateMessage>
      ) : error ? (
        <StateMessage isError>Não foi possível carregar as análises: {error}</StateMessage>
      ) : activities.length === 0 ? (
        <StateMessage>Nenhuma análise foi retornada para este usuário.</StateMessage>
      ) : (
        <div className="activity-list">
          {activities.map((activity) => (
            <ActivityRow activity={activity} key={activity.id || `${activity.resumeName}-${activity.createdAt}`} />
          ))}
        </div>
      )}
    </section>
  );
}
