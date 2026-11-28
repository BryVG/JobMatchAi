import { navItems } from '../../data/dashboardData';
import { getInitials } from '../../utils/userDisplay';
import type { SidebarProps } from '../../types/dashboard.types';

export default function Sidebar({ user, userLoading }: SidebarProps) {
  const userName = user?.name || (userLoading ? 'Carregando...' : 'Usuário');
  const userEmail = user?.email || (userLoading ? '' : 'Perfil não carregado');

  return (
    <aside className="sidebar">
      <div className="brand">
        <span className="brand-mark">J</span>
        <span className="brand-name">JobMatch <strong>AI</strong></span>
      </div>
      <nav className="nav-list" aria-label="Navegação principal">
        {navItems.map((item, index) => (
          <button className={`nav-item${item.active ? ' active' : ''}`} type="button" key={item.label}>
            <span className="nav-number">{item.active ? index + 1 : '•'}</span>
            <span>{item.label}</span>
          </button>
        ))}
      </nav>
      <div className="sidebar-user">
        <div className="user-avatar">{getInitials(user?.name)}</div>
        <div className="user-copy">
          <strong>{userName}</strong>
          <span>{userEmail}</span>
        </div>
        <button className="more-button" type="button" aria-label="Mais opções">•••</button>
      </div>
    </aside>
  );
}
