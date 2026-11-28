import { getInitials } from '../../utils/userDisplay';
import type { ActivityRowProps } from '../../types/dashboard.types';
import type { MatchStatus } from '../../types/match.types';

const statusLabels: Record<MatchStatus, string> = {
  PENDING: 'Pendente',
  PROCESSING: 'Em processamento',
  FAILED: 'Falhou',
  COMPLETED: 'Score indisponível',
};

function formatDate(value: string): string {
  if (!value) {
    return 'Data indisponível';
  }

  const date = new Date(value);
  if (Number.isNaN(date.getTime())) {
    return value;
  }

  return new Intl.DateTimeFormat('pt-BR', {
    dateStyle: 'short',
    timeStyle: 'short',
  }).format(date);
}

export default function ActivityRow({ activity }: ActivityRowProps) {
  const initials = getInitials(activity.resumeName);
  const scoreText = activity.score == null
    ? statusLabels[activity.status] || activity.status || 'Score indisponível'
    : `${new Intl.NumberFormat('pt-BR', { maximumFractionDigits: 2 }).format(activity.score)}%`;
  const progressWidth = activity.score == null
    ? '0%'
    : `${Math.min(100, Math.max(0, activity.score))}%`;

  return (
    <div className="activity-row">
      <div className="activity-resume">
        <div className="resume-avatar">{initials}</div>
        <div>
          <strong>{activity.resumeName}</strong>
          <span>{activity.jobLabel}</span>
        </div>
      </div>
      <div className="activity-match">
        <div className="progress-track">
          {activity.score != null && (
            <span className={activity.score > 85 ? 'green' : 'violet'} style={{ width: progressWidth }} />
          )}
        </div>
        <strong>{scoreText}</strong>
      </div>
      <time dateTime={activity.createdAt || undefined}>{formatDate(activity.createdAt)}</time>
    </div>
  );
}
