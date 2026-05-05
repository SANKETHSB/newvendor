import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { Plus } from 'lucide-react';
import { rfqService } from '../services/rfqService';
import type { RFQ, RFQStatus } from '../types';
import { Pagination } from '../components/common/Pagination';
import { StatusBadge } from '../components/common/Badge';
import { PageLoader } from '../components/common/LoadingSpinner';
import { EmptyState } from '../components/common/EmptyState';
import { useAuth } from '../context/AuthContext';
import { formatDateTime } from '../utils/formatters';

const STATUSES: RFQStatus[] = ['OPEN', 'CLOSED', 'AWARDED', 'ARCHIVED'];

export default function RFQListPage() {
  const { hasRole } = useAuth();
  const isVendor = hasRole('VENDOR');
  const [data, setData] = useState<RFQ[]>([]);
  const [page, setPage] = useState(0);
  const [totalPages, setTotalPages] = useState(0);
  const [status, setStatus] = useState<RFQStatus | ''>('');
  const [loading, setLoading] = useState(true);

  async function load() {
    setLoading(true);
    try {
      const r = isVendor
        ? await rfqService.myAssigned(page)
        : await rfqService.getAll(status || undefined, page);
      setData(r.content); setTotalPages(r.totalPages);
    } finally { setLoading(false); }
  }
  useEffect(() => { load(); /* eslint-disable-next-line */ }, [page, status]);

  return (
    <div className="space-y-4">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h1 className="text-2xl font-bold">RFQs</h1>
          <p className="text-slate-500 text-sm">{isVendor ? 'RFQs assigned to your organization.' : 'Manage Request For Quotations.'}</p>
        </div>
        {hasRole('PROCUREMENT_MANAGER') && (
          <Link to="/rfqs/create" className="btn-primary"><Plus size={16} /> New RFQ</Link>
        )}
      </div>

      {!isVendor && (
        <div className="card">
          <div className="card-body flex flex-wrap gap-3 items-end">
            <div>
              <label className="label">Status</label>
              <select className="input" value={status}
                onChange={(e) => { setPage(0); setStatus(e.target.value as RFQStatus | ''); }}>
                <option value="">All</option>
                {STATUSES.map((s) => <option key={s}>{s}</option>)}
              </select>
            </div>
          </div>
        </div>
      )}

      <div className="card overflow-hidden">
        {loading ? <PageLoader />
          : data.length === 0
            ? <EmptyState title="No RFQs" />
            : (
              <div className="overflow-x-auto">
                <table className="table-base">
                  <thead>
                    <tr>
                      <th>RFQ #</th><th>Title</th><th>Deadline</th><th>Status</th>
                      <th>Quotations</th><th>Created By</th>
                    </tr>
                  </thead>
                  <tbody>
                    {data.map((r) => (
                      <tr key={r.id}>
                        <td><code className="text-xs">{r.rfqNumber}</code></td>
                        <td>
                          <Link to={`/rfqs/${r.id}`} className="font-medium text-brand-600 hover:underline">
                            {r.title}
                          </Link>
                        </td>
                        <td className="text-slate-500">{formatDateTime(r.deadline)}</td>
                        <td><StatusBadge status={r.status} /></td>
                        <td>{r.quotationCount}</td>
                        <td className="text-slate-500">{r.createdByName}</td>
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
