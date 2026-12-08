import { useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { ApiError, apiClient } from '../api/client';
import { AlertMessage } from '../components/AlertMessage';
import { Pagination } from '../components/Pagination';
import { PriorityBadge } from '../components/PriorityBadge';
import { RequestFilters } from '../components/RequestFilters';
import type { FilterValues } from '../components/RequestFilters';
import { StaffDashboard } from '../components/StaffDashboard';
import { StatusBadge } from '../components/StatusBadge';
import { useAuth } from '../context/AuthContext';
import type { CatalogItem, PageResponse, ServiceRequestItem, StaffDashboardStats } from '../types/api';

const INITIAL_FILTERS: FilterValues = {
  search: '',
  status: '',
  priority: '',
  districtId: '',
  categoryId: '',
  sort: 'createdAt,desc',
};

export function StaffQueuePage() {
  const { token } = useAuth();
  const [categories, setCategories] = useState<CatalogItem[]>([]);
  const [districts, setDistricts] = useState<CatalogItem[]>([]);
  const [draftFilters, setDraftFilters] = useState<FilterValues>(INITIAL_FILTERS);
  const [appliedFilters, setAppliedFilters] = useState<FilterValues>(INITIAL_FILTERS);
  const [page, setPage] = useState(0);
  const [data, setData] = useState<PageResponse<ServiceRequestItem> | null>(null);
  const [stats, setStats] = useState<StaffDashboardStats | null>(null);
  const [statsLoading, setStatsLoading] = useState(true);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [feedback, setFeedback] = useState<string | null>(null);
  const [claimingId, setClaimingId] = useState<number | null>(null);
  const [exporting, setExporting] = useState(false);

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
        // Handled with main request error state.
      });
    return () => {
      cancelled = true;
    };
  }, [token]);

  const loadStats = useCallback(async () => {
    if (!token) {
      return;
    }
    setStatsLoading(true);
    try {
      const response = await apiClient.getStaffStats(token);
      setStats(response);
    } catch {
      // Non-fatal; main list error will surface if backend is down.
    } finally {
      setStatsLoading(false);
    }
  }, [token]);

  const loadQueue = useCallback(async () => {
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
      setError(err instanceof ApiError ? err.message : 'Не удалось загрузить очередь заявок.');
    } finally {
      setLoading(false);
    }
  }, [token, page, appliedFilters]);

  useEffect(() => {
    void loadStats();
  }, [loadStats]);

  useEffect(() => {
    void loadQueue();
  }, [loadQueue]);

  const handleClaim = async (requestId: number) => {
    if (!token) {
      return;
    }
    setClaimingId(requestId);
    setError(null);
    setFeedback(null);
    try {
      await apiClient.assignRequest(token, requestId);
      setFeedback(`Заявка #${requestId} назначена на вас.`);
      await Promise.all([loadQueue(), loadStats()]);
    } catch (err) {
      setError(err instanceof ApiError ? err.message : 'Не удалось взять заявку в работу.');
    } finally {
      setClaimingId(null);
    }
  };

  const handleExportCsv = async () => {
    if (!token) {
      return;
    }
    setExporting(true);
    setError(null);
    try {
      const blob = await apiClient.exportRequestsCsv(token, {
        sort: appliedFilters.sort,
        status: appliedFilters.status,
        priority: appliedFilters.priority,
        districtId: appliedFilters.districtId,
        categoryId: appliedFilters.categoryId,
        search: appliedFilters.search,
      });
      const url = URL.createObjectURL(blob);
      const anchor = document.createElement('a');
      anchor.href = url;
      anchor.download = 'cityfix-requests.csv';
      document.body.appendChild(anchor);
      anchor.click();
      anchor.remove();
      URL.revokeObjectURL(url);
      setFeedback('CSV-файл с отфильтрованными заявками выгружен.');
    } catch (err) {
      setError(err instanceof ApiError ? err.message : 'Не удалось экспортировать CSV.');
    } finally {
      setExporting(false);
    }
  };

  return (
    <section aria-labelledby="staff-queue-heading">
      <div className="page-header">
        <h1 id="staff-queue-heading">Очередь обращений (сотрудник)</h1>
        <button
          type="button"
          className="btn btn--secondary"
          disabled={exporting}
          onClick={() => void handleExportCsv()}
        >
          {exporting ? 'Экспорт...' : 'Экспорт в CSV'}
        </button>
      </div>

      <StaffDashboard stats={stats} loading={statsLoading} />

      <RequestFilters
        values={draftFilters}
        categories={categories}
        districts={districts}
        onChange={setDraftFilters}
        onSubmit={() => {
          setPage(0);
          setAppliedFilters(draftFilters);
        }}
        onReset={() => {
          setPage(0);
          setDraftFilters(INITIAL_FILTERS);
          setAppliedFilters(INITIAL_FILTERS);
        }}
      />

      {error && <AlertMessage variant="error" message={error} />}
      {feedback && <AlertMessage variant="success" message={feedback} />}

      {loading && (
        <div className="state-box" role="status" aria-live="polite">
          Загрузка очереди обращений...
        </div>
      )}

      {!loading && !error && data && data.items.length === 0 && (
        <div className="state-box">По заданным фильтрам обращений не найдено.</div>
      )}

      {!loading && !error && data && data.items.length > 0 && (
        <>
          <div className="table-wrapper" tabIndex={0} role="region" aria-labelledby="staff-table-caption">
            <table className="requests-table requests-table--staff">
              <caption id="staff-table-caption">Очередь городских обращений</caption>
              <thead>
                <tr>
                  <th scope="col">Заголовок</th>
                  <th scope="col">Статус</th>
                  <th scope="col">Приоритет</th>
                  <th scope="col">Район</th>
                  <th scope="col">Категория</th>
                  <th scope="col">Исполнитель</th>
                  <th scope="col">Действия</th>
                </tr>
              </thead>
              <tbody>
                {data.items.map((item) => (
                  <tr key={item.id}>
                    <th scope="row">
                      <Link to={`/requests/${item.id}`}>
                        #{item.id} {item.title}
                      </Link>
                    </th>
                    <td>
                      <StatusBadge status={item.status} />
                    </td>
                    <td>
                      <PriorityBadge priority={item.priority} />
                    </td>
                    <td>{item.districtName}</td>
                    <td>{item.categoryName}</td>
                    <td>{item.employee ? item.employee.name : 'Свободна'}</td>
                    <td>
                      <div className="table-actions">
                        {item.status === 'NEW' && item.employee === null && (
                          <button
                            type="button"
                            className="btn btn--primary btn--small"
                            disabled={claimingId === item.id}
                            onClick={() => void handleClaim(item.id)}
                          >
                            {claimingId === item.id ? 'Назначение...' : 'Взять в работу'}
                          </button>
                        )}
                        <Link to={`/requests/${item.id}`} className="btn btn--secondary btn--small">
                          Карточка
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
