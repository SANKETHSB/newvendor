import { NavLink } from 'react-router-dom';
import {
  LayoutDashboard, Users, Building2, FileText, ClipboardList,
  ShoppingCart, ScrollText, BarChart3, ShieldCheck, X,
  type LucideIcon,
} from 'lucide-react';
import { useAuth } from '../../context/AuthContext';
import type { UserRole } from '../../types';

interface NavItem {
  to: string;
  label: string;
  icon: LucideIcon;
  roles?: UserRole[];
}

const NAV: NavItem[] = [
  { to: '/dashboard', label: 'Dashboard', icon: LayoutDashboard },
  { to: '/vendors', label: 'Vendors', icon: Building2, roles: ['ADMIN', 'PROCUREMENT_MANAGER'] },
  { to: '/vendors/me', label: 'My Profile', icon: Building2, roles: ['VENDOR'] },
  { to: '/rfqs', label: 'RFQs', icon: FileText, roles: ['ADMIN', 'PROCUREMENT_MANAGER', 'VENDOR'] },
  { to: '/quotations', label: 'Quotations', icon: ClipboardList, roles: ['VENDOR'] },
  { to: '/purchase-orders', label: 'Purchase Orders', icon: ShoppingCart, roles: ['ADMIN', 'PROCUREMENT_MANAGER', 'VENDOR'] },
  { to: '/analytics', label: 'Analytics', icon: BarChart3, roles: ['ADMIN', 'PROCUREMENT_MANAGER'] },
  { to: '/audit-logs', label: 'Audit Logs', icon: ScrollText, roles: ['ADMIN', 'COMPLIANCE_OFFICER'] },
  { to: '/users', label: 'Users', icon: Users, roles: ['ADMIN'] },
  { to: '/roles', label: 'Roles & Permissions', icon: ShieldCheck, roles: ['ADMIN'] },
];

export function Sidebar({ open, onClose }: { open: boolean; onClose: () => void }) {
  const { role } = useAuth();
  const items = NAV.filter((n) => !n.roles || (role && n.roles.includes(role)));

  return (
    <>
      {open && (
        <div className="lg:hidden fixed inset-0 bg-black/40 z-30" onClick={onClose} />
      )}
      <aside
        className={`fixed lg:sticky top-0 left-0 z-40 h-screen w-64 bg-white dark:bg-slate-900 border-r
        transform transition-transform lg:translate-x-0 ${open ? 'translate-x-0' : '-translate-x-full'}`}
      >
        <div className="flex items-center justify-between h-16 px-5 border-b">
          <div className="flex items-center gap-2">
            <div className="w-9 h-9 rounded-lg bg-brand-600 text-white flex items-center justify-center font-bold">V</div>
            <div>
              <div className="font-bold text-sm">VMS</div>
              <div className="text-[10px] text-slate-500">Procurement</div>
            </div>
          </div>
          <button onClick={onClose} className="lg:hidden btn-ghost p-1"><X size={18} /></button>
        </div>
        <nav className="p-3 space-y-1 overflow-y-auto h-[calc(100vh-4rem)]">
          {items.map((it) => {
            const Icon = it.icon;
            return (
              <NavLink
                key={it.to}
                to={it.to}
                end={it.to === '/dashboard'}
                onClick={onClose}
                className={({ isActive }) =>
                  `flex items-center gap-3 px-3 py-2 rounded-lg text-sm font-medium transition-colors ${
                    isActive
                      ? 'bg-brand-50 dark:bg-brand-900/30 text-brand-700 dark:text-brand-300'
                      : 'text-slate-700 dark:text-slate-300 hover:bg-slate-100 dark:hover:bg-slate-800'
                  }`
                }
              >
                <Icon size={18} />
                <span>{it.label}</span>
              </NavLink>
            );
          })}
        </nav>
      </aside>
    </>
  );
}
