import { NavLink, Outlet } from 'react-router-dom';
import {
  LayoutDashboard,
  MessageSquare,
  ShoppingBag,
  Camera,
  LogOut,
  Aperture,
} from 'lucide-react';
import { useCrmStore } from '../store/useCrmStore.js';

const NAV_ITEMS = [
  { to: '/', label: 'Dashboard', icon: LayoutDashboard, end: true },
  { to: '/inquiries', label: 'Inquiries', icon: MessageSquare },
  { to: '/orders', label: 'Orders', icon: ShoppingBag },
  { to: '/accessories', label: 'Accessories', icon: Camera },
];

export default function Layout() {
  const logout = useCrmStore((s) => s.logout);
  const user = useCrmStore((s) => s.user);
  const dataError = useCrmStore((s) => s.dataError);

  return (
    <div className="min-h-screen bg-slate-50 md:flex">
      {/* Desktop Left Sidebar */}
      <aside className="hidden md:fixed md:inset-y-0 md:flex md:w-64 md:flex-col md:border-r md:border-slate-200 md:bg-white">
        <div className="flex h-16 items-center gap-3 border-b border-slate-200 px-5">
          <div className="flex h-9 w-9 items-center justify-center rounded-xl bg-brand-600 text-white">
            <Aperture className="h-5 w-5" />
          </div>
          <div>
            <p className="text-sm font-bold text-slate-900">Apt Aura Studio</p>
            <p className="text-xs text-slate-500">Photography CRM</p>
          </div>
        </div>

        <nav className="flex-1 space-y-1 p-3">
          {NAV_ITEMS.map(({ to, label, icon: Icon, end }) => (
            <NavLink
              key={to}
              to={to}
              end={end}
              className={({ isActive }) =>
                `flex min-h-[44px] items-center gap-3 rounded-xl px-3.5 py-2.5 text-sm font-medium transition-colors ${
                  isActive
                    ? 'bg-brand-50 text-brand-700'
                    : 'text-slate-600 active:bg-slate-100'
                }`
              }
            >
              <Icon className="h-5 w-5 shrink-0" />
              <span>{label}</span>
            </NavLink>
          ))}
        </nav>

        <div className="border-t border-slate-200 p-3">
          {user?.email && (
            <p className="mb-2 truncate px-3 text-xs text-slate-500">{user.email}</p>
          )}
          <button
            type="button"
            onClick={logout}
            className="flex min-h-[44px] w-full items-center gap-3 rounded-xl px-3.5 py-2.5 text-sm font-medium text-slate-600 active:bg-slate-100"
          >
            <LogOut className="h-5 w-5 shrink-0" />
            <span>Sign Out</span>
          </button>
        </div>
      </aside>

      {/* Main Content Area */}
      <div className="flex min-h-screen flex-1 flex-col md:pl-64">
        {/* Mobile Top Header */}
        <header className="sticky top-0 z-20 flex h-14 items-center justify-between border-b border-slate-200 bg-white/95 px-4 backdrop-blur md:hidden">
          <div className="flex items-center gap-2.5">
            <div className="flex h-8 w-8 items-center justify-center rounded-lg bg-brand-600 text-white">
              <Aperture className="h-4 w-4" />
            </div>
            <span className="text-base font-bold text-slate-900">Apt Aura Studio</span>
          </div>
          <button
            type="button"
            onClick={logout}
            aria-label="Sign out"
            className="flex min-h-[44px] min-w-[44px] items-center justify-center rounded-xl text-slate-600 active:bg-slate-100"
          >
            <LogOut className="h-5 w-5" />
          </button>
        </header>

        {dataError && (
          <div className="mx-4 mt-3 rounded-xl border border-red-200 bg-red-50 px-4 py-3 text-sm text-red-700">
            {dataError}
          </div>
        )}

        <main className="mx-auto w-full max-w-5xl flex-1 px-4 pb-24 pt-4 md:px-8 md:pb-10 md:pt-6">
          <Outlet />
        </main>
      </div>

      {/* Mobile Bottom Tab Navigation */}
      <nav
        aria-label="Primary"
        className="fixed inset-x-0 bottom-0 z-30 border-t border-slate-200 bg-white/95 backdrop-blur md:hidden"
        style={{ paddingBottom: 'env(safe-area-inset-bottom)' }}
      >
        <div className="grid grid-cols-4">
          {NAV_ITEMS.map(({ to, label, icon: Icon, end }) => (
            <NavLink
              key={to}
              to={to}
              end={end}
              className={({ isActive }) =>
                `flex min-h-[56px] flex-col items-center justify-center gap-1 px-1 py-1.5 text-[11px] font-medium ${
                  isActive ? 'text-brand-600' : 'text-slate-500 active:text-slate-900'
                }`
              }
            >
              <Icon className="h-5 w-5" />
              <span>{label}</span>
            </NavLink>
          ))}
        </div>
      </nav>
    </div>
  );
}
