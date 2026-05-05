import { useEffect, useState } from 'react';
import { Bell, CheckCheck } from 'lucide-react';
import toast from 'react-hot-toast';
import { notificationService } from '../services/notificationService';
import type { Notification } from '../types';
import { Pagination } from '../components/common/Pagination';
import { PageLoader } from '../components/common/LoadingSpinner';
import { EmptyState } from '../components/common/EmptyState';
import { formatDateTime } from '../utils/formatters';

export default function NotificationsPage() {
  const [data, setData] = useState<Notification[]>([]);
  const [page, setPage] = useState(0);
  const [totalPages, setTotalPages] = useState(0);
  const [loading, setLoading] = useState(true);
  const [filter, setFilter] = useState<'all' | 'unread'>('all');

  async function load() {
    setLoading(true);
    try {
      const r = await notificationService.list(filter === 'unread' ? false : undefined, page);
      setData(r.content); setTotalPages(r.totalPages);
    } finally { setLoading(false); }
  }
  useEffect(() => { load(); /* eslint-disable-next-line */ }, [page, filter]);

  async function markRead(n: Notification) {
    if (n.isRead) return;
    await notificationService.markRead(n.id);
    setData((p) => p.map((x) => (x.id === n.id ? { ...x, isRead: true } : x)));
  }
  async function markAll() {
    await notificationService.markAllRead();
    toast.success('All marked as read');
    load();
  }

  return (
    <div className="space-y-4">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h1 className="text-2xl font-bold">Notifications</h1>
          <p className="text-slate-500 text-sm">In-app notifications.</p>
        </div>
        <button onClick={markAll} className="btn-secondary"><CheckCheck size={16} /> Mark all read</button>
      </div>

      <div className="flex gap-2">
        <button className={`btn-${filter === 'all' ? 'primary' : 'secondary'}`} onClick={() => { setPage(0); setFilter('all'); }}>All</button>
        <button className={`btn-${filter === 'unread' ? 'primary' : 'secondary'}`} onClick={() => { setPage(0); setFilter('unread'); }}>Unread</button>
      </div>

      <div className="card overflow-hidden">
        {loading ? <PageLoader />
          : data.length === 0
            ? <EmptyState icon={<Bell size={28} />} title="No notifications" />
            : (
              <ul>
                {data.map((n) => (
                  <li key={n.id}
                    className={`px-4 py-3 border-b cursor-pointer transition-colors ${n.isRead ? '' : 'bg-brand-50/50 dark:bg-brand-900/10'}`}
                    onClick={() => markRead(n)}>
                    <div className="flex items-start justify-between gap-3">
                      <div>
                        <div className="font-medium flex items-center gap-2">
                          {!n.isRead && <span className="w-2 h-2 rounded-full bg-brand-500" />}
                          {n.title}
                        </div>
                        <div className="text-sm text-slate-500 mt-1">{n.message}</div>
                      </div>
                      <span className="text-xs text-slate-500 whitespace-nowrap">{formatDateTime(n.createdAt)}</span>
                    </div>
                  </li>
                ))}
              </ul>
            )}
        <div className="px-4">
          <Pagination page={page} totalPages={totalPages} onChange={setPage} />
        </div>
      </div>
    </div>
  );
}
