import type { RequestStatus } from '../types/api';

const STATUS_LABELS: Record<RequestStatus, string> = {
  NEW: 'Новая',
  ACCEPTED: 'Принята',
  IN_PROGRESS: 'В работе',
  RESOLVED: 'Решена',
  REJECTED: 'Отклонена',
};

export function StatusBadge({ status }: { status: RequestStatus }) {
  return (
    <span className={`status-badge status-badge--${status.toLowerCase()}`}>
      {STATUS_LABELS[status]}
    </span>
  );
}
