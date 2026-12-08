import { useRef, useState } from 'react';
import type { FormEvent } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { ApiError, apiClient } from '../api/client';
import { AlertMessage } from '../components/AlertMessage';

export function RegisterPage() {
  const navigate = useNavigate();

  const [name, setName] = useState('');
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [error, setError] = useState<string | null>(null);
  const [fieldErrors, setFieldErrors] = useState<Record<string, string>>({});
  const [submitting, setSubmitting] = useState(false);

  const nameRef = useRef<HTMLInputElement>(null);
  const emailRef = useRef<HTMLInputElement>(null);
  const passwordRef = useRef<HTMLInputElement>(null);

  const handleSubmit = async (event: FormEvent) => {
    event.preventDefault();
    setError(null);
    setFieldErrors({});

    const nextErrors: Record<string, string> = {};
    if (name.trim().length < 2 || name.trim().length > 100) {
      nextErrors.name = 'Имя должно содержать от 2 до 100 символов';
    }
    if (!email.trim() || !email.includes('@')) {
      nextErrors.email = 'Введите корректный email';
    }
    if (password.length < 8) {
      nextErrors.password = 'Пароль должен содержать не менее 8 символов';
    }

    if (Object.keys(nextErrors).length > 0) {
      setFieldErrors(nextErrors);
      if (nextErrors.name) {
        nameRef.current?.focus();
      } else if (nextErrors.email) {
        emailRef.current?.focus();
      } else {
        passwordRef.current?.focus();
      }
      return;
    }

    setSubmitting(true);
    try {
      await apiClient.register({
        name: name.trim(),
        email: email.trim(),
        password,
      });
      navigate('/login', { replace: true, state: { registered: true } });
    } catch (err) {
      if (err instanceof ApiError) {
        setError(err.message);
        setFieldErrors(err.fieldErrors);
      } else {
        setError('Не удалось завершить регистрацию. Попробуйте позже.');
      }
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <section className="card card--narrow" aria-labelledby="register-heading">
      <h1 id="register-heading">Регистрация жителя</h1>
      {error && <AlertMessage variant="error" message={error} />}

      <form onSubmit={handleSubmit} noValidate>
        <div className="form-field">
          <label htmlFor="register-name">
            Имя и фамилия <span aria-hidden="true">*</span>
          </label>
          <input
            ref={nameRef}
            id="register-name"
            name="name"
            type="text"
            autoComplete="name"
            required
            minLength={2}
            maxLength={100}
            value={name}
            onChange={(e) => {
              setName(e.target.value);
              if (fieldErrors.name) {
                setFieldErrors((prev) => ({ ...prev, name: '' }));
              }
            }}
            aria-invalid={fieldErrors.name ? 'true' : 'false'}
            aria-describedby={fieldErrors.name ? 'register-name-error' : 'register-name-hint'}
          />
          <span id="register-name-hint" className="field-hint">
            От 2 до 100 символов.
          </span>
          {fieldErrors.name && (
            <span id="register-name-error" className="field-error">
              {fieldErrors.name}
            </span>
          )}
        </div>

        <div className="form-field">
          <label htmlFor="register-email">
            Email <span aria-hidden="true">*</span>
          </label>
          <input
            ref={emailRef}
            id="register-email"
            name="email"
            type="email"
            autoComplete="email"
            autoCorrect="off"
            autoCapitalize="none"
            spellCheck={false}
            required
            value={email}
            onChange={(e) => {
              setEmail(e.target.value);
              if (fieldErrors.email) {
                setFieldErrors((prev) => ({ ...prev, email: '' }));
              }
            }}
            aria-invalid={fieldErrors.email ? 'true' : 'false'}
            aria-describedby={fieldErrors.email ? 'register-email-error' : undefined}
          />
          {fieldErrors.email && (
            <span id="register-email-error" className="field-error">
              {fieldErrors.email}
            </span>
          )}
        </div>

        <div className="form-field">
          <label htmlFor="register-password">
            Пароль <span aria-hidden="true">*</span>
          </label>
          <input
            ref={passwordRef}
            id="register-password"
            name="password"
            type="password"
            autoComplete="new-password"
            required
            minLength={8}
            maxLength={100}
            value={password}
            onChange={(e) => {
              setPassword(e.target.value);
              if (fieldErrors.password) {
                setFieldErrors((prev) => ({ ...prev, password: '' }));
              }
            }}
            aria-invalid={fieldErrors.password ? 'true' : 'false'}
            aria-describedby={fieldErrors.password ? 'register-password-error' : 'register-password-hint'}
          />
          <span id="register-password-hint" className="field-hint">
            Минимум 8 символов.
          </span>
          {fieldErrors.password && (
            <span id="register-password-error" className="field-error">
              {fieldErrors.password}
            </span>
          )}
        </div>

        <button type="submit" className="btn btn--primary" disabled={submitting}>
          {submitting ? 'Создание аккаунта...' : 'Зарегистрироваться'}
        </button>
      </form>

      <p className="auth-switch">
        Уже есть аккаунт? <Link to="/login">Войти</Link>
      </p>
    </section>
  );
}
