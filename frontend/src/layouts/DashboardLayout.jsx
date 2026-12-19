import NotificationBell from '../components/NotificationBell';
import { useState } from 'react';
import { Link, NavLink, useNavigate } from 'react-router-dom';
import {
  LayoutDashboard,
  UserCircle,
  LogOut,
  Menu,
  X,
  ChevronLeft,
  ChevronRight,
  Users,
} from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import { useToast } from '../context/ToastContext';

export default function DashboardLayout({ title, children }) {
  const { user, logout } = useAuth();
  const { showToast } = useToast();
  const navigate = useNavigate();
  const [collapsed, setCollapsed] = useState(false);
  const [mobileOpen, setMobileOpen] = useState(false);

  const navItemsByRole = {
    CITIZEN: [
      { to: '/citizen', label: 'Citizen Overview', icon: LayoutDashboard, end: true },
      { to: '/profile', label: 'My Profile', icon: UserCircle },
    ],
    ADMIN: [
      { to: '/admin', label: 'Admin Command', icon: LayoutDashboard, end: true },
      { to: '/admin#workers', label: 'Maintenance Workers', icon: Users },
      { to: '/profile', label: 'My Profile', icon: UserCircle },
    ],
    WORKER: [
      { to: '/worker', label: 'Assigned Tasks', icon: LayoutDashboard, end: true },
      { to: '/profile', label: 'My Profile', icon: UserCircle },
    ],
  };

  const navItems = navItemsByRole[user?.role] || [];

  const handleLogout = async () => {
    await logout();
    showToast('Signed out securely.', 'info');
    navigate('/login');
  };

  const sidebarContent = (
    <div className="flex flex-col h-full bg-navy text-white">
      <div className="h-16 px-4 flex items-center justify-between border-b border-slate-800">
        <Link to="/" className="flex items-center gap-2.5 overflow-hidden">
          <div className="h-8 w-8 rounded-lg bg-teal flex items-center justify-center font-bold text-white shrink-0">
            CP
          </div>
          {!collapsed && <span className="font-semibold tracking-tight truncate">CivicPulse</span>}
        </Link>
        <button
          type="button"
          onClick={() => setCollapsed((c) => !c)}
          aria-label={collapsed ? 'Expand sidebar' : 'Collapse sidebar'}
          className="hidden lg:inline-flex p-1.5 rounded-md text-slate-300 hover:bg-slate-800 hover:text-white"
        >
          {collapsed ? <ChevronRight className="w-4 h-4" /> : <ChevronLeft className="w-4 h-4" />}
        </button>
        <button
          type="button"
          onClick={() => setMobileOpen(false)}
          aria-label="Close navigation menu"
          className="lg:hidden p-1.5 rounded-md text-slate-300 hover:bg-slate-800"
        >
          <X className="w-5 h-5" />
        </button>
      </div>

      <nav aria-label="Dashboard navigation" className="flex-1 p-3 space-y-1">
        {navItems.map((item) => {
          const Icon = item.icon;
          return (
            <NavLink
              key={item.to}
              to={item.to}
              end={item.end}
              onClick={() => setMobileOpen(false)}
              className={({ isActive }) =>
                `flex items-center gap-3 px-3 py-2.5 rounded-lg text-sm transition-colors ${
                  isActive
                    ? 'bg-teal text-white font-medium'
                    : 'text-slate-300 hover:bg-slate-800 hover:text-white'
                }`
              }
            >
              <Icon className="w-4 h-4 shrink-0" />
              {!collapsed && <span className="truncate">{item.label}</span>}
            </NavLink>
          );
        })}
      </nav>

      <div className="p-3 border-t border-slate-800">
        {!collapsed && (
          <div className="px-3 py-2 mb-2 rounded-lg bg-slate-800/70">
            <p className="text-xs font-medium text-white truncate">{user?.fullName}</p>
            <p className="text-[11px] text-slate-300 truncate">{user?.role}</p>
          </div>
        )}
        <button
          type="button"
          onClick={handleLogout}
          className="w-full flex items-center gap-3 px-3 py-2 rounded-lg text-sm text-slate-300 hover:bg-slate-800 hover:text-white transition-colors"
        >
          <LogOut className="w-4 h-4 shrink-0" />
          {!collapsed && <span>Sign Out</span>}
        </button>
      </div>
    </div>
  );

  return (
    <div className="min-h-screen flex bg-canvas">
      <aside className={`hidden lg:block shrink-0 transition-all duration-200 ${collapsed ? 'w-16' : 'w-64'}`}>
        <div className="sticky top-0 h-screen">{sidebarContent}</div>
      </aside>

      {mobileOpen && (
        <div className="fixed inset-0 z-40 lg:hidden flex">
          <div className="w-64 h-full">{sidebarContent}</div>
          <div
            className="flex-1 bg-black/50"
            onClick={() => setMobileOpen(false)}
            aria-hidden="true"
          />
        </div>
      )}

      <div className="flex-1 flex flex-col min-w-0">
        <header className="h-16 bg-surface border-b border-slate-200 px-4 sm:px-6 flex items-center justify-between gap-4">
          <div className="flex items-center gap-3">
            <button
              type="button"
              onClick={() => setMobileOpen(true)}
              aria-label="Open navigation menu"
              className="lg:hidden p-2 rounded-lg border border-slate-200 text-navy hover:bg-slate-50"
            >
              <Menu className="w-5 h-5" />
            </button>
            <h1 className="text-lg sm:text-xl font-semibold text-navy truncate">{title}</h1>
          </div>
          <div className="flex items-center gap-3">
            {user && <NotificationBell key={user.id || user.email} />}
            <span className="hidden sm:inline-flex items-center px-2.5 py-1 rounded-full text-xs font-medium bg-teal-light text-teal">
              {user?.role}
            </span>
            <Link to="/profile" className="text-sm font-medium text-navy hover:text-teal">
              {user?.fullName}
            </Link>
          </div>
        </header>

        <main className="flex-1 p-4 sm:p-6 max-w-7xl w-full mx-auto">{children}</main>
      </div>
    </div>
  );
}
