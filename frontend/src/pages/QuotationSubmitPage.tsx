import { useEffect, useState, type FormEvent } from 'react';
import { useNavigate, useParams } from 'react-router-dom';
import toast from 'react-hot-toast';
import { rfqService } from '../services/rfqService';
import { quotationService } from '../services/quotationService';
import type { RFQ } from '../types';
import { PageLoader } from '../components/common/LoadingSpinner';
import { formatCurrency } from '../utils/formatters';

interface LineForm {
  rfqLineItemId: number;
  itemName: string;
  quantity: number;
  unitPrice: number;
}

export default function QuotationSubmitPage() {
  const { rfqId } = useParams();
  const navigate = useNavigate();
  const [rfq, setRfq] = useState<RFQ | null>(null);
  const [items, setItems] = useState<LineForm[]>([]);
  const [currency, setCurrency] = useState('INR');
  const [taxAmount, setTaxAmount] = useState(0);
  const [deliveryDays, setDeliveryDays] = useState(7);
  const [terms, setTerms] = useState('');
  const [busy, setBusy] = useState(false);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    async function load() {
      try {
        const r = await rfqService.getById(Number(rfqId));
        setRfq(r);
        setItems(r.lineItems.map((li) => ({
          rfqLineItemId: li.id!, itemName: li.itemName,
          quantity: li.quantity, unitPrice: 0,
        })));
      } finally { setLoading(false); }
    }
    load();
  }, [rfqId]);

  function updateItem(i: number, patch: Partial<LineForm>) {
    setItems((p) => p.map((it, idx) => (idx === i ? { ...it, ...patch } : it)));
  }

  const subtotal = items.reduce((s, it) => s + (it.unitPrice * it.quantity), 0);
  const grandTotal = subtotal + Number(taxAmount || 0);

  async function onSubmit(e: FormEvent) {
    e.preventDefault();
    if (!rfq) return;
    setBusy(true);
    try {
      await quotationService.submit({
        rfqId: rfq.id,
        totalPrice: subtotal,
        currency,
        taxAmount,
        deliveryDays,
        termsAndConditions: terms,
        lineItems: items.map((it) => ({
          rfqLineItemId: it.rfqLineItemId,
          unitPrice: it.unitPrice,
          quantity: it.quantity,
        })),
      });
      toast.success('Quotation submitted');
      navigate('/quotations');
    } finally { setBusy(false); }
  }

  if (loading) return <PageLoader />;
  if (!rfq) return <p>RFQ not found</p>;

  return (
    <form onSubmit={onSubmit} className="space-y-4 max-w-5xl">
      <div>
        <button type="button" onClick={() => navigate(-1)} className="text-sm text-brand-600 hover:underline mb-1">← Back</button>
        <h1 className="text-2xl font-bold">Submit Quotation</h1>
        <p className="text-slate-500 text-sm">RFQ <code>{rfq.rfqNumber}</code> — {rfq.title}</p>
      </div>

      <div className="card">
        <div className="card-header"><h2 className="font-semibold">Line Items Pricing</h2></div>
        <div className="card-body p-0 overflow-x-auto">
          <table className="table-base">
            <thead>
              <tr><th>Item</th><th>Qty</th><th>Unit Price *</th><th>Line Total</th></tr>
            </thead>
            <tbody>
              {items.map((it, i) => (
                <tr key={it.rfqLineItemId}>
                  <td className="font-medium">{it.itemName}</td>
                  <td>{it.quantity}</td>
                  <td>
                    <input
                      type="number" min={0.01} step="0.01" required className="input"
                      value={it.unitPrice}
                      onChange={(e) => updateItem(i, { unitPrice: Number(e.target.value) })}
                    />
                  </td>
                  <td>{formatCurrency(it.unitPrice * it.quantity, currency)}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>

      <div className="grid md:grid-cols-2 gap-4">
        <div className="card">
          <div className="card-body grid grid-cols-2 gap-4">
            <div>
              <label className="label">Currency *</label>
              <select className="input" value={currency} onChange={(e) => setCurrency(e.target.value)}>
                <option>INR</option><option>USD</option><option>EUR</option><option>GBP</option>
              </select>
            </div>
            <div>
              <label className="label">Tax Amount</label>
              <input type="number" min={0} step="0.01" className="input"
                value={taxAmount} onChange={(e) => setTaxAmount(Number(e.target.value))} />
            </div>
            <div>
              <label className="label">Delivery (days)</label>
              <input type="number" min={1} className="input"
                value={deliveryDays} onChange={(e) => setDeliveryDays(Number(e.target.value))} />
            </div>
            <div className="col-span-2">
              <label className="label">Terms & Conditions</label>
              <textarea className="input min-h-[80px]" value={terms} onChange={(e) => setTerms(e.target.value)} />
            </div>
          </div>
        </div>

        <div className="card">
          <div className="card-body">
            <h2 className="font-semibold mb-3">Summary</h2>
            <div className="space-y-1 text-sm">
              <div className="flex justify-between"><span className="text-slate-500">Subtotal</span><span>{formatCurrency(subtotal, currency)}</span></div>
              <div className="flex justify-between"><span className="text-slate-500">Tax</span><span>{formatCurrency(taxAmount, currency)}</span></div>
              <hr className="my-2" />
              <div className="flex justify-between font-bold text-lg">
                <span>Grand Total</span>
                <span>{formatCurrency(grandTotal, currency)}</span>
              </div>
            </div>
          </div>
        </div>
      </div>

      <div className="flex justify-end gap-2">
        <button type="button" onClick={() => navigate(-1)} className="btn-secondary">Cancel</button>
        <button type="submit" disabled={busy} className="btn-primary">{busy ? 'Submitting…' : 'Submit Quotation'}</button>
      </div>
    </form>
  );
}
