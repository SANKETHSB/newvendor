import { useEffect, useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import { Edit, Award, BarChart3 } from 'lucide-react';
import { rfqService } from '../services/rfqService';
import { quotationService } from '../services/quotationService';
import { awardService } from '../services/awardService';
import type { Quotation, RFQ, RFQAward } from '../types';
import { PageLoader } from '../components/common/LoadingSpinner';
import { StatusBadge } from '../components/common/Badge';
import { useAuth } from '../context/AuthContext';
import { formatCurrency, formatDateTime } from '../utils/formatters';

export default function RFQDetailPage() {
  const { id } = useParams();
  const navigate = useNavigate();
  const { hasRole } = useAuth();
  const [rfq, setRfq] = useState<RFQ | null>(null);
  const [quotations, setQuotations] = useState<Quotation[]>([]);
  const [award, setAward] = useState<RFQAward | null>(null);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    async function load() {
      try {
        const r = await rfqService.getById(Number(id));
        setRfq(r);
        if (hasRole('PROCUREMENT_MANAGER', 'ADMIN')) {
          const qs = await quotationService.byRFQ(r.id).catch(() => []);
          setQuotations(qs);
        }
        if (r.status === 'AWARDED') {
          const a = await awardService.byRFQ(r.id).catch(() => null);
          setAward(a);
        }
      } finally { setLoading(false); }
    }
    load();
  }, [id, hasRole]);

  if (loading) return <PageLoader />;
  if (!rfq) return <p>RFQ not found</p>;

  const canEdit = hasRole('PROCUREMENT_MANAGER') && rfq.status === 'OPEN';
  const canSubmit = hasRole('VENDOR') && rfq.status === 'OPEN' && new Date(rfq.deadline) > new Date();
  const canCompare = hasRole('PROCUREMENT_MANAGER') && quotations.length > 0;

  return (
    <div className="space-y-4">
      <div className="flex items-start justify-between gap-3">
        <div>
          <button onClick={() => navigate(-1)} className="text-sm text-brand-600 hover:underline mb-1">← Back</button>
          <h1 className="text-2xl font-bold">{rfq.title}</h1>
          <div className="flex items-center gap-2 mt-1 text-sm text-slate-500">
            <code>{rfq.rfqNumber}</code>
            <span>•</span>
            <StatusBadge status={rfq.status} />
            <span>•</span>
            <span>Rev #{rfq.revisionNumber}</span>
          </div>
        </div>
        <div className="flex flex-wrap gap-2">
          {canEdit && <Link to={`/rfqs/${rfq.id}/edit`} className="btn-secondary"><Edit size={14} /> Edit</Link>}
          {canSubmit && <Link to={`/rfqs/${rfq.id}/submit-quotation`} className="btn-primary">Submit Quotation</Link>}
          {canCompare && <Link to={`/rfqs/${rfq.id}/compare`} className="btn-primary"><BarChart3 size={14} /> Compare</Link>}
        </div>
      </div>

      <div className="grid lg:grid-cols-3 gap-4">
        <div className="card lg:col-span-2">
          <div className="card-header"><h2 className="font-semibold">Overview</h2></div>
          <div className="card-body space-y-3 text-sm">
            <div><span className="text-slate-500">Description: </span>{rfq.description || '—'}</div>
            <div><span className="text-slate-500">Deadline: </span>{formatDateTime(rfq.deadline)}</div>
            <div><span className="text-slate-500">Created: </span>{formatDateTime(rfq.createdAt)} by {rfq.createdByName}</div>
            <div>
              <h3 className="font-semibold mt-4 mb-2">Line Items</h3>
              <table className="table-base">
                <thead><tr><th>Item</th><th>Description</th><th>Qty</th><th>Unit</th></tr></thead>
                <tbody>
                  {rfq.lineItems.map((li) => (
                    <tr key={li.id}>
                      <td className="font-medium">{li.itemName}</td>
                      <td className="text-slate-500">{li.itemDescription}</td>
                      <td>{li.quantity}</td>
                      <td>{li.unit ?? '-'}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </div>
        </div>

        <div className="space-y-4">
          <div className="card">
            <div className="card-header"><h2 className="font-semibold">Invited Vendors</h2></div>
            <div className="card-body">
              <ul className="space-y-2">
                {rfq.invitedVendors.map((v) => (
                  <li key={v.id} className="flex items-center justify-between text-sm">
                    <span>{v.companyName}</span>
                    <StatusBadge status={v.status} />
                  </li>
                ))}
              </ul>
            </div>
          </div>

          {award && (
            <div className="card border-emerald-300 dark:border-emerald-700">
              <div className="card-header bg-emerald-50 dark:bg-emerald-900/20">
                <h2 className="font-semibold flex items-center gap-2"><Award size={16} /> Awarded</h2>
              </div>
              <div className="card-body text-sm space-y-1">
                <div><span className="text-slate-500">Vendor: </span><b>{award.vendorName}</b></div>
                <div><span className="text-slate-500">Amount: </span>{formatCurrency(award.awardedAmount)}</div>
                <div><span className="text-slate-500">By: </span>{award.awardedByName}</div>
                <div className="pt-2 text-slate-600 dark:text-slate-400">{award.awardReason}</div>
              </div>
            </div>
          )}
        </div>
      </div>

      {hasRole('PROCUREMENT_MANAGER', 'ADMIN') && (
        <div className="card">
          <div className="card-header flex items-center justify-between">
            <h2 className="font-semibold">Submitted Quotations ({quotations.length})</h2>
          </div>
          <div className="card-body p-0">
            {quotations.length === 0
              ? <p className="p-6 text-sm text-slate-500">No quotations yet.</p>
              : (
                <table className="table-base">
                  <thead>
                    <tr>
                      <th>Vendor</th><th>Total</th><th>Tax</th><th>Grand Total</th>
                      <th>Delivery (days)</th><th>Status</th><th>Submitted</th>
                    </tr>
                  </thead>
                  <tbody>
                    {quotations.map((q) => (
                      <tr key={q.id}>
                        <td className="font-medium">{q.vendorName}</td>
                        <td>{formatCurrency(q.totalPrice, q.currency)}</td>
                        <td>{formatCurrency(q.taxAmount, q.currency)}</td>
                        <td className="font-semibold">{formatCurrency(q.grandTotal, q.currency)}</td>
                        <td>{q.deliveryDays}</td>
                        <td><StatusBadge status={q.status} /></td>
                        <td className="text-slate-500">{formatDateTime(q.submittedAt)}</td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              )}
          </div>
        </div>
      )}
    </div>
  );
}
