import { getInitials } from '../../utils/userDisplay';
import type { HeaderProps } from '../../types/dashboard.types';

export default function Header({ user }: HeaderProps) {
  return (
    <header className="dashboard-header">
      <div>
        <h1>Dashboard</h1>
        <p>Bem-vindo de volta!</p>
      </div>
      <div className="header-actions">
        <label className="search-field">
          <span aria-hidden="true">⌕</span>
          <input type="search" placeholder="Buscar vagas ou empresas..." aria-label="Buscar vagas ou empresas" />
        </label>
        <button className="notification-button" type="button" aria-label="Notificações">!</button>
        <div className="header-avatar" aria-label={user?.name || 'Usuário não identificado'}>
          {getInitials(user?.name)}
        </div>
        <button className="chevron-button" type="button" aria-label="Abrir menu do usuário">⌄</button>
      </div>
    </header>
  );
}
