import { useEffect, useState } from 'react';
import { Plus, Trash2 } from 'lucide-react';
import toast from 'react-hot-toast';
import { roleService } from '../services/roleService';
import type { Permission, Role } from '../types';
import { Modal } from '../components/common/Modal';
import { PageLoader } from '../components/common/LoadingSpinner';

export default function RolesPage() {
  const [roles, setRoles] = useState<Role[]>([]);
  const [perms, setPerms] = useState<Permission[]>([]);
  const [loading, setLoading] = useState(true);
  const [showCreate, setShowCreate] = useState(false);
  const [form, setForm] = useState<{ roleName: string; permissionIds: number[] }>({ roleName: '', permissionIds: [] });
  const [busy, setBusy] = useState(false);

  async function load() {
    setLoading(true);
    try {
      const [r, p] = await Promise.all([roleService.list(), roleService.permissions()]);
      setRoles(r); setPerms(p);
    } finally { setLoading(false); }
  }
  useEffect(() => { load(); }, []);

  function togglePerm(id: number) {
    setForm((p) => ({
      ...p, permissionIds: p.permissionIds.includes(id) ? p.permissionIds.filter((x) => x !== id) : [...p.permissionIds, id],
    }));
  }
  async function create() {
    if (!form.roleName.trim()) return;
    setBusy(true);
    try {
      await roleService.create(form);
      toast.success('Role created');
      setShowCreate(false);
      setForm({ roleName: '', permissionIds: [] });
      load();
    } finally { setBusy(false); }
  }
  async function del(id: number) {
    if (!confirm('Delete this role?')) return;
    await roleService.delete(id);
    toast.success('Role deleted');
    load();
  }

  if (loading) return <PageLoader />;

  // Group perms by module for nicer display
  const grouped: Record<string, Permission[]> = {};
  perms.forEach((p) => { (grouped[p.module] ??= []).push(p); });

  return (
    <div className="space-y-4">
      <div className="flex items-center justify-between">
        <div>
          <h1 className="text-2xl font-bold">Roles & Permissions</h1>
          <p className="text-slate-500 text-sm">Define custom roles and their permissions.</p>
        </div>
        <button onClick={() => setShowCreate(true)} className="btn-primary"><Plus size={16} /> New Role</button>
      </div>

      <div className="grid gap-4">
        {roles.map((r) => (
          <div key={r.id} className="card">
            <div className="card-header flex items-center justify-between">
              <div>
                <div className="font-semibold">{r.roleName}</div>
                {r.isSystemDefault && <span className="badge-info text-xs">System Default</span>}
              </div>
              {!r.isSystemDefault && (
                <button onClick={() => del(r.id)} className="btn-ghost text-red-600"><Trash2 size={16} /></button>
              )}
            </div>
            <div className="card-body">
              {r.permissions.length === 0
                ? <p className="text-sm text-slate-500">No permissions assigned.</p>
                : (
                  <div className="flex flex-wrap gap-2">
                    {r.permissions.map((p) => (
                      <span key={p.id} className="badge-neutral">{p.module}:{p.action}</span>
                    ))}
                  </div>
                )}
            </div>
          </div>
        ))}
      </div>

      <Modal open={showCreate} onClose={() => setShowCreate(false)} title="Create Role" size="lg"
        footer={<>
          <button onClick={() => setShowCreate(false)} className="btn-secondary">Cancel</button>
          <button onClick={create} disabled={busy} className="btn-primary">{busy ? 'Creating…' : 'Create'}</button>
        </>}>
        <div className="space-y-4">
          <div>
            <label className="label">Role Name *</label>
            <input className="input" value={form.roleName} onChange={(e) => setForm((p) => ({ ...p, roleName: e.target.value }))} />
          </div>
          <div>
            <label className="label">Permissions</label>
            <div className="space-y-3 max-h-80 overflow-y-auto">
              {Object.entries(grouped).map(([mod, list]) => (
                <div key={mod} className="border rounded-lg p-3">
                  <div className="font-semibold text-sm mb-2">{mod}</div>
                  <div className="grid grid-cols-2 md:grid-cols-4 gap-2">
                    {list.map((p) => (
                      <label key={p.id} className="flex items-center gap-2 text-sm">
                        <input type="checkbox" checked={form.permissionIds.includes(p.id)} onChange={() => togglePerm(p.id)} />
                        {p.action}
                      </label>
                    ))}
                  </div>
                </div>
              ))}
            </div>
          </div>
        </div>
      </Modal>
    </div>
  );
}
