import type { MetricCardProps } from '../../types/dashboard.types';

export default function MetricCard({ title, value, trend, accent }: MetricCardProps) {
  return (
    <article className="metric-card">
      <div className={`metric-icon ${accent}`}><span /></div>
      <div className="metric-copy">
        <p>{title}</p>
        <div>
          <strong>{value}</strong>
          <span className={`metric-trend ${accent}`} title={trend}>{trend}</span>
        </div>
      </div>
    </article>
  );
}
