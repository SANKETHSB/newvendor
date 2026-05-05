import { useEffect, useState } from 'react';
import { Download } from 'lucide-react';
import toast from 'react-hot-toast';
import { auditLogService, type AuditLogFilters } from '../services/auditLogService';
import { downloadBlob } from '../services/exportService';
import type { AuditAction, AuditLog } from '../types';
import { Pagination } from '../components/common/Pagination';
import { PageLoader } from '../components/common/LoadingSpinner';
import { EmptyState } from '../components/common/EmptyState';
import { Badge } from '../components/common/Badge';
import { formatDateTime } from '../utils/formatters';

const ACTIONS: AuditAction[] = ['CREATE', 'UPDATE', 'DELETE', 'LOGIN', 'LOGOUT', 'LOGIN_FAILED', 'EXPORT', 'APPROVE', 'REJECT', 'AWARD'];

export default function AuditLogPage() {
  const [data, setData] = useState<AuditLog[]>([]);
  const [page, setPage] = useState(0);
  const [totalPages, setTotalPages] = useState(0);
  const [loading, setLoading] = useState(true);
  const [filters, setFilters] = useState<AuditLogFilters>({});

  async function load() {
    setLoading(true);
    try {
      const r = await auditLogService.list({ ...filters, page });
      setData(r.content); setTotalPages(r.totalPages);
    } finally { setLoading(false); }
  }
  useEffect(() => { load(); /* eslint-disable-next-line */ }, [page]);

  async function exportCsv() {
    const r = await auditLogService.exportCsv(filters);
    downloadBlob(r.data, 'audit-logs.csv', 'text/csv');
    toast.success('CSV downloaded');
  }

  return (
    <div className="space-y-4">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h1 className="text-2xl font-bold">Audit Logs</h1>
          <p className="text-slate-500 text-sm">Immutable trail of system events.</p>
        </div>
        <button onClick={exportCsv} className="btn-secondary"><Download size={16} /> CSV</button>
      </div>

      <div className="card">
        <div className="card-body grid grid-cols-2 md:grid-cols-4 gap-3">
          <div>
            <label className="label">Entity Type</label>
            <input className="input" placeholder="Vendor, RFQ, …" value={filters.entityType ?? ''}
              onChange={(e) => setFilters((p) => ({ ...p, entityType: e.target.value || undefined }))} />
          </div>
          <div>
            <label className="label">Action</label>
            <select className="input" value={filters.action ?? ''}
              onChange={(e) => setFilters((p) => ({ ...p, action: (e.target.value || undefined) as AuditAction | undefined }))}>
              <option value="">All</option>
              {ACTIONS.map((a) => <option key={a}>{a}</option>)}
            </select>
          </div>
          <div>
            <label className="label">From</label>
            <input type="datetime-local" className="input"
              onChange={(e) => setFilters((p) => ({ ...p, from: e.target.value ? new Date(e.target.value).toISOString() : undefined }))} />
          </div>
          <div>
            <label className="label">To</label>
            <input type="datetime-local" className="input"
              onChange={(e) => setFilters((p) => ({ ...p, to: e.target.value ? new Date(e.target.value).toISOString() : undefined }))} />
          </div>
          <div className="md:col-span-4">
            <button onClick={() => { setPage(0); load(); }} className="btn-primary">Apply Filters</button>
          </div>
        </div>
      </div>

      <div className="card overflow-hidden">
        {loading ? <PageLoader />
          : data.length === 0
            ? <EmptyState title="No logs" />
            : (
              <div className="overflow-x-auto">
                <table className="table-base">
                  <thead>
                    <tr><th>When</th><th>User</th><th>Action</th><th>Entity</th><th>IP</th><th>Details</th></tr>
                  </thead>
                  <tbody>
                    {data.map((l) => (
                      <tr key={l.id}>
                        <td className="text-slate-500 whitespace-nowrap">{formatDateTime(l.timestamp)}</td>
                        <td>{l.userName}</td>
                        <td><Badge variant="info">{l.action}</Badge></td>
                        <td><code className="text-xs">{l.entityType}#{l.entityId ?? '-'}</code></td>
                        <td className="text-slate-500 text-xs">{l.ipAddress}</td>
                        <td className="text-xs text-slate-500 max-w-xs truncate" title={l.newValue ?? l.oldValue ?? ''}>
                          {l.newValue ?? l.oldValue ?? '-'}
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            )}
        <div className="px-4">
          <Pagination page={page} totalPages={totalPages} onChange={setPage} />
        </div>
      </div>
    </div>
  );
}
