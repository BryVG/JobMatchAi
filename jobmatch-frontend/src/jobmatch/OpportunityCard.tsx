import type { ApplicationStatus, DiscoveredJob } from './jobmatch.types';

interface OpportunityCardProps {
  job: DiscoveredJob;
  busy: boolean;
  onStatusChange: (jobId: string, status: ApplicationStatus) => void;
}

const statusLabels: Record<ApplicationStatus, string> = {
  SALVA: 'Salva',
  CANDIDATADA: 'Candidatada',
  ENTREVISTA: 'Entrevista',
};

const recommendationLabels: Record<NonNullable<DiscoveredJob['recommendation']>, string> = {
  STRONGLY_RECOMMENDED: 'Altamente recomendada',
  RECOMMENDED: 'Recomendada',
  CONSIDER: 'Considerar',
  NOT_RECOMMENDED: 'Não recomendada',
};

function parseStatus(value: string): ApplicationStatus | null {
  switch (value) {
    case 'SALVA':
    case 'CANDIDATADA':
    case 'ENTREVISTA':
      return value;
    default:
      return null;
  }
}

export default function OpportunityCard({ job, busy, onStatusChange }: OpportunityCardProps) {
  return (
    <article className="jobmatch-opportunity">
      <div className="jobmatch-opportunity-main">
        <div className="jobmatch-score">
          {job.compatibilityScore == null ? 'Pendente' : `${job.compatibilityScore}%`}
        </div>
        <div className="jobmatch-opportunity-copy">
          <h3>{job.title}</h3>
          <p>{job.company}</p>
          {job.location && <span>{job.location}</span>}
          {job.workMode && <span>Modalidade: {job.workMode}</span>}
          {job.source && <span>Fonte: {job.source}</span>}
          {job.publicationDate && <span>Publicação: {job.publicationDate}</span>}
          {job.verificationStatus && <span>Status da vaga: {job.verificationStatus}</span>}
          {job.profileVersion && <span>Currículo utilizado: {job.profileVersion}</span>}
          {job.recommendation && <strong>{recommendationLabels[job.recommendation]}</strong>}
          <span>{job.summary ?? job.justification ?? 'Avaliação ainda não disponível.'}</span>
          {job.matchedRequirements && job.matchedRequirements.length > 0 && (
            <span>Requisitos atendidos: {job.matchedRequirements.join('; ')}</span>
          )}
          {job.missingRequirements && job.missingRequirements.length > 0 && (
            <span>Requisitos ausentes: {job.missingRequirements.join('; ')}</span>
          )}
          {job.strengths && job.strengths.length > 0 && (
            <span>Pontos fortes: {job.strengths.join('; ')}</span>
          )}
          {job.gaps && job.gaps.length > 0 && (
            <span>Lacunas: {job.gaps.join('; ')}</span>
          )}
        </div>
      </div>
      <div className="jobmatch-opportunity-actions">
        <label className="jobmatch-status-control">
          <span>Status</span>
          <select
            value={job.status}
            disabled={busy}
            onChange={(event) => {
              const status = parseStatus(event.target.value);
              if (status) {
                onStatusChange(job.id, status);
              }
            }}
          >
            {Object.entries(statusLabels).map(([value, label]) => (
              <option key={value} value={value}>{label}</option>
            ))}
          </select>
        </label>
        <a href={job.originalUrl} target="_blank" rel="noopener noreferrer">
          Ver vaga original
        </a>
      </div>
    </article>
  );
}
