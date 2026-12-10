import { useEffect, useState } from 'react';
import { Link, NavLink, Outlet, useLocation, useNavigate } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';
import Logo from '../components/Logo';
import { CloseIcon, MenuIcon } from '../components/Icons';

/** Shared shell for the owner and admin areas: sidebar navigation + content. */
export default function DashboardLayout({ title, links }) {
  const { user, logout } = useAuth();
  const navigate = useNavigate();
  const { pathname } = useLocation();
  const [open, setOpen] = useState(false);

  useEffect(() => {
    setOpen(false);
    window.scrollTo(0, 0);
  }, [pathname]);

  const handleLogout = () => {
    logout();
    navigate('/');
  };

  return (
    <div className="dash-shell">
      <a href="#main" className="skip-link">Skip to content</a>
      <header className="dash-topbar">
        <Logo />
        <button type="button" className="nav-toggle" aria-label={open ? 'Close menu' : 'Open menu'} aria-expanded={open} onClick={() => setOpen((o) => !o)}>
          {open ? <CloseIcon /> : <MenuIcon />}
        </button>
      </header>

      <aside className={`dash-side ${open ? 'is-open' : ''}`}>
        <div className="dash-side-brand"><Logo light /></div>
        <p className="dash-side-title">{title}</p>
        <nav aria-label={title}>
          <ul className="dash-nav">
            {links.map((l) => (
              <li key={l.to}>
                <NavLink to={l.to} end={l.end} className={({ isActive }) => (isActive ? 'active' : '')}>
                  {l.label}
                </NavLink>
              </li>
            ))}
          </ul>
        </nav>
        <div className="dash-side-foot">
          <div className="dash-user">
            <strong>{user?.fullName}</strong>
            <span>{user?.email}</span>
          </div>
          <Link className="dash-side-link" to="/">View public site</Link>
          <button type="button" className="dash-side-link" onClick={handleLogout}>Log out</button>
        </div>
      </aside>

      <main id="main" className="dash-main">
        <Outlet />
      </main>
    </div>
  );
}
