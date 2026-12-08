import type { StaffDashboardStats } from '../types/api';

interface StaffDashboardProps {
  stats: StaffDashboardStats | null;
  loading: boolean;
}

export function StaffDashboard({ stats, loading }: StaffDashboardProps) {
  if (loading && !stats) {
    return (
      <section className="dashboard-panel" aria-label="Панель статистики">
        <p className="dashboard-muted">Загрузка статистики...</p>
      </section>
    );
  }

  if (!stats) {
    return null;
  }

  const maxCategoryCount = Math.max(1, ...stats.byCategory.map((c) => c.count));

  return (
    <section className="dashboard-panel" aria-labelledby="staff-dashboard-heading">
      <h2 id="staff-dashboard-heading" className="dashboard-title">
        Панель муниципальной службы
      </h2>

      <div className="dashboard-kpis">
        <div className="kpi-card">
          <span className="kpi-label">Все заявки</span>
          <strong className="kpi-value">{stats.totalRequests}</strong>
        </div>
        <div className="kpi-card kpi-card--new">
          <span className="kpi-label">Новые</span>
          <strong className="kpi-value">{stats.newCount}</strong>
        </div>
        <div className="kpi-card kpi-card--progress">
          <span className="kpi-label">В обработке</span>
          <strong className="kpi-value">{stats.inProcessingCount}</strong>
          <span className="kpi-sub">
            Принято: {stats.acceptedCount} · В работе: {stats.inProgressCount}
          </span>
        </div>
        <div className="kpi-card kpi-card--resolved">
          <span className="kpi-label">Решённые</span>
          <strong className="kpi-value">{stats.resolvedCount}</strong>
          {stats.rejectedCount > 0 && (
            <span className="kpi-sub">Отклонено: {stats.rejectedCount}</span>
          )}
        </div>
      </div>

      <div className="dashboard-categories">
        <h3 className="dashboard-subtitle">Заявки по категориям</h3>
        <ul className="category-bars">
          {stats.byCategory.map((cat) => {
            const widthPercent = Math.round((cat.count / maxCategoryCount) * 100);
            return (
              <li key={cat.categoryId} className="category-bar-row">
                <div className="category-bar-header">
                  <span>{cat.categoryName}</span>
                  <strong>{cat.count}</strong>
                </div>
                <div className="category-bar-track" aria-hidden="true">
                  <div className="category-bar-fill" style={{ width: `${widthPercent}%` }} />
                </div>
              </li>
            );
          })}
        </ul>
      </div>
    </section>
  );
}
