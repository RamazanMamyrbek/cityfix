import { useCallback, useEffect, useState } from 'react';
import type { FormEvent } from 'react';
import { Link, useLocation, useNavigate, useParams } from 'react-router-dom';
import { ApiError, apiClient } from '../api/client';
import { AlertMessage } from '../components/AlertMessage';
import { PriorityBadge } from '../components/PriorityBadge';
import { StatusBadge } from '../components/StatusBadge';
import { useAuth } from '../context/AuthContext';
import type {
  CatalogItem,
  RequestPriority,
  RequestStatus,
  ServiceRequestItem,
  StatusHistoryItem,
} from '../types/api';

function getAllowedNextStatuses(status: RequestStatus): RequestStatus[] {
  if (status === 'ACCEPTED') {
    return ['IN_PROGRESS', 'REJECTED'];
  }
  if (status === 'IN_PROGRESS') {
    return ['RESOLVED', 'REJECTED'];
  }
  return [];
}

const HISTORY_STEP_TITLES: Record<RequestStatus, string> = {
  NEW: 'Заявка создана',
  ACCEPTED: 'Принята сотрудником',
  IN_PROGRESS: 'В работе',
  RESOLVED: 'Решена',
  REJECTED: 'Отклонена',
};

export function RequestDetailPage() {
  const { id } = useParams<{ id: string }>();
  const requestId = Number(id);
  const { token, user } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();
  const initialUploadWarning = (location.state as { uploadWarning?: string } | null)?.uploadWarning ?? null;

  const [item, setItem] = useState<ServiceRequestItem | null>(null);
  const [history, setHistory] = useState<StatusHistoryItem[]>([]);
  const [categories, setCategories] = useState<CatalogItem[]>([]);
  const [districts, setDistricts] = useState<CatalogItem[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [warning, setWarning] = useState<string | null>(initialUploadWarning);
  const [success, setSuccess] = useState<string | null>(null);
  const [attachmentUrl, setAttachmentUrl] = useState<string | null>(null);
  const [attachmentLoading, setAttachmentLoading] = useState(false);
  const [uploadFile, setUploadFile] = useState<File | null>(null);

  const [editing, setEditing] = useState(false);
  const [title, setTitle] = useState('');
  const [description, setDescription] = useState('');
  const [address, setAddress] = useState('');
  const [categoryId, setCategoryId] = useState('');
  const [districtId, setDistrictId] = useState('');
  const [busy, setBusy] = useState(false);

  const [nextStatus, setNextStatus] = useState<RequestStatus | ''>('');
  const [resolutionNote, setResolutionNote] = useState('');
  const [selectedPriority, setSelectedPriority] = useState<RequestPriority>('MEDIUM');

  const loadHistory = useCallback(async () => {
    if (!token || Number.isNaN(requestId)) {
      return;
    }
    try {
      const entries = await apiClient.getRequestHistory(token, requestId);
      setHistory(entries);
    } catch {
      // Handled by main detail load if unauthorized/missing.
    }
  }, [token, requestId]);

  const loadDetail = useCallback(async () => {
    if (!token || Number.isNaN(requestId)) {
      return;
    }
    setLoading(true);
    setError(null);
    try {
      const [detail, historyEntries, cats, dists] = await Promise.all([
        apiClient.getRequest(token, requestId),
        apiClient.getRequestHistory(token, requestId),
        apiClient.getCategories(token),
        apiClient.getDistricts(token),
      ]);
      setItem(detail);
      setHistory(historyEntries);
      setCategories(cats);
      setDistricts(dists);
      setTitle(detail.title);
      setDescription(detail.description);
      setAddress(detail.address);
      setCategoryId(String(detail.categoryId));
      setDistrictId(String(detail.districtId));
      setSelectedPriority(detail.priority);
      const allowed = getAllowedNextStatuses(detail.status);
      setNextStatus(allowed[0] ?? '');
      setResolutionNote(detail.resolutionNote ?? '');
    } catch (err) {
      setError(err instanceof ApiError ? err.message : 'Не удалось загрузить обращение.');
    } finally {
      setLoading(false);
    }
  }, [token, requestId]);

  useEffect(() => {
    void loadDetail();
  }, [loadDetail]);

  useEffect(() => {
    if (!token || !item || !item.hasAttachment) {
      setAttachmentUrl(null);
      return;
    }
    let cancelled = false;
    let createdUrl: string | null = null;
    setAttachmentLoading(true);
    apiClient
      .fetchAttachmentBlob(token, item.id)
      .then((blob) => {
        if (!cancelled) {
          createdUrl = URL.createObjectURL(blob);
          setAttachmentUrl(createdUrl);
        }
      })
      .catch(() => {
        if (!cancelled) {
          setWarning('Не удалось загрузить прикреплённое фото.');
        }
      })
      .finally(() => {
        if (!cancelled) {
          setAttachmentLoading(false);
        }
      });
    return () => {
      cancelled = true;
      if (createdUrl) {
        URL.revokeObjectURL(createdUrl);
      }
    };
  }, [token, item]);

  const handleUploadAttachment = async (event: FormEvent) => {
    event.preventDefault();
    if (!token || !item || !uploadFile) {
      return;
    }
    setBusy(true);
    setError(null);
    setWarning(null);
    setSuccess(null);
    try {
      await apiClient.uploadAttachment(token, item.id, uploadFile);
      setUploadFile(null);
      setItem({ ...item, hasAttachment: true });
      setSuccess('Фотография прикреплена к обращению.');
    } catch (err) {
      setError(err instanceof ApiError ? err.message : 'Не удалось загрузить фотографию.');
    } finally {
      setBusy(false);
    }
  };

  const canCitizenModify = Boolean(
    item &&
      user?.role === 'CITIZEN' &&
      item.citizen.id === user.id &&
      item.status === 'NEW' &&
      item.employee === null,
  );

  const canEmployeeClaim = Boolean(
    item && user?.role === 'EMPLOYEE' && item.status === 'NEW' && item.employee === null,
  );

  const canEmployeeUpdateStatus = Boolean(
    item &&
      user?.role === 'EMPLOYEE' &&
      item.employee?.id === user.id &&
      getAllowedNextStatuses(item.status).length > 0,
  );

  const canEmployeeChangePriority = Boolean(
    item &&
      user?.role === 'EMPLOYEE' &&
      item.status !== 'RESOLVED' &&
      item.status !== 'REJECTED',
  );

  const handleSaveEdit = async (event: FormEvent) => {
    event.preventDefault();
    if (!token || !item) {
      return;
    }
    setBusy(true);
    setError(null);
    setSuccess(null);
    try {
      const updated = await apiClient.updateRequest(token, item.id, {
        title: title.trim(),
        description: description.trim(),
        address: address.trim(),
        categoryId: Number(categoryId),
        districtId: Number(districtId),
      });
      setItem(updated);
      setEditing(false);
      setSuccess('Обращение обновлено.');
    } catch (err) {
      setError(err instanceof ApiError ? err.message : 'Не удалось обновить обращение.');
    } finally {
      setBusy(false);
    }
  };

  const handleDelete = async () => {
    if (!token || !item) {
      return;
    }
    setBusy(true);
    setError(null);
    try {
      await apiClient.deleteRequest(token, item.id);
      navigate('/requests', { replace: true });
    } catch (err) {
      setError(err instanceof ApiError ? err.message : 'Не удалось удалить обращение.');
      setBusy(false);
    }
  };

  const handleClaim = async () => {
    if (!token || !item) {
      return;
    }
    setBusy(true);
    setError(null);
    setSuccess(null);
    try {
      const updated = await apiClient.assignRequest(token, item.id);
      setItem(updated);
      setNextStatus(getAllowedNextStatuses(updated.status)[0] ?? '');
      await loadHistory();
      setSuccess('Заявка принята в работу.');
    } catch (err) {
      setError(err instanceof ApiError ? err.message : 'Не удалось взять заявку.');
    } finally {
      setBusy(false);
    }
  };

  const handleStatusUpdate = async (event: FormEvent) => {
    event.preventDefault();
    if (!token || !item || !nextStatus) {
      return;
    }
    if (nextStatus === 'REJECTED' && !resolutionNote.trim()) {
      setError('При отклонении заявки необходимо указать пояснение.');
      return;
    }
    setBusy(true);
    setError(null);
    setSuccess(null);
    try {
      const updated = await apiClient.updateRequestStatus(token, item.id, {
        status: nextStatus,
        resolutionNote: resolutionNote.trim() || undefined,
      });
      setItem(updated);
      setNextStatus(getAllowedNextStatuses(updated.status)[0] ?? '');
      await loadHistory();
      setSuccess('Статус обращения обновлён.');
    } catch (err) {
      setError(err instanceof ApiError ? err.message : 'Не удалось обновить статус.');
    } finally {
      setBusy(false);
    }
  };

  const handlePriorityUpdate = async (event: FormEvent) => {
    event.preventDefault();
    if (!token || !item) {
      return;
    }
    setBusy(true);
    setError(null);
    setSuccess(null);
    try {
      const updated = await apiClient.updateRequestPriority(token, item.id, selectedPriority);
      setItem(updated);
      setSuccess('Приоритет заявки обновлён.');
    } catch (err) {
      setError(err instanceof ApiError ? err.message : 'Не удалось обновить приоритет.');
    } finally {
      setBusy(false);
    }
  };

  const backPath = user?.role === 'EMPLOYEE' ? '/staff' : '/requests';

  if (loading) {
    return (
      <div className="state-box" role="status" aria-live="polite">
        Загрузка карточки обращения...
      </div>
    );
  }

  if (!item) {
    return (
      <section className="card">
        {error && <AlertMessage variant="error" message={error} />}
        <Link to={backPath} className="btn btn--secondary">
          Вернуться к списку
        </Link>
      </section>
    );
  }

  const allowedStatuses = getAllowedNextStatuses(item.status);

  return (
    <section className="card" aria-labelledby="request-detail-heading">
      <div className="page-header">
        <div>
          <h1 id="request-detail-heading">
            Обращение #{item.id}: {item.title}
          </h1>
          <div className="badge-row">
            <StatusBadge status={item.status} />
            <PriorityBadge priority={item.priority} />
          </div>
        </div>
        <Link to={backPath} className="btn btn--secondary btn--small">
          Назад к списку
        </Link>
      </div>

      {error && <AlertMessage variant="error" message={error} />}
      {warning && <AlertMessage variant="warning" message={warning} />}
      {success && <AlertMessage variant="success" message={success} />}

      {!editing ? (
        <>
          <p>{item.description}</p>

          <dl className="details-grid">
            <div>
              <dt>Адрес</dt>
              <dd>{item.address}</dd>
            </div>
            <div>
              <dt>Категория</dt>
              <dd>{item.categoryName}</dd>
            </div>
            <div>
              <dt>Район</dt>
              <dd>{item.districtName}</dd>
            </div>
            <div>
              <dt>Приоритет</dt>
              <dd>
                <PriorityBadge priority={item.priority} />
              </dd>
            </div>
            <div>
              <dt>Заявитель</dt>
              <dd>{item.citizen.name}</dd>
            </div>
            <div>
              <dt>Исполнитель</dt>
              <dd>{item.employee ? item.employee.name : 'Не назначен'}</dd>
            </div>
            <div>
              <dt>Создано</dt>
              <dd>{new Date(item.createdAt).toLocaleString('ru-RU')}</dd>
            </div>
            <div>
              <dt>Обновлено</dt>
              <dd>{new Date(item.updatedAt).toLocaleString('ru-RU')}</dd>
            </div>
            {item.resolutionNote && (
              <div>
                <dt>Пояснение по решению</dt>
                <dd>{item.resolutionNote}</dd>
              </div>
            )}
          </dl>

          {item.hasAttachment && (
            <div className="attachment-preview">
              <h2>Прикреплённая фотография</h2>
              {attachmentLoading && <p>Загрузка изображения...</p>}
              {!attachmentLoading && attachmentUrl && (
                <img src={attachmentUrl} alt={`Фото к обращению #${item.id}`} loading="lazy" />
              )}
            </div>
          )}

          {canCitizenModify && !item.hasAttachment && (
            <form onSubmit={handleUploadAttachment} className="attachment-preview">
              <h2>Прикрепить фотографию</h2>
              <div className="form-field">
                <label htmlFor="detail-photo">Файл JPEG или PNG (до 5 МБ)</label>
                <input
                  id="detail-photo"
                  name="photo"
                  type="file"
                  accept="image/jpeg,image/png"
                  required
                  onChange={(e) => setUploadFile(e.target.files?.[0] ?? null)}
                />
              </div>
              <button type="submit" className="btn btn--secondary" disabled={busy || !uploadFile}>
                {busy ? 'Загрузка...' : 'Загрузить фото'}
              </button>
            </form>
          )}

          {canCitizenModify && (
            <div className="action-row">
              <button type="button" className="btn btn--primary" onClick={() => setEditing(true)} disabled={busy}>
                Редактировать
              </button>
              <button type="button" className="btn btn--danger" onClick={handleDelete} disabled={busy}>
                Удалить обращение
              </button>
            </div>
          )}

          {canEmployeeChangePriority && (
            <form onSubmit={handlePriorityUpdate} className="inline-control-section">
              <h2>Приоритет заявки</h2>
              <div className="inline-control-row">
                <div className="form-field">
                  <label htmlFor="priority-select">Уровень срочности</label>
                  <select
                    id="priority-select"
                    name="priority"
                    value={selectedPriority}
                    onChange={(e) => setSelectedPriority(e.target.value as RequestPriority)}
                  >
                    <option value="LOW">Низкий (LOW)</option>
                    <option value="MEDIUM">Средний (MEDIUM)</option>
                    <option value="HIGH">Высокий (HIGH)</option>
                    <option value="CRITICAL">Критический (CRITICAL)</option>
                  </select>
                </div>
                <button
                  type="submit"
                  className="btn btn--secondary"
                  disabled={busy || selectedPriority === item.priority}
                >
                  Сохранить приоритет
                </button>
              </div>
            </form>
          )}

          {canEmployeeClaim && (
            <div className="action-row">
              <button type="button" className="btn btn--primary" onClick={handleClaim} disabled={busy}>
                {busy ? 'Назначение...' : 'Взять в работу'}
              </button>
            </div>
          )}

          {canEmployeeUpdateStatus && (
            <form onSubmit={handleStatusUpdate} className="inline-control-section">
              <h2>Изменить статус</h2>
              <div className="form-field">
                <label htmlFor="status-select">Следующий статус</label>
                <select
                  id="status-select"
                  name="status"
                  value={nextStatus}
                  onChange={(e) => setNextStatus(e.target.value as RequestStatus)}
                >
                  {allowedStatuses.map((s) => (
                    <option key={s} value={s}>
                      {s}
                    </option>
                  ))}
                </select>
              </div>

              <div className="form-field">
                <label htmlFor="resolution-note">
                  Пояснение {nextStatus === 'REJECTED' ? '(обязательно для отказа)' : '(необязательно)'}
                </label>
                <textarea
                  id="resolution-note"
                  name="resolutionNote"
                  value={resolutionNote}
                  onChange={(e) => setResolutionNote(e.target.value)}
                  maxLength={1000}
                  required={nextStatus === 'REJECTED'}
                />
              </div>

              <button type="submit" className="btn btn--primary" disabled={busy}>
                {busy ? 'Сохранение...' : 'Обновить статус'}
              </button>
            </form>
          )}

          <section className="history-section" aria-labelledby="history-heading">
            <h2 id="history-heading">История изменения статусов</h2>
            {history.length === 0 ? (
              <p className="field-hint">Записей истории пока нет.</p>
            ) : (
              <ol className="timeline">
                {history.map((entry, idx) => (
                  <li key={entry.id} className="timeline-item">
                    <span className="timeline-marker" aria-hidden="true">
                      {idx + 1}
                    </span>
                    <div className="timeline-body">
                      <div className="timeline-header">
                        <strong>{HISTORY_STEP_TITLES[entry.newStatus]}</strong>
                        <StatusBadge status={entry.newStatus} />
                      </div>
                      <div className="timeline-meta">
                        {new Date(entry.createdAt).toLocaleString('ru-RU')} · {entry.changedBy.name} (
                        {entry.changedByRole === 'EMPLOYEE' ? 'Муниципальная служба' : 'Житель'})
                      </div>
                      {entry.comment && <p className="timeline-comment">{entry.comment}</p>}
                    </div>
                  </li>
                ))}
              </ol>
            )}
          </section>
        </>
      ) : (
        <form onSubmit={handleSaveEdit}>
          <div className="form-field">
            <label htmlFor="edit-title">Заголовок</label>
            <input
              id="edit-title"
              name="title"
              type="text"
              required
              minLength={5}
              maxLength={120}
              value={title}
              onChange={(e) => setTitle(e.target.value)}
            />
          </div>

          <div className="form-field">
            <label htmlFor="edit-description">Описание</label>
            <textarea
              id="edit-description"
              name="description"
              required
              minLength={10}
              maxLength={2000}
              value={description}
              onChange={(e) => setDescription(e.target.value)}
            />
          </div>

          <div className="form-field">
            <label htmlFor="edit-address">Адрес</label>
            <input
              id="edit-address"
              name="address"
              type="text"
              required
              minLength={5}
              maxLength={200}
              value={address}
              onChange={(e) => setAddress(e.target.value)}
            />
          </div>

          <div className="form-field">
            <label htmlFor="edit-category">Категория</label>
            <select
              id="edit-category"
              name="categoryId"
              value={categoryId}
              onChange={(e) => setCategoryId(e.target.value)}
            >
              {categories.map((c) => (
                <option key={c.id} value={c.id}>
                  {c.name}
                </option>
              ))}
            </select>
          </div>

          <div className="form-field">
            <label htmlFor="edit-district">Район</label>
            <select
              id="edit-district"
              name="districtId"
              value={districtId}
              onChange={(e) => setDistrictId(e.target.value)}
            >
              {districts.map((d) => (
                <option key={d.id} value={d.id}>
                  {d.name}
                </option>
              ))}
            </select>
          </div>

          <div className="action-row">
            <button type="submit" className="btn btn--primary" disabled={busy}>
              Сохранить изменения
            </button>
            <button type="button" className="btn btn--secondary" onClick={() => setEditing(false)}>
              Отмена
            </button>
          </div>
        </form>
      )}
    </section>
  );
}
