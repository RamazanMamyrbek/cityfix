import { useCallback, useEffect, useState } from 'react';
import type { FormEvent } from 'react';
import { ApiError, apiClient } from '../api/client';
import { AlertMessage } from '../components/AlertMessage';
import { Pagination } from '../components/Pagination';
import { useAuth } from '../context/AuthContext';
import type { PageResponse, Role, UserProfile } from '../types/api';

const ROLE_LABELS: Record<Role, string> = {
  ADMIN: 'Администратор',
  EMPLOYEE: 'Сотрудник',
  CITIZEN: 'Житель',
};

export function AdminUsersPage() {
  const { token } = useAuth();

  const [pageData, setPageData] = useState<PageResponse<UserProfile> | null>(null);
  const [roleFilter, setRoleFilter] = useState<Role | ''>('');
  const [search, setSearch] = useState('');
  const [page, setPage] = useState(0);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [success, setSuccess] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  const [showCreateForm, setShowCreateForm] = useState(false);
  const [newName, setNewName] = useState('');
  const [newEmail, setNewEmail] = useState('');
  const [newPassword, setNewPassword] = useState('');
  const [newRole, setNewRole] = useState<'CITIZEN' | 'EMPLOYEE'>('EMPLOYEE');
  const [createFieldErrors, setCreateFieldErrors] = useState<Record<string, string>>({});

  const [editingUser, setEditingUser] = useState<UserProfile | null>(null);
  const [editName, setEditName] = useState('');
  const [editEmail, setEditEmail] = useState('');
  const [editRole, setEditRole] = useState<'CITIZEN' | 'EMPLOYEE'>('CITIZEN');

  const [passwordTarget, setPasswordTarget] = useState<UserProfile | null>(null);
  const [resetPasswordValue, setResetPasswordValue] = useState('');

  const loadUsers = useCallback(async () => {
    if (!token) {
      return;
    }
    setLoading(true);
    setError(null);
    try {
      const data = await apiClient.listAdminUsers(token, {
        page,
        size: 20,
        role: roleFilter,
        search,
      });
      setPageData(data);
    } catch (err) {
      setError(err instanceof ApiError ? err.message : 'Не удалось загрузить список пользователей.');
    } finally {
      setLoading(false);
    }
  }, [token, page, roleFilter, search]);

  useEffect(() => {
    void loadUsers();
  }, [loadUsers]);

  const handleCreateUser = async (event: FormEvent) => {
    event.preventDefault();
    if (!token) {
      return;
    }
    setError(null);
    setSuccess(null);
    setCreateFieldErrors({});

    const nextErrors: Record<string, string> = {};
    if (newName.trim().length < 2) {
      nextErrors.name = 'Имя должно содержать от 2 до 100 символов';
    }
    if (!newEmail.trim()) {
      nextErrors.email = 'Введите email';
    }
    if (newPassword.length < 8) {
      nextErrors.password = 'Пароль должен содержать минимум 8 символов';
    }
    if (Object.keys(nextErrors).length > 0) {
      setCreateFieldErrors(nextErrors);
      return;
    }

    setBusy(true);
    try {
      const created = await apiClient.createAdminUser(token, {
        name: newName.trim(),
        email: newEmail.trim(),
        password: newPassword,
        role: newRole,
      });
      setNewName('');
      setNewEmail('');
      setNewPassword('');
      setNewRole('EMPLOYEE');
      setShowCreateForm(false);
      setSuccess(`Пользователь ${created.email} (${ROLE_LABELS[created.role]}) создан.`);
      await loadUsers();
    } catch (err) {
      if (err instanceof ApiError) {
        setError(err.message);
        setCreateFieldErrors(err.fieldErrors);
      } else {
        setError('Не удалось создать пользователя.');
      }
    } finally {
      setBusy(false);
    }
  };

  const openEdit = (target: UserProfile) => {
    if (target.role === 'ADMIN') {
      return;
    }
    setEditingUser(target);
    setEditName(target.name);
    setEditEmail(target.email);
    setEditRole(target.role);
    setPasswordTarget(null);
    setError(null);
    setSuccess(null);
  };

  const handleSaveEdit = async (event: FormEvent) => {
    event.preventDefault();
    if (!token || !editingUser) {
      return;
    }
    setBusy(true);
    setError(null);
    setSuccess(null);
    try {
      const updated = await apiClient.updateAdminUser(token, editingUser.id, {
        name: editName.trim(),
        email: editEmail.trim(),
        role: editRole,
      });
      setEditingUser(null);
      setSuccess(`Данные пользователя ${updated.email} обновлены.`);
      await loadUsers();
    } catch (err) {
      setError(err instanceof ApiError ? err.message : 'Не удалось обновить данные пользователя.');
    } finally {
      setBusy(false);
    }
  };

  const openPasswordReset = (target: UserProfile) => {
    setPasswordTarget(target);
    setResetPasswordValue('');
    setEditingUser(null);
    setError(null);
    setSuccess(null);
  };

  const handleResetPassword = async (event: FormEvent) => {
    event.preventDefault();
    if (!token || !passwordTarget) {
      return;
    }
    if (resetPasswordValue.length < 8) {
      setError('Новый пароль должен содержать минимум 8 символов.');
      return;
    }
    setBusy(true);
    setError(null);
    setSuccess(null);
    try {
      await apiClient.resetAdminUserPassword(token, passwordTarget.id, resetPasswordValue);
      setSuccess(`Пароль пользователя ${passwordTarget.email} обновлён.`);
      setPasswordTarget(null);
      setResetPasswordValue('');
    } catch (err) {
      setError(err instanceof ApiError ? err.message : 'Не удалось изменить пароль.');
    } finally {
      setBusy(false);
    }
  };

  const handleDeleteUser = async (target: UserProfile) => {
    if (!token || target.role === 'ADMIN') {
      return;
    }
    if (!window.confirm(`Удалить пользователя ${target.name} (${target.email})?`)) {
      return;
    }
    setBusy(true);
    setError(null);
    setSuccess(null);
    try {
      await apiClient.deleteAdminUser(token, target.id);
      setSuccess(`Пользователь ${target.email} удалён.`);
      await loadUsers();
    } catch (err) {
      setError(err instanceof ApiError ? err.message : 'Не удалось удалить пользователя.');
    } finally {
      setBusy(false);
    }
  };

  const items = pageData?.items ?? [];
  const citizenCount = items.filter((u) => u.role === 'CITIZEN').length;
  const employeeCount = items.filter((u) => u.role === 'EMPLOYEE').length;
  const adminCount = items.filter((u) => u.role === 'ADMIN').length;

  return (
    <section aria-labelledby="admin-users-heading">
      <div className="page-header">
        <div>
          <h1 id="admin-users-heading">Управление пользователями</h1>
          <p className="page-subtitle">
            Администрирование учётных записей жителей и сотрудников. В системе предусмотрен один администратор.
          </p>
        </div>
        <button
          type="button"
          className="btn btn--primary"
          onClick={() => {
            setShowCreateForm((prev) => !prev);
            setEditingUser(null);
            setPasswordTarget(null);
          }}
        >
          {showCreateForm ? 'Скрыть форму' : 'Добавить пользователя'}
        </button>
      </div>

      {error && <AlertMessage variant="error" message={error} />}
      {success && <AlertMessage variant="success" message={success} />}

      <section className="dashboard-panel" aria-label="Сводка по пользователям">
        <div className="dashboard-kpis">
          <div className="kpi-card">
            <span className="kpi-label">Всего в выборке</span>
            <strong className="kpi-value">{pageData?.totalElements ?? 0}</strong>
          </div>
          <div className="kpi-card kpi-card--new">
            <span className="kpi-label">Жители (на стр.)</span>
            <strong className="kpi-value">{citizenCount}</strong>
          </div>
          <div className="kpi-card kpi-card--progress">
            <span className="kpi-label">Сотрудники (на стр.)</span>
            <strong className="kpi-value">{employeeCount}</strong>
          </div>
          <div className="kpi-card kpi-card--resolved">
            <span className="kpi-label">Администратор</span>
            <strong className="kpi-value">{adminCount}</strong>
          </div>
        </div>
      </section>

      {showCreateForm && (
        <section className="card admin-panel-card" aria-labelledby="create-user-heading">
          <h2 id="create-user-heading">Новый пользователь</h2>
          <form onSubmit={handleCreateUser} noValidate>
            <div className="admin-form-grid">
              <div className="form-field">
                <label htmlFor="admin-create-name">Имя</label>
                <input
                  id="admin-create-name"
                  type="text"
                  value={newName}
                  onChange={(e) => setNewName(e.target.value)}
                  required
                />
                {createFieldErrors.name && <span className="field-error">{createFieldErrors.name}</span>}
              </div>

              <div className="form-field">
                <label htmlFor="admin-create-email">Email</label>
                <input
                  id="admin-create-email"
                  type="email"
                  value={newEmail}
                  onChange={(e) => setNewEmail(e.target.value)}
                  required
                />
                {createFieldErrors.email && <span className="field-error">{createFieldErrors.email}</span>}
              </div>

              <div className="form-field">
                <label htmlFor="admin-create-password">Пароль (от 8 символов)</label>
                <input
                  id="admin-create-password"
                  type="password"
                  value={newPassword}
                  onChange={(e) => setNewPassword(e.target.value)}
                  required
                />
                {createFieldErrors.password && <span className="field-error">{createFieldErrors.password}</span>}
              </div>

              <div className="form-field">
                <label htmlFor="admin-create-role">Роль</label>
                <select
                  id="admin-create-role"
                  value={newRole}
                  onChange={(e) => setNewRole(e.target.value as 'CITIZEN' | 'EMPLOYEE')}
                >
                  <option value="EMPLOYEE">Сотрудник (EMPLOYEE)</option>
                  <option value="CITIZEN">Житель (CITIZEN)</option>
                </select>
              </div>
            </div>

            <div className="action-row">
              <button type="submit" className="btn btn--primary" disabled={busy}>
                {busy ? 'Сохранение...' : 'Создать пользователя'}
              </button>
              <button
                type="button"
                className="btn btn--secondary"
                onClick={() => setShowCreateForm(false)}
                disabled={busy}
              >
                Отмена
              </button>
            </div>
          </form>
        </section>
      )}

      {editingUser && (
        <section className="card admin-panel-card" aria-labelledby="edit-user-heading">
          <h2 id="edit-user-heading">Редактирование пользователя #{editingUser.id}</h2>
          <form onSubmit={handleSaveEdit} noValidate>
            <div className="admin-form-grid">
              <div className="form-field">
                <label htmlFor="admin-edit-name">Имя</label>
                <input
                  id="admin-edit-name"
                  type="text"
                  value={editName}
                  onChange={(e) => setEditName(e.target.value)}
                  required
                />
              </div>

              <div className="form-field">
                <label htmlFor="admin-edit-email">Email</label>
                <input
                  id="admin-edit-email"
                  type="email"
                  value={editEmail}
                  onChange={(e) => setEditEmail(e.target.value)}
                  required
                />
              </div>

              <div className="form-field">
                <label htmlFor="admin-edit-role">Роль</label>
                <select
                  id="admin-edit-role"
                  value={editRole}
                  onChange={(e) => setEditRole(e.target.value as 'CITIZEN' | 'EMPLOYEE')}
                >
                  <option value="CITIZEN">Житель (CITIZEN)</option>
                  <option value="EMPLOYEE">Сотрудник (EMPLOYEE)</option>
                </select>
              </div>
            </div>

            <div className="action-row">
              <button type="submit" className="btn btn--primary" disabled={busy}>
                {busy ? 'Сохранение...' : 'Сохранить изменения'}
              </button>
              <button
                type="button"
                className="btn btn--secondary"
                onClick={() => setEditingUser(null)}
                disabled={busy}
              >
                Отмена
              </button>
            </div>
          </form>
        </section>
      )}

      {passwordTarget && (
        <section className="card admin-panel-card" aria-labelledby="reset-password-heading">
          <h2 id="reset-password-heading">Смена пароля: {passwordTarget.email}</h2>
          <form onSubmit={handleResetPassword} noValidate>
            <div className="inline-control-row">
              <div className="form-field">
                <label htmlFor="admin-reset-password">Новый пароль (минимум 8 символов)</label>
                <input
                  id="admin-reset-password"
                  type="password"
                  value={resetPasswordValue}
                  onChange={(e) => setResetPasswordValue(e.target.value)}
                  required
                />
              </div>
              <button type="submit" className="btn btn--primary" disabled={busy}>
                {busy ? 'Обновление...' : 'Обновить пароль'}
              </button>
              <button
                type="button"
                className="btn btn--secondary"
                onClick={() => setPasswordTarget(null)}
                disabled={busy}
              >
                Отмена
              </button>
            </div>
          </form>
        </section>
      )}

      <section className="filters-panel" aria-label="Фильтры пользователей">
        <div className="filters-grid">
          <div className="form-field">
            <label htmlFor="admin-search">Поиск (имя или email)</label>
            <input
              id="admin-search"
              type="search"
              placeholder="Например, employee или Иван"
              value={search}
              onChange={(e) => {
                setSearch(e.target.value);
                setPage(0);
              }}
            />
          </div>

          <div className="form-field">
            <label htmlFor="admin-role-filter">Роль</label>
            <select
              id="admin-role-filter"
              value={roleFilter}
              onChange={(e) => {
                setRoleFilter(e.target.value as Role | '');
                setPage(0);
              }}
            >
              <option value="">Все роли</option>
              <option value="ADMIN">Администратор</option>
              <option value="EMPLOYEE">Сотрудник</option>
              <option value="CITIZEN">Житель</option>
            </select>
          </div>
        </div>
      </section>

      {loading && <div className="state-box">Загрузка пользователей...</div>}

      {!loading && items.length === 0 && (
        <div className="state-box">Пользователи по заданному фильтру не найдены.</div>
      )}

      {!loading && items.length > 0 && (
        <>
          <div className="table-wrap">
            <table
              className="requests-table"
              style={
                {
                  '--label-2': '"Email"',
                  '--label-3': '"Роль"',
                  '--label-4': '"Создан"',
                  '--label-5': '"Действия"',
                } as React.CSSProperties
              }
            >
              <thead>
                <tr>
                  <th scope="col">Пользователь</th>
                  <th scope="col">Email</th>
                  <th scope="col">Роль</th>
                  <th scope="col">Создан</th>
                  <th scope="col">Действия</th>
                </tr>
              </thead>
              <tbody>
                {items.map((u) => (
                  <tr key={u.id}>
                    <th scope="row">
                      #{u.id} {u.name}
                    </th>
                    <td>{u.email}</td>
                    <td>
                      <span className={`role-badge role-badge--${u.role.toLowerCase()}`}>
                        {ROLE_LABELS[u.role]}
                      </span>
                    </td>
                    <td>{new Date(u.createdAt).toLocaleString('ru-RU')}</td>
                    <td>
                      <div className="table-actions">
                        {u.role !== 'ADMIN' ? (
                          <>
                            <button
                              type="button"
                              className="btn btn--secondary btn--small"
                              onClick={() => openEdit(u)}
                              disabled={busy}
                            >
                              Изменить
                            </button>
                            <button
                              type="button"
                              className="btn btn--secondary btn--small"
                              onClick={() => openPasswordReset(u)}
                              disabled={busy}
                            >
                              Пароль
                            </button>
                            <button
                              type="button"
                              className="btn btn--danger btn--small"
                              onClick={() => void handleDeleteUser(u)}
                              disabled={busy}
                            >
                              Удалить
                            </button>
                          </>
                        ) : (
                          <>
                            <button
                              type="button"
                              className="btn btn--secondary btn--small"
                              onClick={() => openPasswordReset(u)}
                              disabled={busy}
                            >
                              Пароль
                            </button>
                            <span className="admin-locked-note">Единственный администратор</span>
                          </>
                        )}
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>

          {pageData && (
            <Pagination
              page={pageData.page}
              totalPages={pageData.totalPages}
              totalElements={pageData.totalElements}
              onPageChange={setPage}
            />
          )}
        </>
      )}
    </section>
  );
}
