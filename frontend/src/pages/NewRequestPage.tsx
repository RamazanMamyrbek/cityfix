import { useEffect, useRef, useState } from 'react';
import type { FormEvent } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { ApiError, apiClient } from '../api/client';
import { AlertMessage } from '../components/AlertMessage';
import { useAuth } from '../context/AuthContext';
import type { CatalogItem } from '../types/api';

export function NewRequestPage() {
  const { token } = useAuth();
  const navigate = useNavigate();

  const [categories, setCategories] = useState<CatalogItem[]>([]);
  const [districts, setDistricts] = useState<CatalogItem[]>([]);
  const [catalogLoading, setCatalogLoading] = useState(true);

  const [title, setTitle] = useState('');
  const [description, setDescription] = useState('');
  const [address, setAddress] = useState('');
  const [categoryId, setCategoryId] = useState('');
  const [districtId, setDistrictId] = useState('');
  const [photoFile, setPhotoFile] = useState<File | null>(null);

  const [error, setError] = useState<string | null>(null);
  const [fieldErrors, setFieldErrors] = useState<Record<string, string>>({});
  const [submitting, setSubmitting] = useState(false);

  const titleRef = useRef<HTMLInputElement>(null);

  useEffect(() => {
    if (!token) {
      return;
    }
    let cancelled = false;
    setCatalogLoading(true);
    Promise.all([apiClient.getCategories(token), apiClient.getDistricts(token)])
      .then(([cats, dists]) => {
        if (!cancelled) {
          setCategories(cats);
          setDistricts(dists);
        }
      })
      .catch((err) => {
        if (!cancelled) {
          setError(err instanceof ApiError ? err.message : 'Не удалось загрузить справочники.');
        }
      })
      .finally(() => {
        if (!cancelled) {
          setCatalogLoading(false);
        }
      });
    return () => {
      cancelled = true;
    };
  }, [token]);

  const handleSubmit = async (event: FormEvent) => {
    event.preventDefault();
    if (!token) {
      return;
    }
    setError(null);
    setFieldErrors({});

    const nextErrors: Record<string, string> = {};
    if (title.trim().length < 5 || title.trim().length > 120) {
      nextErrors.title = 'Заголовок должен содержать от 5 до 120 символов';
    }
    if (description.trim().length < 10 || description.trim().length > 2000) {
      nextErrors.description = 'Описание должно содержать от 10 до 2000 символов';
    }
    if (address.trim().length < 5 || address.trim().length > 200) {
      nextErrors.address = 'Адрес должен содержать от 5 до 200 символов';
    }
    if (!categoryId) {
      nextErrors.categoryId = 'Выберите категорию';
    }
    if (!districtId) {
      nextErrors.districtId = 'Выберите район';
    }

    if (Object.keys(nextErrors).length > 0) {
      setFieldErrors(nextErrors);
      titleRef.current?.focus();
      return;
    }

    setSubmitting(true);
    try {
      const created = await apiClient.createRequest(token, {
        title: title.trim(),
        description: description.trim(),
        address: address.trim(),
        categoryId: Number(categoryId),
        districtId: Number(districtId),
      });

      if (photoFile) {
        try {
          await apiClient.uploadAttachment(token, created.id, photoFile);
        } catch (uploadErr) {
          const uploadMsg =
            uploadErr instanceof ApiError
              ? uploadErr.message
              : 'Не удалось загрузить фотографию.';
          navigate(`/requests/${created.id}`, {
            replace: true,
            state: {
              uploadWarning: `Обращение #${created.id} создано, но фото не загрузилось: ${uploadMsg} Вы можете загрузить его повторно ниже.`,
            },
          });
          return;
        }
      }

      navigate(`/requests/${created.id}`, { replace: true });
    } catch (err) {
      if (err instanceof ApiError) {
        setError(err.message);
        setFieldErrors(err.fieldErrors);
      } else {
        setError('Не удалось создать обращение.');
      }
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <section className="card" aria-labelledby="new-request-heading">
      <div className="page-header">
        <h1 id="new-request-heading">Новое обращение</h1>
        <Link to="/requests" className="btn btn--secondary btn--small">
          К списку
        </Link>
      </div>

      {error && <AlertMessage variant="error" message={error} />}

      {catalogLoading ? (
        <div className="state-box" role="status" aria-live="polite">
          Загрузка справочников...
        </div>
      ) : (
        <form onSubmit={handleSubmit} noValidate>
          <div className="form-field">
            <label htmlFor="req-title">
              Заголовок <span aria-hidden="true">*</span>
            </label>
            <input
              ref={titleRef}
              id="req-title"
              name="title"
              type="text"
              required
              minLength={5}
              maxLength={120}
              value={title}
              onChange={(e) => setTitle(e.target.value)}
              aria-invalid={fieldErrors.title ? 'true' : 'false'}
              aria-describedby={fieldErrors.title ? 'req-title-error' : 'req-title-hint'}
            />
            <span id="req-title-hint" className="field-hint">
              От 5 до 120 символов.
            </span>
            {fieldErrors.title && (
              <span id="req-title-error" className="field-error">
                {fieldErrors.title}
              </span>
            )}
          </div>

          <div className="form-field">
            <label htmlFor="req-description">
              Описание проблемы <span aria-hidden="true">*</span>
            </label>
            <textarea
              id="req-description"
              name="description"
              required
              minLength={10}
              maxLength={2000}
              value={description}
              onChange={(e) => setDescription(e.target.value)}
              aria-invalid={fieldErrors.description ? 'true' : 'false'}
              aria-describedby={fieldErrors.description ? 'req-desc-error' : 'req-desc-hint'}
            />
            <span id="req-desc-hint" className="field-hint">
              От 10 до 2000 символов.
            </span>
            {fieldErrors.description && (
              <span id="req-desc-error" className="field-error">
                {fieldErrors.description}
              </span>
            )}
          </div>

          <div className="form-field">
            <label htmlFor="req-address">
              Адрес <span aria-hidden="true">*</span>
            </label>
            <input
              id="req-address"
              name="address"
              type="text"
              autoComplete="street-address"
              required
              minLength={5}
              maxLength={200}
              value={address}
              onChange={(e) => setAddress(e.target.value)}
              aria-invalid={fieldErrors.address ? 'true' : 'false'}
              aria-describedby={fieldErrors.address ? 'req-address-error' : 'req-address-hint'}
            />
            <span id="req-address-hint" className="field-hint">
              От 5 до 200 символов (например, ул. Примерная, 12).
            </span>
            {fieldErrors.address && (
              <span id="req-address-error" className="field-error">
                {fieldErrors.address}
              </span>
            )}
          </div>

          <div className="form-field">
            <label htmlFor="req-category">
              Категория <span aria-hidden="true">*</span>
            </label>
            <select
              id="req-category"
              name="categoryId"
              required
              value={categoryId}
              onChange={(e) => setCategoryId(e.target.value)}
              aria-invalid={fieldErrors.categoryId ? 'true' : 'false'}
              aria-describedby={fieldErrors.categoryId ? 'req-category-error' : undefined}
            >
              <option value="">Выберите категорию</option>
              {categories.map((c) => (
                <option key={c.id} value={c.id}>
                  {c.name}
                </option>
              ))}
            </select>
            {fieldErrors.categoryId && (
              <span id="req-category-error" className="field-error">
                {fieldErrors.categoryId}
              </span>
            )}
          </div>

          <div className="form-field">
            <label htmlFor="req-district">
              Район <span aria-hidden="true">*</span>
            </label>
            <select
              id="req-district"
              name="districtId"
              required
              value={districtId}
              onChange={(e) => setDistrictId(e.target.value)}
              aria-invalid={fieldErrors.districtId ? 'true' : 'false'}
              aria-describedby={fieldErrors.districtId ? 'req-district-error' : undefined}
            >
              <option value="">Выберите район</option>
              {districts.map((d) => (
                <option key={d.id} value={d.id}>
                  {d.name}
                </option>
              ))}
            </select>
            {fieldErrors.districtId && (
              <span id="req-district-error" className="field-error">
                {fieldErrors.districtId}
              </span>
            )}
          </div>

          <div className="form-field">
            <label htmlFor="req-photo">Фотография (необязательно)</label>
            <input
              id="req-photo"
              name="photo"
              type="file"
              accept="image/jpeg,image/png"
              onChange={(e) => setPhotoFile(e.target.files?.[0] ?? null)}
              aria-describedby="req-photo-hint"
            />
            <span id="req-photo-hint" className="field-hint">
              Один файл JPEG или PNG, размер до 5 МБ.
            </span>
          </div>

          <div className="action-row">
            <button type="submit" className="btn btn--primary" disabled={submitting}>
              {submitting ? 'Отправка...' : 'Отправить обращение'}
            </button>
            <Link to="/requests" className="btn btn--secondary">
              Отмена
            </Link>
          </div>
        </form>
      )}
    </section>
  );
}
