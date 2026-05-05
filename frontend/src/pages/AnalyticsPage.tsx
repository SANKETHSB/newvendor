import { useEffect, useState } from 'react';
import {
  BarChart, Bar, XAxis, YAxis, Tooltip, ResponsiveContainer, CartesianGrid,
  PieChart, Pie, Cell, Legend,
} from 'recharts';
import { analyticsService } from '../services/analyticsService';
import type { ProcurementDashboard, VendorAnalytics } from '../types';
import { PageLoader } from '../components/common/LoadingSpinner';
import { formatCurrency, formatNumber, formatPercent } from '../utils/formatters';

const COLORS = ['#3b82f6', '#10b981', '#f59e0b', '#ef4444', '#8b5cf6'];

export default function AnalyticsPage() {
  const [dashboard, setDashboard] = useState<ProcurementDashboard | null>(null);
  const [rankings, setRankings] = useState<VendorAnalytics[]>([]);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    Promise.all([
      analyticsService.dashboard(),
      analyticsService.vendorRankings(0, 10),
    ]).then(([d, r]) => { setDashboard(d); setRankings(r.content); })
      .finally(() => setLoading(false));
  }, []);

  if (loading) return <PageLoader />;
  if (!dashboard) return <p>No data</p>;

  const rfqStats = [
    { name: 'Open', value: dashboard.openRFQs },
    { name: 'Closed', value: dashboard.closedRFQs },
    { name: 'Awarded', value: dashboard.awardedRFQs },
  ];
  const vendorStats = [
    { name: 'Approved', value: dashboard.approvedVendors },
    { name: 'Pending', value: dashboard.pendingApprovals },
  ];
  const topRankings = rankings.slice(0, 8).map((r) => ({
    name: r.companyName,
    won: r.totalRFQsWon,
    participated: r.totalRFQsParticipated,
    win: Number((r.winRatio * 100).toFixed(1)),
  }));

  return (
    <div className="space-y-4">
      <div>
        <h1 className="text-2xl font-bold">Analytics</h1>
        <p className="text-slate-500 text-sm">Procurement insights & vendor performance.</p>
      </div>

      <div className="grid grid-cols-2 md:grid-cols-4 gap-4">
        <Stat label="Total Spend" value={formatCurrency(dashboard.totalSpend)} />
        <Stat label="Total POs" value={formatNumber(dashboard.totalPOs)} />
        <Stat label="Avg RFQ Cycle (days)" value={dashboard.averageRFQCycleTimeDays?.toFixed(1) ?? '0'} />
        <Stat label="Awarded RFQs" value={formatNumber(dashboard.awardedRFQs)} />
      </div>

      <div className="grid lg:grid-cols-2 gap-4">
        <div className="card">
          <div className="card-header"><h2 className="font-semibold">RFQ Distribution</h2></div>
          <div className="card-body" style={{ width: '100%', height: 280 }}>
            <ResponsiveContainer>
              <PieChart>
                <Pie data={rfqStats} dataKey="value" nameKey="name" outerRadius={90} label>
                  {rfqStats.map((_, i) => <Cell key={i} fill={COLORS[i % COLORS.length]} />)}
                </Pie>
                <Tooltip />
                <Legend />
              </PieChart>
            </ResponsiveContainer>
          </div>
        </div>

        <div className="card">
          <div className="card-header"><h2 className="font-semibold">Vendor Status</h2></div>
          <div className="card-body" style={{ width: '100%', height: 280 }}>
            <ResponsiveContainer>
              <PieChart>
                <Pie data={vendorStats} dataKey="value" nameKey="name" outerRadius={90} label>
                  {vendorStats.map((_, i) => <Cell key={i} fill={COLORS[(i + 2) % COLORS.length]} />)}
                </Pie>
                <Tooltip />
                <Legend />
              </PieChart>
            </ResponsiveContainer>
          </div>
        </div>
      </div>

      <div className="card">
        <div className="card-header"><h2 className="font-semibold">Vendor Performance Rankings</h2></div>
        <div className="card-body" style={{ width: '100%', height: 320 }}>
          {topRankings.length === 0
            ? <p className="text-sm text-slate-500">No data yet.</p>
            : (
              <ResponsiveContainer>
                <BarChart data={topRankings}>
                  <CartesianGrid strokeDasharray="3 3" />
                  <XAxis dataKey="name" />
                  <YAxis />
                  <Tooltip />
                  <Legend />
                  <Bar dataKey="participated" fill="#3b82f6" name="Participated" />
                  <Bar dataKey="won" fill="#10b981" name="Won" />
                </BarChart>
              </ResponsiveContainer>
            )}
        </div>
      </div>

      <div className="card">
        <div className="card-header"><h2 className="font-semibold">Top Vendors</h2></div>
        <div className="overflow-x-auto">
          <table className="table-base">
            <thead>
              <tr>
                <th>Vendor</th><th>Participated</th><th>Won</th>
                <th>Win Ratio</th><th>Avg Bid</th><th>On-time Rate</th><th>Rating</th>
              </tr>
            </thead>
            <tbody>
              {rankings.map((r) => (
                <tr key={r.vendorId}>
                  <td className="font-medium">{r.companyName}</td>
                  <td>{r.totalRFQsParticipated}</td>
                  <td>{r.totalRFQsWon}</td>
                  <td>{formatPercent(r.winRatio)}</td>
                  <td>{formatCurrency(r.averageBidAmount)}</td>
                  <td>{formatPercent(r.onTimeFulfillmentRate)}</td>
                  <td>{r.performanceRating?.toFixed(2) ?? '-'}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>
    </div>
  );
}

function Stat({ label, value }: { label: string; value: string }) {
  return (
    <div className="card">
      <div className="card-body">
        <div className="text-xs uppercase font-semibold text-slate-500">{label}</div>
        <div className="text-2xl font-bold mt-1">{value}</div>
      </div>
    </div>
  );
}
