import { useState, type FormEvent } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import toast from 'react-hot-toast';
import { authService } from '../services/authService';

export default function PasswordResetPage() {
  const navigate = useNavigate();
  const [step, setStep] = useState<'request' | 'confirm'>('request');
  const [email, setEmail] = useState('');
  const [otp, setOtp] = useState('');
  const [newPassword, setNewPassword] = useState('');
  const [busy, setBusy] = useState(false);

  async function onRequest(e: FormEvent) {
    e.preventDefault();
    setBusy(true);
    try {
      await authService.resetPassword({ email });
      toast.success('OTP sent (check email or backend logs in dev mode)');
      setStep('confirm');
    } finally { setBusy(false); }
  }
  async function onConfirm(e: FormEvent) {
    e.preventDefault();
    setBusy(true);
    try {
      await authService.resetPasswordConfirm({ email, otp, newPassword });
      toast.success('Password reset. Please login.');
      navigate('/login');
    } finally { setBusy(false); }
  }

  return (
    <div className="min-h-screen flex items-center justify-center p-4 bg-slate-50 dark:bg-slate-950">
      <div className="card w-full max-w-md">
        <div className="card-body">
          <h1 className="text-xl font-bold mb-1">Reset Password</h1>
          <p className="text-sm text-slate-500 mb-4">
            {step === 'request' ? 'Enter your email to receive an OTP.' : 'Enter the OTP and your new password.'}
          </p>
          {step === 'request' ? (
            <form onSubmit={onRequest} className="space-y-4">
              <div>
                <label className="label">Email</label>
                <input type="email" required className="input" value={email} onChange={(e) => setEmail(e.target.value)} />
              </div>
              <button disabled={busy} className="btn-primary w-full">{busy ? 'Sending…' : 'Send OTP'}</button>
            </form>
          ) : (
            <form onSubmit={onConfirm} className="space-y-4">
              <div>
                <label className="label">OTP</label>
                <input required className="input" value={otp} onChange={(e) => setOtp(e.target.value)} />
              </div>
              <div>
                <label className="label">New Password</label>
                <input type="password" minLength={8} required className="input" value={newPassword} onChange={(e) => setNewPassword(e.target.value)} />
              </div>
              <button disabled={busy} className="btn-primary w-full">{busy ? 'Resetting…' : 'Reset Password'}</button>
            </form>
          )}
          <div className="mt-4 text-center text-sm">
            <Link to="/login" className="text-brand-600 hover:underline">Back to login</Link>
          </div>
        </div>
      </div>
    </div>
  );
}
