import { useEffect, useState } from 'react';
import { Download } from 'lucide-react';
import toast from 'react-hot-toast';
import { Link } from 'react-router-dom';
import { purchaseOrderService } from '../services/purchaseOrderService';
import { exportService, downloadBlob } from '../services/exportService';
import type { POStatus, PurchaseOrder } from '../types';
import { Pagination } from '../components/common/Pagination';
import { StatusBadge } from '../components/common/Badge';
import { PageLoader } from '../components/common/LoadingSpinner';
import { EmptyState } from '../components/common/EmptyState';
import { useAuth } from '../context/AuthContext';
import { formatCurrency, formatDate } from '../utils/formatters';

const STATUSES: POStatus[] = ['GENERATED', 'APPROVED', 'SENT', 'RECEIVED', 'CLOSED'];

export default function PurchaseOrderListPage() {
  const { hasRole, vendorId } = useAuth();
  const isVendor = hasRole('VENDOR');
  const [data, setData] = useState<PurchaseOrder[]>([]);
  const [page, setPage] = useState(0);
  const [totalPages, setTotalPages] = useState(0);
  const [status, setStatus] = useState<POStatus | ''>('');
  const [loading, setLoading] = useState(true);

  async function load() {
    setLoading(true);
    try {
      if (isVendor && vendorId) {
        const list = await purchaseOrderService.byVendor(vendorId);
        setData(list); setTotalPages(1);
      } else {
        const r = await purchaseOrderService.getAll(status || undefined, page);
        setData(r.content); setTotalPages(r.totalPages);
      }
    } finally { setLoading(false); }
  }
  useEffect(() => { load(); /* eslint-disable-next-line */ }, [page, status]);

  async function exportCsv() {
    const r = await exportService.purchaseOrders();
    downloadBlob(r.data, 'purchase-orders.csv', 'text/csv');
    toast.success('CSV downloaded');
  }

  return (
    <div className="space-y-4">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h1 className="text-2xl font-bold">Purchase Orders</h1>
          <p className="text-slate-500 text-sm">{isVendor ? 'POs assigned to your organization.' : 'All purchase orders.'}</p>
        </div>
        {!isVendor && <button onClick={exportCsv} className="btn-secondary"><Download size={16} /> CSV</button>}
      </div>

      {!isVendor && (
        <div className="card">
          <div className="card-body flex gap-3 items-end">
            <div>
              <label className="label">Status</label>
              <select className="input" value={status}
                onChange={(e) => { setPage(0); setStatus(e.target.value as POStatus | ''); }}>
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
            ? <EmptyState title="No purchase orders" />
            : (
              <div className="overflow-x-auto">
                <table className="table-base">
                  <thead>
                    <tr><th>PO #</th><th>RFQ</th><th>Vendor</th><th>Total</th>
                      <th>Delivery</th><th>Status</th><th>Created</th></tr>
                  </thead>
                  <tbody>
                    {data.map((p) => (
                      <tr key={p.id}>
                        <td>
                          <Link to={`/purchase-orders/${p.id}`} className="font-medium text-brand-600 hover:underline">
                            {p.poNumber}
                          </Link>
                        </td>
                        <td className="text-slate-500">{p.rfqTitle}</td>
                        <td>{p.vendorName}</td>
                        <td className="font-semibold">{formatCurrency(p.totalAmount, p.currency)}</td>
                        <td>{formatDate(p.deliveryDate)}</td>
                        <td><StatusBadge status={p.status} /></td>
                        <td className="text-slate-500">{formatDate(p.createdAt)}</td>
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
