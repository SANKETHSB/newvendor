import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { quotationService } from '../services/quotationService';
import type { Quotation } from '../types';
import { PageLoader } from '../components/common/LoadingSpinner';
import { EmptyState } from '../components/common/EmptyState';
import { StatusBadge } from '../components/common/Badge';
import { formatCurrency, formatDateTime } from '../utils/formatters';

export default function QuotationListPage() {
  const [data, setData] = useState<Quotation[]>([]);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    quotationService.mine().then(setData).finally(() => setLoading(false));
  }, []);

  if (loading) return <PageLoader />;
  return (
    <div className="space-y-4">
      <div>
        <h1 className="text-2xl font-bold">My Quotations</h1>
        <p className="text-slate-500 text-sm">Quotations submitted by your organization.</p>
      </div>
      {data.length === 0
        ? <EmptyState title="No quotations" message="You have not submitted any quotations yet." />
        : (
          <div className="card overflow-hidden">
            <div className="overflow-x-auto">
              <table className="table-base">
                <thead>
                  <tr><th>RFQ</th><th>Total</th><th>Tax</th><th>Grand Total</th><th>Status</th><th>Submitted</th></tr>
                </thead>
                <tbody>
                  {data.map((q) => (
                    <tr key={q.id}>
                      <td>
                        <Link to={`/rfqs/${q.rfqId}`} className="font-medium text-brand-600 hover:underline">
                          {q.rfqNumber}
                        </Link>
                        <div className="text-xs text-slate-500">{q.rfqTitle}</div>
                      </td>
                      <td>{formatCurrency(q.totalPrice, q.currency)}</td>
                      <td>{formatCurrency(q.taxAmount, q.currency)}</td>
                      <td className="font-semibold">{formatCurrency(q.grandTotal, q.currency)}</td>
                      <td><StatusBadge status={q.status} /></td>
                      <td className="text-slate-500">{formatDateTime(q.submittedAt)}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </div>
        )}
    </div>
  );
}
