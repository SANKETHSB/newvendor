import { Building2, Lock, Mail } from 'lucide-react';
import { useState, type FormEvent } from 'react';
import toast from 'react-hot-toast';
import { Link, useLocation, useNavigate } from 'react-router-dom';
import { useTheme } from '../context/ThemeContext';
import { Moon, Sun } from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import { validateForm, RULES, isValid } from '../utils/validation';

export default function LoginPage() {
  const navigate = useNavigate();
  const location = useLocation();
  const { login, loading } = useAuth();
  const { theme, toggle } = useTheme();
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [fieldErrors, setFieldErrors] = useState<Record<string, string>>({});

  async function onSubmit(e: FormEvent) {
    e.preventDefault();
    setFieldErrors({});
    const errors = validateForm({ email, password }, RULES.login);
    if (!isValid(errors)) {
      setFieldErrors(errors as Record<string, string>);
      toast.error('Please correct the highlighted fields.');
      return;
    }
    try {
      const data = await login({ email, password });
      toast.success(`Welcome back, ${data.name}`);
      const from = (location.state as { from?: { pathname: string } } | null)?.from?.pathname ?? '/dashboard';
      navigate(from, { replace: true });
    } catch (err) {
      // toast handled by axios interceptor via centralized errorHandler
    }
  }

  return (
    <div className="min-h-screen flex items-center justify-center bg-gradient-to-br from-brand-50 via-white to-slate-100 dark:from-slate-900 dark:via-slate-950 dark:to-slate-900 p-4">
      <button onClick={toggle} className="absolute top-4 right-4 btn-ghost p-2">
        {theme === 'dark' ? <Sun size={18} /> : <Moon size={18} />}
      </button>
      <div className="w-full max-w-md card animate-slide-up">
        <div className="card-body">
          <div className="text-center mb-6">
            <div className="w-14 h-14 mx-auto rounded-xl bg-brand-600 text-white flex items-center justify-center mb-4">
              <Building2 size={28} />
            </div>
            <h1 className="text-2xl font-bold">Welcome to VMS</h1>
            <p className="text-sm text-slate-500 mt-1">Smart Vendor & Procurement Management</p>
          </div>
          <form onSubmit={onSubmit} className="space-y-4">
            <div>
              <label className="label">Email</label>
              <div className="relative">
                <Mail size={16} className="absolute left-3 top-1/2 -translate-y-1/2 text-slate-400" />
                <input
                  type="email"
                  value={email}
                  onChange={(e) => { setEmail(e.target.value); setFieldErrors((p) => { const { email: _, ...rest } = p; return rest; }); }}
                  required
                  className={`input pl-9 ${fieldErrors.email ? 'border-red-500 focus:ring-red-500' : ''}`}
                  placeholder="you@example.com"
                />
              </div>
              {fieldErrors.email && <p className="text-xs text-red-500 mt-1">{fieldErrors.email}</p>}
            </div>
            <div>
              <label className="label">Password</label>
              <div className="relative">
                <Lock size={16} className="absolute left-3 top-1/2 -translate-y-1/2 text-slate-400" />
                <input
                  type="password"
                  value={password}
                  onChange={(e) => { setPassword(e.target.value); setFieldErrors((p) => { const { password: _, ...rest } = p; return rest; }); }}
                  required
                  className={`input pl-9 ${fieldErrors.password ? 'border-red-500 focus:ring-red-500' : ''}`}
                  placeholder="••••••••"
                />
              </div>
              {fieldErrors.password && <p className="text-xs text-red-500 mt-1">{fieldErrors.password}</p>}
            </div>
            <button type="submit" disabled={loading} className="btn-primary w-full">
              {loading ? 'Signing in…' : 'Sign In'}
            </button>
          </form>
          <div className="text-center text-sm mt-4 space-y-1">
            <Link to="/reset-password" className="text-brand-600 hover:underline">Forgot password?</Link>
            <div className="text-slate-500">
              New vendor? <Link to="/register" className="text-brand-600 hover:underline">Register here</Link>
            </div>
          </div>
          <div className="mt-6 p-3 rounded-lg bg-slate-50 dark:bg-slate-800/50 text-xs text-slate-500 space-y-1">
            <div className="font-semibold text-slate-600 dark:text-slate-400">Demo credentials</div>
            <div>Admin: <code>admin@vms.com</code> / <code>Admin@123</code></div>
            <div>Manager: <code>manager@vms.com</code> / <code>Manager@123</code></div>
            <div>Compliance: <code>compliance@vms.com</code> / <code>Compliance@123</code></div>
          </div>
        </div>
      </div>
    </div>
  );
}
