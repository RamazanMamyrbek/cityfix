import type { FormEvent } from 'react';
import type { CatalogItem, RequestPriority, RequestStatus } from '../types/api';

export interface FilterValues {
  search: string;
  status: RequestStatus | '';
  priority: RequestPriority | '';
  districtId: number | '';
  categoryId: number | '';
  sort: string;
}

interface RequestFiltersProps {
  values: FilterValues;
  categories: CatalogItem[];
  districts: CatalogItem[];
  onChange: (next: FilterValues) => void;
  onSubmit: () => void;
  onReset: () => void;
}

export function RequestFilters({
  values,
  categories,
  districts,
  onChange,
  onSubmit,
  onReset,
}: RequestFiltersProps) {
  const handleSubmit = (event: FormEvent) => {
    event.preventDefault();
    onSubmit();
  };

  return (
    <search aria-label="Поиск и фильтрация обращений">
      <form className="filters-form" onSubmit={handleSubmit}>
        <div className="filters-grid">
          <div className="form-field">
            <label htmlFor="filter-search">Поиск</label>
            <input
              id="filter-search"
              name="search"
              type="search"
              value={values.search}
              onChange={(e) => onChange({ ...values, search: e.target.value })}
              placeholder="Заголовок или описание..."
              autoCorrect="off"
              autoCapitalize="none"
              spellCheck={false}
            />
          </div>

          <div className="form-field">
            <label htmlFor="filter-status">Статус</label>
            <select
              id="filter-status"
              name="status"
              value={values.status}
              onChange={(e) => onChange({ ...values, status: e.target.value as RequestStatus | '' })}
            >
              <option value="">Все статусы</option>
              <option value="NEW">Новая (NEW)</option>
              <option value="ACCEPTED">Принята (ACCEPTED)</option>
              <option value="IN_PROGRESS">В работе (IN_PROGRESS)</option>
              <option value="RESOLVED">Решена (RESOLVED)</option>
              <option value="REJECTED">Отклонена (REJECTED)</option>
            </select>
          </div>

          <div className="form-field">
            <label htmlFor="filter-priority">Приоритет</label>
            <select
              id="filter-priority"
              name="priority"
              value={values.priority}
              onChange={(e) => onChange({ ...values, priority: e.target.value as RequestPriority | '' })}
            >
              <option value="">Все приоритеты</option>
              <option value="CRITICAL">Критический</option>
              <option value="HIGH">Высокий</option>
              <option value="MEDIUM">Средний</option>
              <option value="LOW">Низкий</option>
            </select>
          </div>

          <div className="form-field">
            <label htmlFor="filter-district">Район</label>
            <select
              id="filter-district"
              name="districtId"
              value={values.districtId}
              onChange={(e) =>
                onChange({ ...values, districtId: e.target.value ? Number(e.target.value) : '' })
              }
            >
              <option value="">Все районы</option>
              {districts.map((d) => (
                <option key={d.id} value={d.id}>
                  {d.name}
                </option>
              ))}
            </select>
          </div>

          <div className="form-field">
            <label htmlFor="filter-category">Категория</label>
            <select
              id="filter-category"
              name="categoryId"
              value={values.categoryId}
              onChange={(e) =>
                onChange({ ...values, categoryId: e.target.value ? Number(e.target.value) : '' })
              }
            >
              <option value="">Все категории</option>
              {categories.map((c) => (
                <option key={c.id} value={c.id}>
                  {c.name}
                </option>
              ))}
            </select>
          </div>

          <div className="form-field">
            <label htmlFor="filter-sort">Сортировка</label>
            <select
              id="filter-sort"
              name="sort"
              value={values.sort}
              onChange={(e) => onChange({ ...values, sort: e.target.value })}
            >
              <option value="createdAt,desc">Сначала новые</option>
              <option value="createdAt,asc">Сначала старые</option>
              <option value="priority,desc">Сначала критичные</option>
              <option value="priority,asc">Сначала низкий приоритет</option>
              <option value="status,asc">По статусу</option>
            </select>
          </div>
        </div>

        <div className="filters-actions">
          <button type="submit" className="btn btn--primary">
            Применить фильтры
          </button>
          <button type="button" className="btn btn--secondary" onClick={onReset}>
            Сбросить
          </button>
        </div>
      </form>
    </search>
  );
}
