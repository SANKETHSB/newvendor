import { useEffect, useState } from 'react';
import { Link, useSearchParams } from 'react-router-dom';
import api from '../services/axiosInstance';

type Status = 'verifying' | 'success' | 'error';

export default function VerifyEmailPage() {
  const [params] = useSearchParams();
  const token = params.get('token');
  const [status, setStatus] = useState<Status>('verifying');
  const [message, setMessage] = useState('Verifying your email…');

  useEffect(() => {
    if (!token) {
      setStatus('error');
      setMessage('Missing verification token in the link.');
      return;
    }
    (async () => {
      try {
        const resp = await api.get(`/auth/verify-email`, { params: { token } });
        setStatus('success');
        setMessage(resp.data?.message ?? 'Email verified successfully.');
      } catch (e: any) {
        setStatus('error');
        setMessage(e?.response?.data?.message ?? 'Verification failed. The link may be invalid or expired.');
      }
    })();
  }, [token]);

  return (
    <div className="min-h-screen flex items-center justify-center p-4 bg-slate-50 dark:bg-slate-950">
      <div className="card w-full max-w-md text-center">
        <div className="card-header">
          <h1 className="text-xl font-bold">Email Verification</h1>
        </div>
        <div className="card-body space-y-4">
          <p
            className={
              status === 'success' ? 'text-green-600'
                : status === 'error' ? 'text-red-600'
                : 'text-slate-500'
            }
          >
            {message}
          </p>
          {status === 'success' && (
            <p className="text-sm text-slate-500">
              Your registration is now pending admin approval. You will receive another email once an admin approves your account.
            </p>
          )}
          <Link to="/login" className="btn-primary inline-block">Back to login</Link>
        </div>
      </div>
    </div>
  );
}
