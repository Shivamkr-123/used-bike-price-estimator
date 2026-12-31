import { useEffect, useState, type ReactNode } from 'react';
import { Link, NavLink, useNavigate } from 'react-router-dom';
import { subscribeWakingUp } from '../api/client';
import { useAuth } from '../auth/AuthContext';

export function Layout({ children }: { children: ReactNode }) {
  const { username, isAuthenticated, logout } = useAuth();
  const navigate = useNavigate();
  const [wakingUp, setWakingUp] = useState(false);

  useEffect(() => subscribeWakingUp(setWakingUp), []);

  function handleLogout() {
    logout();
    navigate('/');
  }

  const navClass = ({ isActive }: { isActive: boolean }) =>
    `rounded-md px-2.5 py-1.5 text-sm font-medium transition-colors ${
      isActive
        ? 'bg-emerald-50 text-emerald-700'
        : 'text-slate-600 hover:bg-slate-100 hover:text-slate-900'
    }`;

  return (
    <div className="min-h-screen bg-slate-50 text-slate-900">
      <header className="sticky top-0 z-20 border-b border-slate-200 bg-white/95 backdrop-blur">
        <div className="mx-auto flex max-w-5xl flex-wrap items-center justify-between gap-2 px-4 py-3">
          <Link to="/" className="flex items-center gap-2 font-bold tracking-tight text-slate-900">
            <span className="inline-flex h-8 w-8 items-center justify-center rounded-lg bg-emerald-600 text-sm font-extrabold text-white">
              BV
            </span>
            <span>BikeValue</span>
          </Link>

          <nav className="flex flex-wrap items-center gap-1">
            <NavLink to="/" end className={navClass}>
              Home
            </NavLink>
            <NavLink to="/estimate" className={navClass}>
              Estimate
            </NavLink>
            <NavLink to="/methodology" className={navClass}>
              Methodology
            </NavLink>
            {isAuthenticated && (
              <NavLink to="/history" className={navClass}>
                History
              </NavLink>
            )}
          </nav>

          <div className="flex items-center gap-2">
            {isAuthenticated ? (
              <>
                {username && (
                  <span className="hidden text-xs text-slate-500 sm:inline">{username}</span>
                )}
                <button
                  type="button"
                  onClick={handleLogout}
                  className="rounded-md border border-slate-200 px-2.5 py-1.5 text-xs font-medium text-slate-700 hover:bg-slate-100"
                >
                  Sign out
                </button>
              </>
            ) : (
              <Link
                to="/login"
                className="rounded-md border border-emerald-200 bg-emerald-50 px-3 py-1.5 text-xs font-semibold text-emerald-700 hover:bg-emerald-100"
              >
                Sign in
              </Link>
            )}
          </div>
        </div>
      </header>

      {wakingUp && (
        <div className="border-b border-amber-200 bg-amber-50 px-4 py-2 text-center text-sm text-amber-800">
          Server is waking up, please wait a moment…
        </div>
      )}

      <main className="mx-auto max-w-5xl px-4 py-6">{children}</main>

      <footer className="border-t border-slate-200 bg-white px-4 py-4 text-center text-xs text-slate-500">
        BikeValue — Petrol motorcycles only. Catalog ex-showroom prices are illustrative placeholders for demonstration.
      </footer>
    </div>
  );
}
