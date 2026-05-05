import { useEffect, useState } from 'react';
import { Building2, FileText, ShoppingCart, TrendingUp, Users, Clock, Award, AlertCircle, type LucideIcon } from 'lucide-react';
import { analyticsService } from '../services/analyticsService';
import type { ProcurementDashboard } from '../types';
import { PageLoader } from '../components/common/LoadingSpinner';
import { useAuth } from '../context/AuthContext';
import { formatCurrency, formatNumber } from '../utils/formatters';
import { vendorService } from '../services/vendorService';
import { rfqService } from '../services/rfqService';

interface StatCard {
  label: string;
  value: string | number;
  icon: LucideIcon;
  accent: string;
  hint?: string;
}

export default function DashboardPage() {
  const { name, role, vendorId } = useAuth();
  const [data, setData] = useState<ProcurementDashboard | null>(null);
  const [loading, setLoading] = useState(true);
  const [vendorStats, setVendorStats] = useState<{ assignedRFQs: number; vendorStatus?: string } | null>(null);

  useEffect(() => {
    async function load() {
      try {
        if (role === 'VENDOR') {
          const [rfqs, vendor] = await Promise.all([
            rfqService.myAssigned(0, 1).catch(() => null),
            vendorId ? vendorService.getMine().catch(() => null) : Promise.resolve(null),
          ]);
          setVendorStats({
            assignedRFQs: rfqs?.totalElements ?? 0,
            vendorStatus: vendor?.status,
          });
        } else {
          const d = await analyticsService.dashboard();
          setData(d);
        }
      } finally { setLoading(false); }
    }
    load();
  }, [role, vendorId]);

  if (loading) return <PageLoader />;

  if (role === 'VENDOR') {
    return (
      <div className="space-y-6">
        <header>
          <h1 className="text-2xl font-bold">Welcome, {name}</h1>
          <p className="text-slate-500">Vendor dashboard</p>
        </header>
        <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
          <StatTile label="My Assigned RFQs" value={vendorStats?.assignedRFQs ?? 0} icon={FileText} accent="bg-blue-500" />
          <StatTile label="Account Status" value={vendorStats?.vendorStatus ?? '-'} icon={AlertCircle} accent="bg-amber-500" />
        </div>
      </div>
    );
  }

  if (!data) return <p>No data</p>;

  const stats: StatCard[] = [
    { label: 'Total Vendors', value: formatNumber(data.totalVendors), icon: Building2, accent: 'bg-blue-500' },
    { label: 'Pending Approvals', value: formatNumber(data.pendingApprovals), icon: AlertCircle, accent: 'bg-amber-500', hint: `${data.approvedVendors} approved` },
    { label: 'Open RFQs', value: formatNumber(data.openRFQs), icon: FileText, accent: 'bg-emerald-500' },
    { label: 'Awarded RFQs', value: formatNumber(data.awardedRFQs), icon: Award, accent: 'bg-purple-500' },
    { label: 'Total POs', value: formatNumber(data.totalPOs), icon: ShoppingCart, accent: 'bg-indigo-500' },
    { label: 'Total Spend', value: formatCurrency(data.totalSpend), icon: TrendingUp, accent: 'bg-pink-500' },
    { label: 'Avg RFQ Cycle', value: `${data.averageRFQCycleTimeDays?.toFixed(1) ?? 0} days`, icon: Clock, accent: 'bg-cyan-500' },
    { label: 'Closed RFQs', value: formatNumber(data.closedRFQs), icon: Users, accent: 'bg-slate-500' },
  ];

  return (
    <div className="space-y-6">
      <header>
        <h1 className="text-2xl font-bold">Dashboard</h1>
        <p className="text-slate-500">Welcome back, {name}</p>
      </header>
      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
        {stats.map((s) => <StatTile key={s.label} {...s} />)}
      </div>
    </div>
  );
}

function StatTile({ label, value, icon: Icon, accent, hint }: StatCard) {
  return (
    <div className="card animate-fade-in">
      <div className="card-body flex items-start justify-between">
        <div>
          <div className="text-xs uppercase tracking-wider text-slate-500 font-semibold">{label}</div>
          <div className="text-2xl font-bold mt-1">{value}</div>
          {hint && <div className="text-xs text-slate-500 mt-1">{hint}</div>}
        </div>
        <div className={`w-10 h-10 rounded-lg ${accent} text-white flex items-center justify-center`}>
          <Icon size={20} />
        </div>
      </div>
    </div>
  );
}
