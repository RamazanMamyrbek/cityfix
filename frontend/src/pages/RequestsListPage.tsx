import { useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { ApiError, apiClient } from '../api/client';
import { AlertMessage } from '../components/AlertMessage';
import { Pagination } from '../components/Pagination';
import { PriorityBadge } from '../components/PriorityBadge';
import { RequestFilters } from '../components/RequestFilters';
import type { FilterValues } from '../components/RequestFilters';
import { StatusBadge } from '../components/StatusBadge';
import { useAuth } from '../context/AuthContext';
import type { CatalogItem, PageResponse, ServiceRequestItem } from '../types/api';

const INITIAL_FILTERS: FilterValues = {
  search: '',
  status: '',
  priority: '',
  districtId: '',
  categoryId: '',
  sort: 'createdAt,desc',
};

export function RequestsListPage() {
  const { token } = useAuth();
  const [categories, setCategories] = useState<CatalogItem[]>([]);
  const [districts, setDistricts] = useState<CatalogItem[]>([]);
  const [draftFilters, setDraftFilters] = useState<FilterValues>(INITIAL_FILTERS);
  const [appliedFilters, setAppliedFilters] = useState<FilterValues>(INITIAL_FILTERS);
  const [page, setPage] = useState(0);
  const [data, setData] = useState<PageResponse<ServiceRequestItem> | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    if (!token) {
      return;
    }
    let cancelled = false;
    Promise.all([apiClient.getCategories(token), apiClient.getDistricts(token)])
      .then(([cats, dists]) => {
        if (!cancelled) {
          setCategories(cats);
          setDistricts(dists);
        }
      })
      .catch(() => {
        // Catalog errors will be surfaced if main request fails.
      });
    return () => {
      cancelled = true;
    };
  }, [token]);

  const loadRequests = useCallback(async () => {
    if (!token) {
      return;
    }
    setLoading(true);
    setError(null);
    try {
      const response = await apiClient.listRequests(token, {
        page,
        size: 10,
        sort: appliedFilters.sort,
        status: appliedFilters.status,
        priority: appliedFilters.priority,
        districtId: appliedFilters.districtId,
        categoryId: appliedFilters.categoryId,
        search: appliedFilters.search,
      });
      setData(response);
    } catch (err) {
      setError(err instanceof ApiError ? err.message : 'Не удалось загрузить обращения.');
    } finally {
      setLoading(false);
    }
  }, [token, page, appliedFilters]);

  useEffect(() => {
    void loadRequests();
  }, [loadRequests]);

  const handleApplyFilters = () => {
    setPage(0);
    setAppliedFilters(draftFilters);
  };

  const handleResetFilters = () => {
    setPage(0);
    setDraftFilters(INITIAL_FILTERS);
    setAppliedFilters(INITIAL_FILTERS);
  };

  return (
    <section aria-labelledby="citizen-requests-heading">
      <div className="page-header">
        <h1 id="citizen-requests-heading">Мои обращения</h1>
        <Link to="/requests/new" className="btn btn--primary">
          Создать обращение
        </Link>
      </div>

      <RequestFilters
        values={draftFilters}
        categories={categories}
        districts={districts}
        onChange={setDraftFilters}
        onSubmit={handleApplyFilters}
        onReset={handleResetFilters}
      />

      {error && <AlertMessage variant="error" message={error} />}

      {loading && (
        <div className="state-box" role="status" aria-live="polite">
          Загрузка обращений...
        </div>
      )}

      {!loading && !error && data && data.items.length === 0 && (
        <div className="state-box">
          <p>Обращения не найдены.</p>
          <Link to="/requests/new" className="btn btn--primary">
            Отправить первое обращение
          </Link>
        </div>
      )}

      {!loading && !error && data && data.items.length > 0 && (
        <>
          <div className="table-wrapper" tabIndex={0} role="region" aria-labelledby="citizen-table-caption">
            <table className="requests-table">
              <caption id="citizen-table-caption">Список ваших городских обращений</caption>
              <thead>
                <tr>
                  <th scope="col">Заголовок</th>
                  <th scope="col">Статус</th>
                  <th scope="col">Приоритет</th>
                  <th scope="col">Район</th>
                  <th scope="col">Категория</th>
                  <th scope="col">Создано</th>
                  <th scope="col">Действия</th>
                </tr>
              </thead>
              <tbody>
                {data.items.map((item) => (
                  <tr key={item.id}>
                    <th scope="row">
                      <Link to={`/requests/${item.id}`}>{item.title}</Link>
                    </th>
                    <td>
                      <StatusBadge status={item.status} />
                    </td>
                    <td>
                      <PriorityBadge priority={item.priority} />
                    </td>
                    <td>{item.districtName}</td>
                    <td>{item.categoryName}</td>
                    <td>{new Date(item.createdAt).toLocaleString('ru-RU')}</td>
                    <td>
                      <div className="table-actions">
                        <Link to={`/requests/${item.id}`} className="btn btn--secondary btn--small">
                          Открыть
                        </Link>
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>

          <Pagination
            page={data.page}
            totalPages={data.totalPages}
            totalElements={data.totalElements}
            onPageChange={setPage}
          />
        </>
      )}
    </section>
  );
}
