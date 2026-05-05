import { useState, type FormEvent } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import toast from 'react-hot-toast';
import { vendorService } from '../services/vendorService';
import type { VendorRegistrationRequest } from '../types';
import { validateForm, RULES, isValid } from '../utils/validation';

const initial: VendorRegistrationRequest = {
  companyName: '', gstNumber: '', registrationId: '', contactEmail: '',
  contactPhone: '', address: '', name: '', password: '',
};

export default function VendorRegistrationPage() {
  const navigate = useNavigate();
  const [form, setForm] = useState<VendorRegistrationRequest>(initial);
  const [fieldErrors, setFieldErrors] = useState<Record<string, string>>({});
  const [busy, setBusy] = useState(false);

  function update<K extends keyof VendorRegistrationRequest>(k: K, v: VendorRegistrationRequest[K]) {
    setForm((p) => ({ ...p, [k]: v }));
    setFieldErrors((p) => { const { [k]: _, ...rest } = p; return rest; });
  }

  async function onSubmit(e: FormEvent) {
    e.preventDefault();
    setFieldErrors({});
    const errors = validateForm(form, RULES.vendorRegistration);
    if (!isValid(errors)) {
      setFieldErrors(errors as Record<string, string>);
      toast.error('Please correct the highlighted fields.');
      return;
    }
    setBusy(true);
    try {
      await vendorService.register(form);
      toast.success('Registered! Check your email to verify, then await admin approval.', { duration: 6000 });
      navigate('/login');
    } finally { setBusy(false); }
  }

  return (
    <div className="min-h-screen flex items-center justify-center p-4 bg-slate-50 dark:bg-slate-950">
      <div className="card w-full max-w-2xl">
        <div className="card-header">
          <h1 className="text-xl font-bold">Vendor Registration</h1>
          <p className="text-sm text-slate-500">Register your organization to participate in RFQs.</p>
        </div>
        <form onSubmit={onSubmit} className="card-body grid grid-cols-1 md:grid-cols-2 gap-4">
          <div>
            <label className="label">Company Name *</label>
            <input required className={`input ${fieldErrors.companyName ? 'border-red-500 focus:ring-red-500' : ''}`} value={form.companyName} onChange={(e) => update('companyName', e.target.value)} />
            {fieldErrors.companyName && <p className="text-xs text-red-500 mt-1">{fieldErrors.companyName}</p>}
          </div>
          <div>
            <label className="label">GST Number *</label>
            <input
              required
              pattern="^[0-9]{2}[A-Z]{5}[0-9]{4}[A-Z]{1}[1-9A-Z]{1}Z[0-9A-Z]{1}$"
              className={`input ${fieldErrors.gstNumber ? 'border-red-500 focus:ring-red-500' : ''}`}
              placeholder="e.g. 27ABCDE1234F1Z5"
              value={form.gstNumber}
              onChange={(e) => update('gstNumber', e.target.value.toUpperCase())}
            />
            {fieldErrors.gstNumber && <p className="text-xs text-red-500 mt-1">{fieldErrors.gstNumber}</p>}
          </div>
          <div>
            <label className="label">Registration ID *</label>
            <input required className={`input ${fieldErrors.registrationId ? 'border-red-500 focus:ring-red-500' : ''}`} value={form.registrationId} onChange={(e) => update('registrationId', e.target.value)} />
            {fieldErrors.registrationId && <p className="text-xs text-red-500 mt-1">{fieldErrors.registrationId}</p>}
          </div>
          <div>
            <label className="label">Contact Email *</label>
            <input type="email" required className={`input ${fieldErrors.contactEmail ? 'border-red-500 focus:ring-red-500' : ''}`} value={form.contactEmail} onChange={(e) => update('contactEmail', e.target.value)} />
            {fieldErrors.contactEmail && <p className="text-xs text-red-500 mt-1">{fieldErrors.contactEmail}</p>}
          </div>
          <div>
            <label className="label">Contact Phone</label>
            <input className={`input ${fieldErrors.contactPhone ? 'border-red-500 focus:ring-red-500' : ''}`} value={form.contactPhone} onChange={(e) => update('contactPhone', e.target.value)} />
            {fieldErrors.contactPhone && <p className="text-xs text-red-500 mt-1">{fieldErrors.contactPhone}</p>}
          </div>
          <div className="md:col-span-2">
            <label className="label">Address</label>
            <input className={`input ${fieldErrors.address ? 'border-red-500 focus:ring-red-500' : ''}`} value={form.address} onChange={(e) => update('address', e.target.value)} />
            {fieldErrors.address && <p className="text-xs text-red-500 mt-1">{fieldErrors.address}</p>}
          </div>
          <div>
            <label className="label">Your Full Name *</label>
            <input required className={`input ${fieldErrors.name ? 'border-red-500 focus:ring-red-500' : ''}`} value={form.name} onChange={(e) => update('name', e.target.value)} />
            {fieldErrors.name && <p className="text-xs text-red-500 mt-1">{fieldErrors.name}</p>}
          </div>
          <div>
            <label className="label">Password *</label>
            <input type="password" required minLength={8} className={`input ${fieldErrors.password ? 'border-red-500 focus:ring-red-500' : ''}`} value={form.password} onChange={(e) => update('password', e.target.value)} />
            {fieldErrors.password && <p className="text-xs text-red-500 mt-1">{fieldErrors.password}</p>}
          </div>
          <div className="md:col-span-2 flex items-center justify-between mt-2">
            <Link to="/login" className="text-sm text-brand-600 hover:underline">Back to login</Link>
            <button disabled={busy} className="btn-primary">{busy ? 'Submitting…' : 'Register'}</button>
          </div>
        </form>
      </div>
    </div>
  );
}
