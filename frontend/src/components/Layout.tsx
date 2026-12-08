import { Link, NavLink, Outlet, useNavigate } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';

export function Layout() {
  const { isAuthenticated, user, logout } = useAuth();
  const navigate = useNavigate();

  const handleLogout = () => {
    logout();
    navigate('/login');
  };

  return (
    <div className="app-shell">
      <a className="skip-link" href="#main-content">
        Перейти к основному содержимому
      </a>

      <header className="site-header">
        <div className="header-inner">
          <Link
            className="site-brand"
            to={isAuthenticated ? (user?.role === 'EMPLOYEE' ? '/staff' : '/requests') : '/login'}
          >
            CityFix
          </Link>

          <nav className="site-nav" aria-label="Основная навигация">
            <ul className="nav-list">
              {!isAuthenticated && (
                <>
                  <li>
                    <NavLink
                      to="/login"
                      className="nav-link"
                      aria-current={undefined}
                    >
                      Вход
                    </NavLink>
                  </li>
                  <li>
                    <NavLink to="/register" className="nav-link">
                      Регистрация
                    </NavLink>
                  </li>
                </>
              )}

              {isAuthenticated && user?.role === 'CITIZEN' && (
                <>
                  <li>
                    <NavLink to="/requests" end className="nav-link">
                      Мои обращения
                    </NavLink>
                  </li>
                  <li>
                    <NavLink to="/requests/new" className="nav-link">
                      Новое обращение
                    </NavLink>
                  </li>
                </>
              )}

              {isAuthenticated && user?.role === 'EMPLOYEE' && (
                <li>
                  <NavLink to="/staff" className="nav-link">
                    Очередь заявок
                  </NavLink>
                </li>
              )}
            </ul>
          </nav>

          {isAuthenticated && user && (
            <div className="user-controls">
              <span className="user-pill">
                {user.name} ({user.role === 'EMPLOYEE' ? 'Сотрудник' : 'Житель'})
              </span>
              <button type="button" className="btn btn--secondary btn--small" onClick={handleLogout}>
                Выход
              </button>
            </div>
          )}
        </div>
      </header>

      <main id="main-content" className="main-content">
        <Outlet />
      </main>

      <footer className="site-footer">
        <div className="footer-inner">
          CityFix — учебный портал городских обращений (MVP)
        </div>
      </footer>
    </div>
  );
}
