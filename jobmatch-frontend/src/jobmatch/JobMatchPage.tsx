import { useCallback, useEffect, useState } from 'react';
import type { ApplicationStatus, DiscoveredJob, ResumeProfile } from './jobmatch.types';
import {
  discoverJobs,
  getJobMatchError,
  getResumeProfile,
  getResumeVersions,
  listDiscoveredJobs,
  listResumeEvaluations,
  updateJobStatus,
} from './jobmatchService';
import OpportunityCard from './OpportunityCard';
import ProfileEditor from './ProfileEditor';
import './jobmatch.css';
import { listResumesByUser, replaceResume, uploadResume } from '../services/resumeService';
import type { ResumeResponseDTO } from '../types/resume.types';

const configuredUserId = import.meta.env.VITE_DEV_USER_ID?.trim() || '';
console.log('Configured User ID:', configuredUserId);

export default function JobMatchPage() {
  const [profile, setProfile] = useState<ResumeProfile | null>(null);
  const [versions, setVersions] = useState<ResumeProfile[]>([]);
  const [evaluations, setEvaluations] = useState<DiscoveredJob[]>([]);
  const [jobs, setJobs] = useState<DiscoveredJob[]>([]);
  const [pageError, setPageError] = useState('');
  const [profileError, setProfileError] = useState('');
  const [jobError, setJobError] = useState('');
  const [loading, setLoading] = useState(true);
  const [busy, setBusy] = useState(false);
  const [discovering, setDiscovering] = useState(false);
  const [statusBusyId, setStatusBusyId] = useState<string | null>(null);
  const [resumes, setResumes] = useState<ResumeResponseDTO[]>([]);
  const [resumeId, setResumeId] = useState('');
  const [targetRole, setTargetRole] = useState('');
  const [location, setLocation] = useState('');
  const [radiusKm, setRadiusKm] = useState(50);
  const [experienceLevel, setExperienceLevel] = useState('');
  const [limit, setLimit] = useState(10);

  const loadData = useCallback(async (signal: AbortSignal) => {
    setLoading(true);
    setPageError('');
    try {
      setJobs(await listDiscoveredJobs({ signal }));
    } catch (error: unknown) {
      if (!signal.aborted) {
        setPageError(getJobMatchError(error));
      }
    } finally {
      if (!signal.aborted) {
        setLoading(false);
      }
    }
  }, []);

  useEffect(() => {
    const controller = new AbortController();
    void loadData(controller.signal);
    if (configuredUserId) {
      void listResumesByUser(configuredUserId, { signal: controller.signal })
        .then((items) => {
          setResumes(items);
          if (items.length > 0) {
            setResumeId((current) => current || items[0].id);
          }
        })
        .catch((error: unknown) => {
          if (!controller.signal.aborted) {
            setJobError(getJobMatchError(error));
          }
        });
    }
    return () => controller.abort();
  }, [loadData]);

  useEffect(() => {
    if (!resumeId || !configuredUserId) {
      setProfile(null);
      setVersions([]);
      setEvaluations([]);
      return;
    }
    const controller = new AbortController();
    void Promise.all([
      getResumeProfile(resumeId, configuredUserId, { signal: controller.signal }),
      getResumeVersions(resumeId, configuredUserId, { signal: controller.signal }),
      listResumeEvaluations(resumeId, configuredUserId, { signal: controller.signal }),
    ])
      .then(([currentProfile, resumeVersions, resumeEvaluations]) => {
        setProfile(currentProfile);
        setVersions(resumeVersions);
        setEvaluations(resumeEvaluations);
        setProfileError('');
      })
      .catch((error: unknown) => {
        if (!controller.signal.aborted) {
          setProfile(null);
          setVersions([]);
          setEvaluations([]);
          setProfileError(getJobMatchError(error));
        }
      });
    return () => controller.abort();
  }, [resumeId]);

  async function handleUpload(file: File): Promise<boolean> {
    if (!configuredUserId) {
      setProfileError('Configure um usuário antes de enviar um currículo.');
      return false;
    }
    if (file.size > 1024 * 1024) {
      setProfileError('O PDF deve ter no máximo 1 MB.');
      return false;
    }

    setBusy(true);
    setProfileError('');
    try {
      if (resumeId) {
        await replaceResume(resumeId, configuredUserId, file);
        const [currentProfile, resumeList, resumeVersions, resumeEvaluations] = await Promise.all([
          getResumeProfile(resumeId, configuredUserId),
          listResumesByUser(configuredUserId),
          getResumeVersions(resumeId, configuredUserId),
          listResumeEvaluations(resumeId, configuredUserId),
        ]);
        setProfile(currentProfile);
        setResumes(resumeList);
        setVersions(resumeVersions);
        setEvaluations(resumeEvaluations);
      } else {
        const createdResume = await uploadResume({
          file,
          userId: configuredUserId,
          fileName: file.name,
          fileUrl: file.name,
        });
        setResumes((current) => [createdResume, ...current]);
        setResumeId(createdResume.id);
      }
      return true;
    } catch (error: unknown) {
      setProfileError(getJobMatchError(error));
      return false;
    } finally {
      setBusy(false);
    }
  }

  async function handleDiscover() {
    if (!configuredUserId || !resumeId) {
      setJobError('Selecione um usuário configurado e um currículo antes da pesquisa.');
      return;
    }
    setDiscovering(true);
    setJobError('');
    try {
      const request = {
        userId: configuredUserId,
        resumeId,
        targetRole,
        location,
        radiusKm,
        experienceLevel,
        limit,
      };
      const discoveredJobs = await discoverJobs(request);
      setJobs(discoveredJobs);
      setEvaluations(await listResumeEvaluations(resumeId, configuredUserId));
      if (discoveredJobs.length === 0) {
        setJobError('Nenhuma vaga compatível foi encontrada nas fontes configuradas.');
      }
    } catch (error: unknown) {
      setJobError(getJobMatchError(error));
    } finally {
      setDiscovering(false);
    }
  }

  async function handleStatusChange(jobId: string, status: ApplicationStatus) {
    setStatusBusyId(jobId);
    setJobError('');
    try {
      const updatedJob = await updateJobStatus(jobId, status);
      setJobs((currentJobs) => currentJobs.map((job) => job.id === jobId ? updatedJob : job));
    } catch (error: unknown) {
      setJobError(getJobMatchError(error));
    } finally {
      setStatusBusyId(null);
    }
  }

  return (
    <main className="jobmatch-page">
      <header className="jobmatch-header">
        <div>
          <a className="jobmatch-back-link" href="/">Voltar ao Dashboard</a>
          <h1>Descoberta inteligente de vagas</h1>
          <p>As vagas vêm de boards Greenhouse configurados; a compatibilidade é uma estimativa de IA.</p>
        </div>
        <button
          className="jobmatch-button"
          type="button"
          disabled={!profile || discovering || loading}
          onClick={() => void handleDiscover()}
        >
          {discovering ? 'Buscando e avaliando…' : 'Buscar vagas compatíveis'}
        </button>
      </header>

      {pageError && <p className="jobmatch-alert" role="alert">{pageError}</p>}
      {profileError && <p className="jobmatch-alert" role="alert">{profileError}</p>}

      <section className="jobmatch-panel">
        <div className="jobmatch-section-heading">
          <div>
            <h2>Critérios da pesquisa</h2>
            <p>Os filtros são informados pelo usuário e não são preenchidos pelo currículo.</p>
          </div>
        </div>
        <div className="jobmatch-profile-form">
          <label>
            Currículo
            <select value={resumeId} onChange={(event) => setResumeId(event.target.value)} disabled={!resumes.length}>
              {resumes.length === 0 && <option value="">Nenhum currículo cadastrado</option>}
              {resumes.map((resume) => (
                <option key={resume.id} value={resume.id}>{resume.fileName}</option>
              ))}
            </select>
          </label>
          <label>
            Cargo
            <input value={targetRole} maxLength={120} onChange={(event) => setTargetRole(event.target.value)} />
          </label>
          <label>
            Localização
            <input value={location} maxLength={120} onChange={(event) => setLocation(event.target.value)} />
          </label>
          <label>
            Raio (km)
            <input type="number" min={1} max={500} value={radiusKm} onChange={(event) => setRadiusKm(Number(event.target.value))} />
          </label>
          <label>
            Nível
            <select value={experienceLevel} onChange={(event) => setExperienceLevel(event.target.value)}>
              <option value="">Qualquer nível</option>
              <option>Estágio</option>
              <option>Júnior</option>
              <option>Pleno</option>
              <option>Sênior</option>
              <option>Lead/Principal</option>
            </select>
          </label>
          <label>
            Limite
            <input type="number" min={1} max={25} value={limit} onChange={(event) => setLimit(Number(event.target.value))} />
          </label>
        </div>
      </section>

      <ProfileEditor profile={profile} busy={busy} loading={loading} onUpload={handleUpload} />

      <section className="jobmatch-panel">
        <div className="jobmatch-section-heading">
          <div>
            <h2>Histórico do currículo e avaliações</h2>
            <p>Versões anteriores mantêm metadados e avaliações, mas não o PDF ou texto integral.</p>
          </div>
        </div>
        {versions.length === 0 ? (
          <p className="jobmatch-state">Nenhuma versão disponível.</p>
        ) : (
          <div className="jobmatch-opportunity-list">
            {versions.map((version) => {
              const versionEvaluations = evaluations.filter((evaluation) => evaluation.resumeProfileId === version.id);
              return (
                <article className="jobmatch-opportunity" key={version.id}>
                  <div className="jobmatch-opportunity-copy">
                    <h3>Versão {version.versionNumber ?? 'indisponível'} — {version.fileName ?? 'Currículo'}</h3>
                    <span>Atualizada: {version.createdAt ?? version.updatedAt ?? 'indisponível'}</span>
                    <span>Estado do arquivo: {version.fileState ?? 'indisponível'}</span>
                    {version.fileHash && <span>SHA-256: {version.fileHash}</span>}
                    <span>{versionEvaluations.length} avaliação(ões)</span>
                    {versionEvaluations.map((evaluation) => (
                      <div key={`${evaluation.id}-${evaluation.resumeProfileId}`}>
                        <strong>{evaluation.title} — {evaluation.company}</strong>
                        <span>
                          {evaluation.compatibilityScore == null
                            ? 'Score indisponível'
                            : `${evaluation.compatibilityScore}%`}
                        </span>
                        <span>{evaluation.summary ?? evaluation.justification ?? 'Detalhes indisponíveis.'}</span>
                      </div>
                    ))}
                  </div>
                </article>
              );
            })}
          </div>
        )}
      </section>

      <section className="jobmatch-panel">
        <div className="jobmatch-section-heading">
          <div>
            <h2>Oportunidades</h2>
            <p>{jobs.length} resultado(s), ordenados por compatibilidade.</p>
          </div>
        </div>
        {jobError && <p className="jobmatch-alert" role="alert">{jobError}</p>}
        {loading ? (
          <p className="jobmatch-state">Carregando oportunidades…</p>
        ) : jobs.length === 0 ? (
          <p className="jobmatch-state">Envie um currículo e inicie uma busca para ver oportunidades.</p>
        ) : (
          <div className="jobmatch-opportunity-list">
            {jobs.map((job) => (
              <OpportunityCard
                key={job.id}
                job={job}
                busy={statusBusyId === job.id}
                onStatusChange={(id, status) => void handleStatusChange(id, status)}
              />
            ))}
          </div>
        )}
      </section>
    </main>
  );
}
