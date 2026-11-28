import Header from './Header';
import Sidebar from './Sidebar';
import MetricCard from './MetricCard';
import RecommendedJobs from './RecommendedJobs';
import RecentActivity from './RecentActivity';
import useDashboardData from '../../hooks/useDashboardData';
import type { DashboardMetric, MetricAccent } from '../../types/dashboard.types';

function createMetric(
  title: string,
  value: number,
  trend: string,
  accent: MetricAccent,
  loading: boolean,
  error: string | null,
  unavailable: string | null = null,
): DashboardMetric {
  if (loading) {
    return { title, value: '—', trend: 'Carregando…', accent };
  }
  if (error) {
    return { title, value: '—', trend: 'Erro ao carregar', accent };
  }
  if (unavailable) {
    return { title, value: '—', trend: unavailable, accent };
  }
  return { title, value: String(value), trend, accent };
}

export default function Dashboard() {
  const data = useDashboardData();
  const completedMatches = data.matches.filter((match) => match.status === 'COMPLETED');
  const highCompatibilityMatches = completedMatches.filter((match) => {
    if (match.compatibilityScore == null) {
      return false;
    }
    const score = Number(match.compatibilityScore);
    return Number.isFinite(score) && score > 85;
  });
  const dashboardNotice = data.userIdMessage || data.userError || data.resumesError;

  const metrics = [
    createMetric(
      'Vagas encontradas',
      data.jobs.length,
      'Lista não paginada',
      'blue',
      data.jobsLoading,
      data.jobsError,
    ),
    createMetric(
      'Currículos cadastrados',
      data.resumes.length,
      'Currículos do usuário',
      'violet',
      data.resumesLoading,
      data.resumesError,
      data.hasValidUserId ? null : 'Configure VITE_DEV_USER_ID',
    ),
    createMetric(
      'Análises realizadas',
      completedMatches.length,
      'Status COMPLETED',
      'green',
      data.matchesLoading,
      data.matchesError,
      data.hasValidUserId ? null : 'Configure VITE_DEV_USER_ID',
    ),
    createMetric(
      'Alta compatibilidade',
      highCompatibilityMatches.length,
      'Score acima de 85%',
      'violet',
      data.matchesLoading,
      data.matchesError,
      data.hasValidUserId ? null : 'Configure VITE_DEV_USER_ID',
    ),
  ];

  return (
    <div className="dashboard-shell">
      <Sidebar user={data.user} userLoading={data.userLoading} />
      <main className="dashboard-main">
        <Header user={data.user} />
        <div className="dashboard-content">
          {dashboardNotice && (
            <p
              role="status"
              style={{
                margin: '0 0 16px',
                padding: '12px 16px',
                borderRadius: '10px',
                background: 'white',
                color: 'var(--muted)',
                fontSize: '12px',
              }}
            >
              {dashboardNotice}
            </p>
          )}
          <section className="metrics-grid" aria-label="Indicadores">
            {metrics.map((metric) => <MetricCard {...metric} key={metric.title} />)}
          </section>
          <RecommendedJobs jobs={data.jobs} loading={data.jobsLoading} error={data.jobsError} />
          <RecentActivity
            matches={data.matches}
            resumes={data.resumes}
            jobs={data.jobs}
            loading={data.matchesLoading}
            error={data.matchesError}
            userIdMessage={data.userIdMessage}
          />
        </div>
      </main>
    </div>
  );
}
