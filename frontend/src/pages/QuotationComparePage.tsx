import { useEffect, useState } from 'react';
import { useNavigate, useParams } from 'react-router-dom';
import { Award, RefreshCw, Settings, Star } from 'lucide-react';
import toast from 'react-hot-toast';
import {
  BarChart, Bar, XAxis, YAxis, Tooltip, ResponsiveContainer, CartesianGrid, Legend,
} from 'recharts';
import { evaluationService } from '../services/evaluationService';
import { quotationService } from '../services/quotationService';
import { rfqService } from '../services/rfqService';
import { awardService } from '../services/awardService';
import { exportService, downloadBlob } from '../services/exportService';
import type { Quotation, QuotationComparison, QuotationEvaluation, RFQ } from '../types';
import { PageLoader } from '../components/common/LoadingSpinner';
import { Modal } from '../components/common/Modal';
import { useAuth } from '../context/AuthContext';
import { formatCurrency } from '../utils/formatters';

export default function QuotationComparePage() {
  const { id } = useParams();
  const rfqId = Number(id);
  const navigate = useNavigate();
  const { hasRole } = useAuth();

  const [rfq, setRfq] = useState<RFQ | null>(null);
  const [quotations, setQuotations] = useState<Quotation[]>([]);
  const [comparison, setComparison] = useState<QuotationComparison | null>(null);
  const [loading, setLoading] = useState(true);

  const [evalQuotation, setEvalQuotation] = useState<Quotation | null>(null);
  const [evalForm, setEvalForm] = useState({
    priceScore: 80, qualityScore: 80, deliveryScore: 80, complianceScore: 80, comments: '',
  });

  const [showWeights, setShowWeights] = useState(false);
  const [weights, setWeights] = useState({ priceWeight: 0.4, qualityWeight: 0.3, deliveryWeight: 0.2, complianceWeight: 0.1 });

  const [awardOpen, setAwardOpen] = useState(false);
  const [awardForVendorId, setAwardForVendorId] = useState<number | null>(null);
  const [awardReason, setAwardReason] = useState('');

  async function load() {
    setLoading(true);
    try {
      const [r, qs, comp] = await Promise.all([
        rfqService.getById(rfqId),
        quotationService.byRFQ(rfqId),
        evaluationService.comparison(rfqId).catch(() => null),
      ]);
      setRfq(r); setQuotations(qs); setComparison(comp);
      if (comp?.weights) setWeights({
        priceWeight: comp.weights.priceWeight,
        qualityWeight: comp.weights.qualityWeight,
        deliveryWeight: comp.weights.deliveryWeight,
        complianceWeight: comp.weights.complianceWeight,
      });
    } finally { setLoading(false); }
  }
  useEffect(() => { load(); /* eslint-disable-next-line */ }, [id]);

  async function evaluate() {
    if (!evalQuotation) return;
    if (!evalForm.comments.trim()) { toast.error('Comments are required'); return; }
    await evaluationService.evaluate({ quotationId: evalQuotation.id, ...evalForm });
    toast.success('Evaluation saved');
    setEvalQuotation(null);
    load();
  }
  async function saveWeights() {
    const sum = weights.priceWeight + weights.qualityWeight + weights.deliveryWeight + weights.complianceWeight;
    if (Math.abs(sum - 1) > 0.001) { toast.error('Weights must sum to 1.0'); return; }
    await evaluationService.setWeights(rfqId, weights);
    toast.success('Weights updated and scores recalculated');
    setShowWeights(false);
    load();
  }
  async function recalc() {
    await evaluationService.recalc(rfqId);
    toast.success('Scores recalculated');
    load();
  }
  async function award() {
    if (!awardForVendorId || !awardReason.trim()) { toast.error('Reason required'); return; }
    const q = quotations.find((x) => x.vendorId === awardForVendorId);
    if (!q) return;
    await awardService.award({ rfqId, vendorId: awardForVendorId, quotationId: q.id, awardReason });
    toast.success('RFQ awarded');
    setAwardOpen(false); setAwardForVendorId(null); setAwardReason('');
    navigate(`/rfqs/${rfqId}`);
  }
  async function exportPdf() {
    const r = await exportService.rfqComparison(rfqId);
    downloadBlob(r.data, `rfq-${rfq?.rfqNumber}-comparison.pdf`, 'application/pdf');
  }

  if (loading) return <PageLoader />;
  if (!rfq) return <p>RFQ not found</p>;

  const evalsByQ: Record<number, QuotationEvaluation> = {};
  comparison?.evaluations.forEach((e) => { evalsByQ[e.quotationId] = e; });

  const chartData = (comparison?.evaluations ?? [])
    .slice()
    .sort((a, b) => a.rank - b.rank)
    .map((e) => ({
      vendor: e.vendorName,
      total: Number(e.totalWeightedScore.toFixed(2)),
      price: e.priceScore,
      quality: e.qualityScore,
      delivery: e.deliveryScore,
      compliance: e.complianceScore,
    }));

  return (
    <div className="space-y-4">
      <div className="flex items-start justify-between gap-3 flex-wrap">
        <div>
          <button onClick={() => navigate(-1)} className="text-sm text-brand-600 hover:underline mb-1">← Back</button>
          <h1 className="text-2xl font-bold">Compare Quotations</h1>
          <p className="text-slate-500 text-sm"><code>{rfq.rfqNumber}</code> — {rfq.title}</p>
        </div>
        <div className="flex flex-wrap gap-2">
          <button onClick={() => setShowWeights(true)} className="btn-secondary"><Settings size={14} /> Weights</button>
          <button onClick={recalc} className="btn-secondary"><RefreshCw size={14} /> Recalculate</button>
          <button onClick={exportPdf} className="btn-secondary">Export PDF</button>
        </div>
      </div>

      <div className="card overflow-hidden">
        <div className="card-header"><h2 className="font-semibold">Quotation Matrix</h2></div>
        <div className="overflow-x-auto">
          <table className="table-base">
            <thead>
              <tr>
                <th>Vendor</th><th>Total Price</th><th>Tax</th><th>Grand Total</th><th>Days</th>
                <th>Price</th><th>Quality</th><th>Delivery</th><th>Compliance</th>
                <th>Weighted</th><th>Rank</th><th>Action</th>
              </tr>
            </thead>
            <tbody>
              {quotations.map((q) => {
                const e = evalsByQ[q.id];
                const isLowest = comparison?.lowestBidVendorId === q.vendorId;
                const isBest = comparison?.highestScoringVendorId === q.vendorId;
                return (
                  <tr key={q.id} className={isBest ? 'bg-emerald-50/50 dark:bg-emerald-900/10' : ''}>
                    <td className="font-medium">
                      {q.vendorName}
                      {isLowest && <span className="ml-2 badge-info">Lowest Bid</span>}
                      {isBest && <span className="ml-1 badge-success">Top Score</span>}
                    </td>
                    <td>{formatCurrency(q.totalPrice, q.currency)}</td>
                    <td>{formatCurrency(q.taxAmount, q.currency)}</td>
                    <td className="font-semibold">{formatCurrency(q.grandTotal, q.currency)}</td>
                    <td>{q.deliveryDays}</td>
                    <td>{e?.priceScore?.toFixed(1) ?? '—'}</td>
                    <td>{e?.qualityScore?.toFixed(1) ?? '—'}</td>
                    <td>{e?.deliveryScore?.toFixed(1) ?? '—'}</td>
                    <td>{e?.complianceScore?.toFixed(1) ?? '—'}</td>
                    <td className="font-semibold">{e?.totalWeightedScore?.toFixed(2) ?? '—'}</td>
                    <td>{e?.rank ?? '—'}</td>
                    <td>
                      <div className="flex gap-1">
                        <button className="btn-secondary px-2 py-1 text-xs"
                          onClick={() => { setEvalQuotation(q); if (e) setEvalForm({
                            priceScore: e.priceScore, qualityScore: e.qualityScore,
                            deliveryScore: e.deliveryScore, complianceScore: e.complianceScore,
                            comments: e.comments,
                          }); }}>
                          <Star size={12} /> Score
                        </button>
                        {hasRole('PROCUREMENT_MANAGER') && rfq.status === 'OPEN' && (
                          <button className="btn-success px-2 py-1 text-xs"
                            onClick={() => { setAwardForVendorId(q.vendorId); setAwardOpen(true); }}>
                            <Award size={12} /> Award
                          </button>
                        )}
                      </div>
                    </td>
                  </tr>
                );
              })}
            </tbody>
          </table>
        </div>
      </div>

      {chartData.length > 0 && (
        <div className="card">
          <div className="card-header"><h2 className="font-semibold">Score Comparison</h2></div>
          <div className="card-body" style={{ width: '100%', height: 320 }}>
            <ResponsiveContainer>
              <BarChart data={chartData}>
                <CartesianGrid strokeDasharray="3 3" />
                <XAxis dataKey="vendor" />
                <YAxis domain={[0, 100]} />
                <Tooltip />
                <Legend />
                <Bar dataKey="price" fill="#3b82f6" />
                <Bar dataKey="quality" fill="#8b5cf6" />
                <Bar dataKey="delivery" fill="#10b981" />
                <Bar dataKey="compliance" fill="#f59e0b" />
                <Bar dataKey="total" fill="#ef4444" />
              </BarChart>
            </ResponsiveContainer>
          </div>
        </div>
      )}

      <Modal open={!!evalQuotation} onClose={() => setEvalQuotation(null)}
        title={`Score: ${evalQuotation?.vendorName}`}
        footer={<>
          <button onClick={() => setEvalQuotation(null)} className="btn-secondary">Cancel</button>
          <button onClick={evaluate} className="btn-primary">Save Evaluation</button>
        </>}>
        <div className="space-y-3">
          {(['priceScore', 'qualityScore', 'deliveryScore', 'complianceScore'] as const).map((k) => (
            <div key={k}>
              <label className="label flex justify-between">
                <span>{k.replace('Score', '').replace(/^./, (c) => c.toUpperCase())} Score</span>
                <span className="font-bold">{evalForm[k]}</span>
              </label>
              <input type="range" min={0} max={100} className="w-full" value={evalForm[k]}
                onChange={(e) => setEvalForm((p) => ({ ...p, [k]: Number(e.target.value) }))} />
            </div>
          ))}
          <div>
            <label className="label">Comments *</label>
            <textarea className="input min-h-[80px]" value={evalForm.comments}
              onChange={(e) => setEvalForm((p) => ({ ...p, comments: e.target.value }))} />
          </div>
        </div>
      </Modal>

      <Modal open={showWeights} onClose={() => setShowWeights(false)} title="Evaluation Weights"
        footer={<>
          <button onClick={() => setShowWeights(false)} className="btn-secondary">Cancel</button>
          <button onClick={saveWeights} className="btn-primary">Save</button>
        </>}>
        <p className="text-sm text-slate-500 mb-3">All weights must sum to <b>1.0</b>.</p>
        <div className="grid grid-cols-2 gap-3">
          {(['priceWeight', 'qualityWeight', 'deliveryWeight', 'complianceWeight'] as const).map((k) => (
            <div key={k}>
              <label className="label">{k.replace('Weight', '').replace(/^./, (c) => c.toUpperCase())}</label>
              <input type="number" min={0} max={1} step={0.05} className="input" value={weights[k]}
                onChange={(e) => setWeights((p) => ({ ...p, [k]: Number(e.target.value) }))} />
            </div>
          ))}
        </div>
        <p className="mt-3 text-sm">
          Sum: <b>{(weights.priceWeight + weights.qualityWeight + weights.deliveryWeight + weights.complianceWeight).toFixed(2)}</b>
        </p>
      </Modal>

      <Modal open={awardOpen} onClose={() => setAwardOpen(false)} title="Award RFQ"
        footer={<>
          <button onClick={() => setAwardOpen(false)} className="btn-secondary">Cancel</button>
          <button onClick={award} className="btn-success">Confirm Award</button>
        </>}>
        <p className="text-sm text-slate-500 mb-3">
          Award this RFQ to <b>{quotations.find((q) => q.vendorId === awardForVendorId)?.vendorName}</b>.
        </p>
        <label className="label">Reason / Justification *</label>
        <textarea className="input min-h-[100px]" value={awardReason}
          onChange={(e) => setAwardReason(e.target.value)} />
      </Modal>
    </div>
  );
}
