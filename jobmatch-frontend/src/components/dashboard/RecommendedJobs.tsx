import JobCard from './JobCard';
import type { DashboardStateMessageProps, JobCardViewModel, RecommendedJobsProps } from '../../types/dashboard.types';
import type { JobResponseDTO, WorkMode } from '../../types/job.types';

const workModes: Record<WorkMode, string> = {
  REMOTE: 'Remoto',
  HYBRID: 'Híbrido',
  ONSITE: 'Presencial',
  UNKNOWN: 'Não informada',
};

function mapJob(job: JobResponseDTO): JobCardViewModel {
  const company = job.company?.trim() || 'Empresa não informada';

  return {
    id: job.id,
    company,
    initial: company === 'Empresa não informada' ? '?' : company.charAt(0).toUpperCase(),
    role: job.title || 'Cargo não informado',
    location: job.location || 'Localização não informada',
    mode: workModes[job.workMode] || 'Não informada',
    applicationUrl: job.applicationUrl,
  };
}

function StateMessage({ children, isError = false }: DashboardStateMessageProps) {
  return (
    <p
      role={isError ? 'alert' : 'status'}
      style={{ margin: '0', padding: '16px', color: isError ? '#9b2c2c' : 'var(--muted)', fontSize: '12px' }}
    >
      {children}
    </p>
  );
}

export default function RecommendedJobs({ jobs, loading, error }: RecommendedJobsProps) {
  return (
    <section className="recommended-section">
      <div className="section-heading">
        <h2>Vagas disponíveis</h2>
        <button type="button">Ver todas</button>
      </div>
      {loading ? (
        <StateMessage>Carregando vagas…</StateMessage>
      ) : error ? (
        <StateMessage isError>Não foi possível carregar as vagas: {error}</StateMessage>
      ) : jobs.length === 0 ? (
        <StateMessage>Nenhuma vaga foi retornada pela API.</StateMessage>
      ) : (
        <div className="job-grid">
          {jobs.map((job, index) => (
            <JobCard job={mapJob(job)} featured={index === 0} key={job.id} />
          ))}
        </div>
      )}
    </section>
  );
}
