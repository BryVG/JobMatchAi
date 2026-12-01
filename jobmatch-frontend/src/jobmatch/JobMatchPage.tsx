import { useCallback, useEffect, useState } from 'react';
import type { ApplicationStatus, DiscoveredJob, ResumeProfile, ResumeProfileUpdate } from './jobmatch.types';
import {
  discoverJobs,
  getJobMatchError,
  getResumeProfile,
  listDiscoveredJobs,
  updateJobStatus,
  updateResumeProfile,
  uploadResumeProfile,
} from './jobmatchService';
import OpportunityCard from './OpportunityCard';
import ProfileEditor from './ProfileEditor';
import './jobmatch.css';
import { listResumesByUser } from '../services/resumeService';
import type { ResumeResponseDTO } from '../types/resume.types';

const configuredUserId = import.meta.env.VITE_DEV_USER_ID?.trim() || '';

export default function JobMatchPage() {
  const [profile, setProfile] = useState<ResumeProfile | null>(null);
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
  const [experienceLevel, setExperienceLevel] = useState('Júnior');
  const [limit, setLimit] = useState(10);

  const loadData = useCallback(async (signal: AbortSignal) => {
    setLoading(true);
    setPageError('');
    const [profileResult, jobsResult] = await Promise.allSettled([
      getResumeProfile(undefined, undefined, { signal }),
      listDiscoveredJobs({ signal }),
    ]);

    if (signal.aborted) {
      return;
    }

    if (profileResult.status === 'fulfilled') {
      setProfile(profileResult.value);
    } else if (getStatus(profileResult.reason) !== 404) {
      setProfileError(getJobMatchError(profileResult.reason));
    }

    if (jobsResult.status === 'fulfilled') {
      setJobs(jobsResult.value);
    } else {
      setPageError(getJobMatchError(jobsResult.reason));
    }
    setLoading(false);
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
        .catch((error: unknown) => setJobError(getJobMatchError(error)));
    }
    return () => controller.abort();
  }, [loadData]);

  useEffect(() => {
    if (!resumeId || !configuredUserId) {
      return;
    }
    const controller = new AbortController();
    void getResumeProfile(resumeId, configuredUserId, { signal: controller.signal })
      .then((currentProfile) => setProfile(currentProfile))
      .catch((error: unknown) => {
        if (!controller.signal.aborted) {
          setProfileError(getJobMatchError(error));
        }
      });
    return () => controller.abort();
  }, [resumeId]);

  async function handleUpload(file: File | null, text: string): Promise<boolean> {
    setBusy(true);
    setProfileError('');
    try {
      setProfile(await uploadResumeProfile(file, text));
      return true;
    } catch (error: unknown) {
      setProfileError(getJobMatchError(error));
      return false;
    } finally {
      setBusy(false);
    }
  }

  async function handleSaveProfile(updatedProfile: ResumeProfileUpdate) {
    setBusy(true);
    setProfileError('');
    try {
      setProfile(await updateResumeProfile(updatedProfile, resumeId || undefined, configuredUserId || undefined));
    } catch (error: unknown) {
      setProfileError(getJobMatchError(error));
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
      const discoveredJobs = await discoverJobs({
        userId: configuredUserId,
        resumeId,
        targetRole,
        location,
        radiusKm,
        experienceLevel,
        limit,
      });
      setJobs(discoveredJobs);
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
            <p>Selecione o currículo usado nesta execução.</p>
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

      <ProfileEditor
        profile={profile}
        busy={busy}
        loading={loading}
        onUpload={handleUpload}
        onSave={handleSaveProfile}
      />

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

function getStatus(error: unknown): number | undefined {
  if (typeof error === 'object' && error !== null && 'response' in error) {
    const response = error.response;
    if (typeof response === 'object' && response !== null && 'status' in response
      && typeof response.status === 'number') {
      return response.status;
    }
  }
  return undefined;
}
