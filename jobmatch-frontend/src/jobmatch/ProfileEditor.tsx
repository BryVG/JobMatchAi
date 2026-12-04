import { useState, type FormEvent } from 'react';
import type { ResumeProfile } from './jobmatch.types';

interface ProfileEditorProps {
  profile: ResumeProfile | null;
  busy: boolean;
  loading: boolean;
  onUpload: (file: File) => Promise<boolean>;
}

export default function ProfileEditor({ profile, busy, loading, onUpload }: ProfileEditorProps) {
  const [file, setFile] = useState<File | null>(null);

  async function handleUpload(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const form = event.currentTarget;
    if (file && await onUpload(file)) {
      setFile(null);
      form.reset();
    }
  }

  return (
    <section className="jobmatch-panel">
      <div className="jobmatch-section-heading">
        <div>
          <h2>Versão atual do currículo</h2>
          <p>O PDF é validado e seu texto integral é extraído pelo backend para a avaliação.</p>
        </div>
      </div>

      {profile && (
        <p>
          {profile.fileName ?? 'Currículo'} — versão {profile.versionNumber ?? 'indisponível'}
          {profile.fileHash ? ` · SHA-256 ${profile.fileHash}` : ''}
        </p>
      )}

      <form className="jobmatch-upload-form" onSubmit={handleUpload}>
        <label>
          Enviar nova versão em PDF (máximo 1 MB)
          <input
            type="file"
            accept=".pdf,application/pdf"
            onChange={(event) => setFile(event.currentTarget.files?.[0] ?? null)}
          />
        </label>
        <button
          className="jobmatch-button jobmatch-button-secondary"
          type="submit"
          disabled={busy || loading || !file}
        >
          {busy ? 'Processando…' : 'Enviar nova versão'}
        </button>
      </form>
    </section>
  );
}
