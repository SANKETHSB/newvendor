import { useEffect, useState } from 'react';
import { Lock, Plus, UserX } from 'lucide-react';
import toast from 'react-hot-toast';
import { userService } from '../services/userService';
import type { User, UserCreateRequest, UserRole } from '../types';
import { Pagination } from '../components/common/Pagination';
import { PageLoader } from '../components/common/LoadingSpinner';
import { EmptyState } from '../components/common/EmptyState';
import { Modal } from '../components/common/Modal';
import { ROLE_LABEL } from '../utils/constants';
import { formatDateTime } from '../utils/formatters';

const ROLES: UserRole[] = ['ADMIN', 'PROCUREMENT_MANAGER', 'COMPLIANCE_OFFICER', 'VENDOR'];

export default function UsersPage() {
  const [data, setData] = useState<User[]>([]);
  const [page, setPage] = useState(0);
  const [totalPages, setTotalPages] = useState(0);
  const [loading, setLoading] = useState(true);
  const [showCreate, setShowCreate] = useState(false);
  const [form, setForm] = useState<UserCreateRequest>({ name: '', email: '', password: '', role: 'PROCUREMENT_MANAGER' });
  const [busy, setBusy] = useState(false);

  async function load() {
    setLoading(true);
    try {
      const r = await userService.getAll(page);
      setData(r.content); setTotalPages(r.totalPages);
    } finally { setLoading(false); }
  }
  useEffect(() => { load(); /* eslint-disable-next-line */ }, [page]);

  async function create() {
    setBusy(true);
    try {
      await userService.create(form);
      toast.success('User created');
      setShowCreate(false);
      setForm({ name: '', email: '', password: '', role: 'PROCUREMENT_MANAGER' });
      load();
    } finally { setBusy(false); }
  }
  async function deactivate(id: number) {
    await userService.deactivate(id);
    toast.success('Deactivated');
    load();
  }
  async function unlock(id: number) {
    await userService.unlock(id);
    toast.success('Unlocked');
    load();
  }

  return (
    <div className="space-y-4">
      <div className="flex items-center justify-between">
        <div>
          <h1 className="text-2xl font-bold">Users</h1>
          <p className="text-slate-500 text-sm">Manage internal users (Admin, Manager, Compliance).</p>
        </div>
        <button onClick={() => setShowCreate(true)} className="btn-primary"><Plus size={16} /> New User</button>
      </div>

      <div className="card overflow-hidden">
        {loading ? <PageLoader />
          : data.length === 0
            ? <EmptyState title="No users" />
            : (
              <div className="overflow-x-auto">
                <table className="table-base">
                  <thead>
                    <tr><th>Name</th><th>Email</th><th>Role</th><th>Active</th><th>Locked</th><th>Last Login</th><th>Action</th></tr>
                  </thead>
                  <tbody>
                    {data.map((u) => (
                      <tr key={u.id}>
                        <td className="font-medium">{u.name}</td>
                        <td className="text-slate-500">{u.email}</td>
                        <td><span className="badge-info">{ROLE_LABEL[u.role]}</span></td>
                        <td>{u.isActive ? <span className="badge-success">Yes</span> : <span className="badge-danger">No</span>}</td>
                        <td>{u.isLocked ? <span className="badge-warning">Yes</span> : <span className="badge-neutral">No</span>}</td>
                        <td className="text-slate-500">{u.lastLogin ? formatDateTime(u.lastLogin) : '-'}</td>
                        <td>
                          <div className="flex gap-1">
                            {u.isLocked && <button onClick={() => unlock(u.id)} className="btn-secondary px-2 py-1 text-xs"><Lock size={12} /> Unlock</button>}
                            {u.isActive && <button onClick={() => deactivate(u.id)} className="btn-danger px-2 py-1 text-xs"><UserX size={12} /> Deactivate</button>}
                          </div>
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            )}
        <div className="px-4">
          <Pagination page={page} totalPages={totalPages} onChange={setPage} />
        </div>
      </div>

      <Modal open={showCreate} onClose={() => setShowCreate(false)} title="Create User"
        footer={<>
          <button onClick={() => setShowCreate(false)} className="btn-secondary">Cancel</button>
          <button onClick={create} disabled={busy} className="btn-primary">{busy ? 'Creating…' : 'Create'}</button>
        </>}>
        <div className="space-y-3">
          <div>
            <label className="label">Name *</label>
            <input className="input" value={form.name} onChange={(e) => setForm((p) => ({ ...p, name: e.target.value }))} />
          </div>
          <div>
            <label className="label">Email *</label>
            <input type="email" className="input" value={form.email} onChange={(e) => setForm((p) => ({ ...p, email: e.target.value }))} />
          </div>
          <div>
            <label className="label">Password *</label>
            <input type="password" minLength={8} className="input" value={form.password} onChange={(e) => setForm((p) => ({ ...p, password: e.target.value }))} />
          </div>
          <div>
            <label className="label">Role *</label>
            <select className="input" value={form.role} onChange={(e) => setForm((p) => ({ ...p, role: e.target.value as UserRole }))}>
              {ROLES.filter((r) => r !== 'VENDOR').map((r) => <option key={r} value={r}>{ROLE_LABEL[r]}</option>)}
            </select>
          </div>
        </div>
      </Modal>
    </div>
  );
}
