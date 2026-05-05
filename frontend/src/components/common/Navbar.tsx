import { Bell, LogOut, Menu, Moon, Sun, User as UserIcon } from 'lucide-react';
import { useEffect, useRef, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { useAuth } from '../../context/AuthContext';
import { useTheme } from '../../context/ThemeContext';
import { notificationService } from '../../services/notificationService';
import { ROLE_LABEL } from '../../utils/constants';

export function Navbar({ onMenu }: { onMenu: () => void }) {
  const { name, role, logout } = useAuth();
  const { theme, toggle } = useTheme();
  const navigate = useNavigate();
  const [unread, setUnread] = useState(0);
  const [openMenu, setOpenMenu] = useState(false);
  const ref = useRef<HTMLDivElement>(null);

  useEffect(() => {
    let mounted = true;
    const load = async () => {
      try {
        const n = await notificationService.unreadCount();
        if (mounted) setUnread(n);
      } catch { /* ignore */ }
    };
    load();
    const t = setInterval(load, 30000);
    return () => { mounted = false; clearInterval(t); };
  }, []);

  useEffect(() => {
    function onClick(e: MouseEvent) {
      if (ref.current && !ref.current.contains(e.target as Node)) setOpenMenu(false);
    }
    document.addEventListener('mousedown', onClick);
    return () => document.removeEventListener('mousedown', onClick);
  }, []);

  return (
    <header className="sticky top-0 z-20 h-16 border-b bg-white/80 dark:bg-slate-900/80 backdrop-blur">
      <div className="h-full px-4 lg:px-6 flex items-center justify-between">
        <div className="flex items-center gap-3">
          <button onClick={onMenu} className="lg:hidden btn-ghost p-2"><Menu size={20} /></button>
          <h1 className="font-semibold text-lg hidden sm:block">Smart Procurement</h1>
        </div>
        <div className="flex items-center gap-2">
          <button onClick={toggle} className="btn-ghost p-2" title="Toggle theme">
            {theme === 'dark' ? <Sun size={18} /> : <Moon size={18} />}
          </button>
          <button onClick={() => navigate('/notifications')} className="btn-ghost p-2 relative" title="Notifications">
            <Bell size={18} />
            {unread > 0 && (
              <span className="absolute top-1 right-1 min-w-[18px] h-[18px] px-1 rounded-full bg-red-500 text-white text-[10px] font-bold flex items-center justify-center">
                {unread > 99 ? '99+' : unread}
              </span>
            )}
          </button>
          <div className="relative" ref={ref}>
            <button onClick={() => setOpenMenu((p) => !p)} className="btn-ghost px-3 py-2 flex items-center gap-2">
              <div className="w-8 h-8 rounded-full bg-brand-100 dark:bg-brand-900 text-brand-700 dark:text-brand-300 flex items-center justify-center font-semibold">
                {name?.[0]?.toUpperCase() ?? <UserIcon size={16} />}
              </div>
              <div className="hidden md:block text-left">
                <div className="text-sm font-medium leading-tight">{name}</div>
                <div className="text-xs text-slate-500">{role && ROLE_LABEL[role]}</div>
              </div>
            </button>
            {openMenu && (
              <div className="absolute right-0 mt-2 w-56 card animate-fade-in">
                <div className="px-4 py-3 border-b">
                  <div className="font-medium">{name}</div>
                  <div className="text-xs text-slate-500">{role && ROLE_LABEL[role]}</div>
                </div>
                <button
                  onClick={async () => { setOpenMenu(false); await logout(); }}
                  className="w-full text-left px-4 py-2 text-sm text-red-600 hover:bg-red-50 dark:hover:bg-red-900/20 flex items-center gap-2"
                >
                  <LogOut size={16} /> Logout
                </button>
              </div>
            )}
          </div>
        </div>
      </div>
    </header>
  );
}
