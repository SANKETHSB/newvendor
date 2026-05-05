import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { Download, Search } from 'lucide-react';
import toast from 'react-hot-toast';
import { vendorService } from '../services/vendorService';
import { exportService, downloadBlob } from '../services/exportService';
import type { Vendor, VendorStatus } from '../types';
import { Pagination } from '../components/common/Pagination';
import { StatusBadge } from '../components/common/Badge';
import { PageLoader } from '../components/common/LoadingSpinner';
import { EmptyState } from '../components/common/EmptyState';
import { formatDate } from '../utils/formatters';

const STATUSES: VendorStatus[] = ['PENDING_APPROVAL', 'APPROVED', 'REJECTED', 'NON_COMPLIANT', 'SUSPENDED'];

export default function VendorListPage() {
  const [data, setData] = useState<Vendor[]>([]);
  const [page, setPage] = useState(0);
  const [totalPages, setTotalPages] = useState(0);
  const [status, setStatus] = useState<VendorStatus | ''>('');
  const [search, setSearch] = useState('');
  const [loading, setLoading] = useState(true);

  async function load() {
    setLoading(true);
    try {
      if (search.trim()) {
        const r = await vendorService.search(search.trim(), page);
        setData(r.content); setTotalPages(r.totalPages);
      } else {
        const r = await vendorService.getAll(status || undefined, page);
        setData(r.content); setTotalPages(r.totalPages);
      }
    } finally { setLoading(false); }
  }
  useEffect(() => { load(); /* eslint-disable-next-line */ }, [page, status]);

  async function exportCsv() {
    const blob = await exportService.vendors('csv');
    downloadBlob(blob.data, 'vendors.csv', 'text/csv');
    toast.success('CSV downloaded');
  }
  async function exportXlsx() {
    const blob = await exportService.vendors('excel');
    downloadBlob(blob.data, 'vendors.xlsx');
    toast.success('Excel downloaded');
  }

  return (
    <div className="space-y-4">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h1 className="text-2xl font-bold">Vendors</h1>
          <p className="text-slate-500 text-sm">Manage vendor onboarding and compliance.</p>
        </div>
        <div className="flex gap-2">
          <button onClick={exportCsv} className="btn-secondary"><Download size={16} /> CSV</button>
          <button onClick={exportXlsx} className="btn-secondary"><Download size={16} /> Excel</button>
        </div>
      </div>

      <div className="card">
        <div className="card-body flex flex-wrap gap-3 items-end">
          <div className="flex-1 min-w-[200px]">
            <label className="label">Search</label>
            <div className="relative">
              <Search size={16} className="absolute left-3 top-1/2 -translate-y-1/2 text-slate-400" />
              <input
                className="input pl-9"
                value={search}
                onChange={(e) => setSearch(e.target.value)}
                onKeyDown={(e) => { if (e.key === 'Enter') { setPage(0); load(); } }}
                placeholder="Company, GST, Reg ID..."
              />
            </div>
          </div>
          <div>
            <label className="label">Status</label>
            <select className="input" value={status} onChange={(e) => { setPage(0); setStatus(e.target.value as VendorStatus | ''); }}>
              <option value="">All</option>
              {STATUSES.map((s) => <option key={s} value={s}>{s.replace(/_/g, ' ')}</option>)}
            </select>
          </div>
          <button onClick={() => { setPage(0); load(); }} className="btn-primary">Search</button>
        </div>
      </div>

      <div className="card overflow-hidden">
        {loading ? <PageLoader />
          : data.length === 0
            ? <EmptyState title="No vendors" message="No vendors match your filters." />
            : (
              <div className="overflow-x-auto">
                <table className="table-base">
                  <thead>
                    <tr>
                      <th>Company</th>
                      <th>GST</th>
                      <th>Reg ID</th>
                      <th>Email</th>
                      <th>Status</th>
                      <th>Compliant</th>
                      <th>Registered</th>
                    </tr>
                  </thead>
                  <tbody>
                    {data.map((v) => (
                      <tr key={v.id}>
                        <td>
                          <Link to={`/vendors/${v.id}`} className="font-medium text-brand-600 hover:underline">
                            {v.companyName}
                          </Link>
                        </td>
                        <td><code className="text-xs">{v.gstNumber}</code></td>
                        <td>{v.registrationId}</td>
                        <td className="text-slate-500">{v.contactEmail}</td>
                        <td><StatusBadge status={v.status} /></td>
                        <td>{v.isCompliant ? <span className="badge-success">Yes</span> : <span className="badge-danger">No</span>}</td>
                        <td className="text-slate-500">{formatDate(v.registeredAt)}</td>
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
