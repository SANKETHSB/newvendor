import { useEffect, useState } from 'react';
import { useNavigate, useParams } from 'react-router-dom';
import { Download } from 'lucide-react';
import toast from 'react-hot-toast';
import { purchaseOrderService } from '../services/purchaseOrderService';
import type { POStatus, PurchaseOrder } from '../types';
import { PageLoader } from '../components/common/LoadingSpinner';
import { StatusBadge } from '../components/common/Badge';
import { useAuth } from '../context/AuthContext';
import { formatCurrency, formatDate } from '../utils/formatters';

const STATUSES: POStatus[] = ['GENERATED', 'APPROVED', 'SENT', 'RECEIVED', 'CLOSED'];

export default function PurchaseOrderDetailPage() {
  const { id } = useParams();
  const navigate = useNavigate();
  const { hasRole } = useAuth();
  const [po, setPo] = useState<PurchaseOrder | null>(null);
  const [loading, setLoading] = useState(true);
  const [newStatus, setNewStatus] = useState<POStatus | ''>('');
  const [busy, setBusy] = useState(false);

  async function load() {
    setLoading(true);
    try {
      const p = await purchaseOrderService.getById(Number(id));
      setPo(p); setNewStatus(p.status);
    } finally { setLoading(false); }
  }
  useEffect(() => { load(); /* eslint-disable-next-line */ }, [id]);

  async function updateStatus() {
    if (!po || !newStatus || newStatus === po.status) return;
    setBusy(true);
    try {
      const u = await purchaseOrderService.updateStatus(po.id, newStatus);
      setPo(u);
      toast.success('Status updated');
    } finally { setBusy(false); }
  }

  async function downloadPdf() {
    if (!po) return;
    const r = await purchaseOrderService.download(po.id);
    const url = URL.createObjectURL(new Blob([r.data], { type: 'application/pdf' }));
    const a = document.createElement('a');
    a.href = url; a.download = `${po.poNumber}.pdf`; a.click();
    URL.revokeObjectURL(url);
  }

  if (loading) return <PageLoader />;
  if (!po) return <p>PO not found</p>;
  const canChange = hasRole('PROCUREMENT_MANAGER', 'VENDOR');

  return (
    <div className="space-y-4">
      <div className="flex justify-between items-start gap-3 flex-wrap">
        <div>
          <button onClick={() => navigate(-1)} className="text-sm text-brand-600 hover:underline mb-1">← Back</button>
          <h1 className="text-2xl font-bold">{po.poNumber}</h1>
          <p className="text-slate-500 text-sm">{po.rfqTitle} • {po.vendorName}</p>
          <div className="mt-1"><StatusBadge status={po.status} /></div>
        </div>
        <button onClick={downloadPdf} className="btn-secondary"><Download size={16} /> Download PDF</button>
      </div>

      <div className="grid md:grid-cols-3 gap-4">
        <div className="card md:col-span-2">
          <div className="card-header"><h2 className="font-semibold">Line Items</h2></div>
          <div className="overflow-x-auto">
            <table className="table-base">
              <thead><tr><th>Item</th><th>Qty</th><th>Unit Price</th><th>Line Total</th></tr></thead>
              <tbody>
                {po.lineItems.map((li, i) => (
                  <tr key={li.id ?? i}>
                    <td className="font-medium">{li.itemName}</td>
                    <td>{li.quantity}</td>
                    <td>{formatCurrency(li.unitPrice, po.currency)}</td>
                    <td className="font-semibold">{formatCurrency(li.lineTotal, po.currency)}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>

        <div className="space-y-4">
          <div className="card">
            <div className="card-body text-sm space-y-1">
              <div className="flex justify-between"><span className="text-slate-500">Delivery</span><span>{formatDate(po.deliveryDate)}</span></div>
              <div className="flex justify-between"><span className="text-slate-500">Created</span><span>{formatDate(po.createdAt)}</span></div>
              <div className="flex justify-between"><span className="text-slate-500">By</span><span>{po.createdByName}</span></div>
              <hr className="my-2" />
              <div className="flex justify-between font-bold text-lg">
                <span>Total</span><span>{formatCurrency(po.totalAmount, po.currency)}</span>
              </div>
            </div>
          </div>

          {canChange && (
            <div className="card">
              <div className="card-header"><h2 className="font-semibold">Update Status</h2></div>
              <div className="card-body space-y-2">
                <select className="input" value={newStatus} onChange={(e) => setNewStatus(e.target.value as POStatus)}>
                  {STATUSES.map((s) => <option key={s} value={s}>{s}</option>)}
                </select>
                <button onClick={updateStatus} disabled={busy || newStatus === po.status} className="btn-primary w-full">
                  {busy ? 'Updating…' : 'Update Status'}
                </button>
              </div>
            </div>
          )}
        </div>
      </div>
    </div>
  );
}
