import { useEffect, useState } from 'react';
import { useNavigate, useParams } from 'react-router-dom';
import { Check, FileUp, X, Download, FileBadge } from 'lucide-react';
import toast from 'react-hot-toast';
import { vendorService, type ApprovalHistoryEntry } from '../services/vendorService';
import { complianceService } from '../services/complianceService';
import type { ComplianceDocument, Vendor } from '../types';
import { Modal } from '../components/common/Modal';
import { StatusBadge } from '../components/common/Badge';
import { PageLoader } from '../components/common/LoadingSpinner';
import { useAuth } from '../context/AuthContext';
import { formatDate, formatDateTime } from '../utils/formatters';

export default function VendorDetailPage() {
  const { id } = useParams();
  const navigate = useNavigate();
  const { hasRole, vendorId } = useAuth();

  const [vendor, setVendor] = useState<Vendor | null>(null);
  const [docs, setDocs] = useState<ComplianceDocument[]>([]);
  const [history, setHistory] = useState<ApprovalHistoryEntry[]>([]);
  const [loading, setLoading] = useState(true);

  const [showApprove, setShowApprove] = useState(false);
  const [showReject, setShowReject] = useState(false);
  const [showUpload, setShowUpload] = useState(false);
  const [comments, setComments] = useState('');

  // Upload form state
  const [file, setFile] = useState<File | null>(null);
  const [docName, setDocName] = useState('');
  const [issueDate, setIssueDate] = useState('');
  const [expiryDate, setExpiryDate] = useState('');
  const [uploading, setUploading] = useState(false);

  const isMe = id === 'me';
  const numericId = isMe ? vendorId : Number(id);

  const canSeeHistory = hasRole('ADMIN', 'PROCUREMENT_MANAGER', 'COMPLIANCE_OFFICER');

  async function load() {
    setLoading(true);
    try {
      const v = isMe ? await vendorService.getMine() : await vendorService.getById(Number(id));
      setVendor(v);
      const list = await complianceService.list(v.id);
      setDocs(list);
      if (canSeeHistory) {
        try {
          setHistory(await vendorService.approvalHistory(v.id));
        } catch {
          setHistory([]);
        }
      }
    } finally { setLoading(false); }
  }
  useEffect(() => { if (numericId !== null) load(); /* eslint-disable-next-line */ }, [id]);

  async function approve() {
    if (!vendor || !comments.trim()) return;
    await vendorService.approve(vendor.id, comments);
    toast.success('Vendor approved');
    setShowApprove(false); setComments(''); load();
  }
  async function reject() {
    if (!vendor || !comments.trim()) return;
    await vendorService.reject(vendor.id, comments);
    toast.success('Vendor rejected');
    setShowReject(false); setComments(''); load();
  }

  async function upload() {
    if (!vendor || !file || !docName || !issueDate || !expiryDate) {
      toast.error('Fill all fields'); return;
    }
    setUploading(true);
    try {
      await complianceService.upload(vendor.id, file, docName, issueDate, expiryDate);
      toast.success('Document uploaded');
      setShowUpload(false);
      setFile(null); setDocName(''); setIssueDate(''); setExpiryDate('');
      load();
    } finally { setUploading(false); }
  }

  async function download(doc: ComplianceDocument) {
    if (!vendor) return;
    const r = await complianceService.download(vendor.id, doc.id);
    const blob = new Blob([r.data]);
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url; a.download = doc.documentName; a.click();
    URL.revokeObjectURL(url);
  }

  if (loading) return <PageLoader />;
  if (!vendor) return <p>Vendor not found</p>;

  const canApprove = hasRole('ADMIN') && vendor.status === 'PENDING_APPROVAL';
  const canUpload = hasRole('VENDOR') ? vendor.id === vendorId : hasRole('ADMIN');

  return (
    <div className="space-y-4">
      <div className="flex items-start justify-between gap-3">
        <div>
          <button onClick={() => navigate(-1)} className="text-sm text-brand-600 hover:underline mb-1">← Back</button>
          <h1 className="text-2xl font-bold">{vendor.companyName}</h1>
          <div className="flex items-center gap-2 mt-1">
            <StatusBadge status={vendor.status} />
            {vendor.isCompliant
              ? <span className="badge-success">Compliant</span>
              : <span className="badge-danger">Non-Compliant</span>}
          </div>
        </div>
        {canApprove && (
          <div className="flex gap-2">
            <button onClick={() => setShowApprove(true)} className="btn-success"><Check size={16} /> Approve</button>
            <button onClick={() => setShowReject(true)} className="btn-danger"><X size={16} /> Reject</button>
          </div>
        )}
      </div>

      <div className="grid md:grid-cols-2 gap-4">
        <div className="card">
          <div className="card-header"><h2 className="font-semibold">Company Info</h2></div>
          <div className="card-body space-y-2 text-sm">
            <Field label="GST Number" value={vendor.gstNumber} />
            <Field label="Registration ID" value={vendor.registrationId} />
            <Field label="Contact Email" value={vendor.contactEmail} />
            <Field label="Contact Phone" value={vendor.contactPhone || '-'} />
            <Field label="Address" value={vendor.address || '-'} />
            <Field label="Registered" value={formatDateTime(vendor.registeredAt)} />
            {vendor.performanceRating != null && (
              <Field label="Performance Rating" value={`${vendor.performanceRating.toFixed(2)} / 5`} />
            )}
          </div>
        </div>

        <div className="card">
          <div className="card-header flex items-center justify-between">
            <h2 className="font-semibold">Compliance Documents</h2>
            {canUpload && <button onClick={() => setShowUpload(true)} className="btn-primary"><FileUp size={14} /> Upload</button>}
          </div>
          <div className="card-body">
            {docs.length === 0 ? (
              <p className="text-sm text-slate-500">No documents uploaded.</p>
            ) : (
              <ul className="space-y-2">
                {docs.map((d) => (
                  <li key={d.id} className="flex items-center justify-between p-3 rounded-lg border">
                    <div>
                      <div className="font-medium flex items-center gap-2">
                        <FileBadge size={16} className="text-brand-600" />
                        {d.documentName}
                      </div>
                      <div className="text-xs text-slate-500">
                        Issued: {formatDate(d.issueDate)} • Expires: {formatDate(d.expiryDate)}
                      </div>
                    </div>
                    <div className="flex items-center gap-2">
                      <StatusBadge status={d.complianceStatus} />
                      <button className="btn-ghost p-1" onClick={() => download(d)} title="Download">
                        <Download size={16} />
                      </button>
                    </div>
                  </li>
                ))}
              </ul>
            )}
          </div>
        </div>
      </div>

      {canSeeHistory && (
        <div className="card">
          <div className="card-header"><h2 className="font-semibold">Approval History</h2></div>
          <div className="card-body">
            {history.length === 0 ? (
              <p className="text-sm text-slate-500">No history yet.</p>
            ) : (
              <ol className="relative border-l pl-4 space-y-3">
                {history.map((h, i) => (
                  <li key={i} className="text-sm">
                    <span className="absolute -left-1.5 mt-1 w-3 h-3 rounded-full bg-brand-500" />
                    <div className="font-medium">
                      {h.action}
                      {h.fromStatus && h.toStatus && (
                        <span className="text-slate-500"> · {h.fromStatus} → {h.toStatus}</span>
                      )}
                    </div>
                    <div className="text-xs text-slate-500">
                      {formatDateTime(h.timestamp)} by {h.actorName || 'system'}
                    </div>
                  </li>
                ))}
              </ol>
            )}
          </div>
        </div>
      )}

      <Modal open={showApprove} onClose={() => setShowApprove(false)} title="Approve Vendor"
        footer={<>
          <button onClick={() => setShowApprove(false)} className="btn-secondary">Cancel</button>
          <button onClick={approve} disabled={!comments.trim()} className="btn-success">Approve</button>
        </>}>
        <label className="label">Comments *</label>
        <textarea className="input min-h-[100px]" value={comments} onChange={(e) => setComments(e.target.value)} />
      </Modal>

      <Modal open={showReject} onClose={() => setShowReject(false)} title="Reject Vendor"
        footer={<>
          <button onClick={() => setShowReject(false)} className="btn-secondary">Cancel</button>
          <button onClick={reject} disabled={!comments.trim()} className="btn-danger">Reject</button>
        </>}>
        <label className="label">Reason *</label>
        <textarea className="input min-h-[100px]" value={comments} onChange={(e) => setComments(e.target.value)} />
      </Modal>

      <Modal open={showUpload} onClose={() => setShowUpload(false)} title="Upload Compliance Document"
        footer={<>
          <button onClick={() => setShowUpload(false)} className="btn-secondary">Cancel</button>
          <button onClick={upload} disabled={uploading} className="btn-primary">{uploading ? 'Uploading…' : 'Upload'}</button>
        </>}>
        <div className="space-y-3">
          <div>
            <label className="label">Document Name *</label>
            <input className="input" value={docName} onChange={(e) => setDocName(e.target.value)} />
          </div>
          <div className="grid grid-cols-2 gap-3">
            <div>
              <label className="label">Issue Date *</label>
              <input type="date" className="input" value={issueDate} onChange={(e) => setIssueDate(e.target.value)} />
            </div>
            <div>
              <label className="label">Expiry Date *</label>
              <input type="date" className="input" value={expiryDate} onChange={(e) => setExpiryDate(e.target.value)} />
            </div>
          </div>
          <div>
            <label className="label">File (PDF or DOC, max 10MB) *</label>
            <input type="file" accept=".pdf,.doc,.docx,application/pdf,application/msword"
              onChange={(e) => setFile(e.target.files?.[0] ?? null)} />
          </div>
        </div>
      </Modal>
    </div>
  );
}

function Field({ label, value }: { label: string; value: string }) {
  return (
    <div className="flex justify-between gap-4">
      <span className="text-slate-500">{label}</span>
      <span className="font-medium text-right">{value}</span>
    </div>
  );
}
