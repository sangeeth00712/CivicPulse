import { Link, NavLink } from 'react-router-dom';
import { getHomePathForRole, useAuth } from '../context/AuthContext';

export default function PublicLayout({ children }) {
  const { user, isAuthenticated } = useAuth();

  const navLinkClass = ({ isActive }) =>
    isActive
      ? 'text-white font-medium border-b-2 border-teal pb-0.5'
      : 'text-slate-200 hover:text-white transition-colors';

  return (
    <div className="min-h-screen flex flex-col bg-canvas">
      <header className="bg-navy text-white border-b border-slate-800">
        <div className="max-w-6xl mx-auto px-4 sm:px-6 h-16 flex items-center justify-between gap-4">
          <Link to="/" className="flex items-center gap-2.5">
            <div className="h-8 w-8 rounded-lg bg-teal flex items-center justify-center font-bold text-white">
              CP
            </div>
            <div>
              <span className="font-semibold text-lg tracking-tight">CivicPulse</span>
              <span className="hidden sm:inline-block ml-2 text-xs text-slate-300">
                Report. Prioritize. Resolve. Verify.
              </span>
            </div>
          </Link>
          <nav aria-label="Primary navigation" className="flex items-center gap-5 text-sm">
            <NavLink to="/about" className={navLinkClass}>
              About
            </NavLink>
            <NavLink to="/how-it-works" className={navLinkClass}>
              How It Works
            </NavLink>
            {isAuthenticated ? (
              <Link
                to={getHomePathForRole(user.role)}
                className="px-3.5 py-1.5 rounded-lg bg-teal hover:bg-teal-hover text-white font-medium transition-colors"
              >
                Dashboard
              </Link>
            ) : (
              <Link
                to="/login"
                className="px-3.5 py-1.5 rounded-lg bg-teal hover:bg-teal-hover text-white font-medium transition-colors"
              >
                Sign In
              </Link>
            )}
          </nav>
        </div>
      </header>

      <main className="flex-1">{children}</main>

      <footer className="bg-surface border-t border-slate-200 py-6">
        <div className="max-w-6xl mx-auto px-4 sm:px-6 flex flex-col sm:flex-row items-start sm:items-center justify-between gap-2 text-xs text-muted">
          <span>CivicPulse 2.0 — Academic Functional Prototype (Not an official municipal service)</span>
          <span>Report. Prioritize. Resolve. Verify.</span>
        </div>
      </footer>
    </div>
  );
}
