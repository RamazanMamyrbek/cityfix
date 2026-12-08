import type { RequestPriority } from '../types/api';

const PRIORITY_LABELS: Record<RequestPriority, string> = {
  LOW: 'Низкий',
  MEDIUM: 'Средний',
  HIGH: 'Высокий',
  CRITICAL: 'Критический',
};

export function PriorityBadge({ priority }: { priority: RequestPriority }) {
  return (
    <span className={`priority-badge priority-badge--${priority.toLowerCase()}`}>
      {PRIORITY_LABELS[priority]}
    </span>
  );
}
