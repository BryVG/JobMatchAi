import type { JobCardProps } from '../../types/dashboard.types';

export default function JobCard({ job, featured }: JobCardProps) {
  return (
    <article className="job-card">
      <div className="job-company">
        <div className="company-avatar">{job.initial}</div>
        <span>{job.company}</span>
      </div>
      <span
        className="match-badge"
        style={{ background: '#f1f3f7', color: 'var(--muted)' }}
        title="O endpoint de vagas não fornece score de compatibilidade"
      >
        Sem análise
      </span>
      <h3>{job.role}</h3>
      <p>{job.location}</p>
      <p className="work-mode"><span>●</span> {job.mode}</p>
      <button type="button" className={featured ? 'primary' : 'secondary'}>Ver vaga</button>
    </article>
  );
}
