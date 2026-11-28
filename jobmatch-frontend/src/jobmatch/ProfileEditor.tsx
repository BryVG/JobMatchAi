import { useEffect, useState, type FormEvent } from 'react';
import type { ResumeProfile, ResumeProfileUpdate } from './jobmatch.types';

interface ProfileEditorProps {
  profile: ResumeProfile | null;
  busy: boolean;
  loading: boolean;
  onUpload: (file: File | null, text: string) => Promise<boolean>;
  onSave: (profile: ResumeProfileUpdate) => Promise<void>;
}

export default function ProfileEditor({ profile, busy, loading, onUpload, onSave }: ProfileEditorProps) {
  const [file, setFile] = useState<File | null>(null);
  const [resumeText, setResumeText] = useState('');
  const [targetRole, setTargetRole] = useState('');
  const [seniority, setSeniority] = useState('');
  const [skills, setSkills] = useState('');
  const [location, setLocation] = useState('');
  const [workMode, setWorkMode] = useState('');

  useEffect(() => {
    setTargetRole(profile?.targetRole ?? '');
    setSeniority(profile?.seniority ?? '');
    setSkills(profile?.skills.join(', ') ?? '');
    setLocation(profile?.location ?? '');
    setWorkMode(profile?.workMode ?? '');
  }, [profile]);

  async function handleUpload(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const form = event.currentTarget;
    if (await onUpload(file, resumeText)) {
      setFile(null);
      setResumeText('');
      form.reset();
    }
  }

  async function handleSave(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    await onSave({
      targetRole,
      seniority,
      skills: skills.split(',').map((skill) => skill.trim()).filter(Boolean),
      location,
      workMode,
    });
  }

  return (
    <section className="jobmatch-panel">
      <div className="jobmatch-section-heading">
        <div>
          <h2>Perfil profissional</h2>
          <p>O arquivo é lido localmente; somente os campos profissionais são salvos.</p>
        </div>
      </div>

      <form className="jobmatch-upload-form" onSubmit={handleUpload}>
        <label>
          Currículo em PDF (máximo 1 MB)
          <input
            type="file"
            accept=".pdf,application/pdf"
            onChange={(event) => setFile(event.currentTarget.files?.[0] ?? null)}
          />
        </label>
        <div className="jobmatch-divider"><span>ou cole o texto</span></div>
        <label>
          Texto do currículo
          <textarea
            rows={5}
            value={resumeText}
            onChange={(event) => setResumeText(event.currentTarget.value)}
            placeholder="Cole o texto do currículo para extrair cargo, senioridade e habilidades."
          />
        </label>
        <button className="jobmatch-button jobmatch-button-secondary" type="submit" disabled={busy || loading}>
          {loading ? 'Carregando perfil…' : busy ? 'Processando…' : 'Extrair perfil'}
        </button>
      </form>

      {profile && (
        <form className="jobmatch-profile-form" onSubmit={handleSave}>
          <label>
            Cargo-alvo
            <input value={targetRole} maxLength={120} onChange={(event) => setTargetRole(event.target.value)} />
          </label>
          <label>
            Senioridade
            <select value={seniority} onChange={(event) => setSeniority(event.target.value)}>
              <option value="">Não identificada</option>
              <option>Estágio</option>
              <option>Júnior</option>
              <option>Pleno</option>
              <option>Sênior</option>
              <option>Lead/Principal</option>
            </select>
          </label>
          <label className="jobmatch-field-wide">
            Habilidades e tecnologias (separadas por vírgula)
            <input value={skills} maxLength={2500} onChange={(event) => setSkills(event.target.value)} />
          </label>
          <label>
            Localização (opcional)
            <input value={location} maxLength={120} onChange={(event) => setLocation(event.target.value)} />
          </label>
          <label>
            Modalidade (opcional)
            <select value={workMode} onChange={(event) => setWorkMode(event.target.value)}>
              <option value="">Não informada</option>
              <option value="REMOTO">Remoto</option>
              <option value="HIBRIDO">Híbrido</option>
              <option value="PRESENCIAL">Presencial</option>
            </select>
          </label>
          <div className="jobmatch-profile-actions jobmatch-field-wide">
            <button className="jobmatch-button" type="submit" disabled={busy || loading}>Salvar perfil</button>
          </div>
        </form>
      )}
    </section>
  );
}
