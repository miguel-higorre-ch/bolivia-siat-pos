import { useQuery } from '@tanstack/react-query';
import { reportsApi } from '@/api';
import { TrendingUp, FileCheck, Clock, XCircle, Package, RefreshCw } from 'lucide-react';
import { BarChart, Bar, XAxis, YAxis, Tooltip, ResponsiveContainer, Cell } from 'recharts';

interface Report {
  date: string; totalSales: number; totalRevenue: number;
  successfulInvoices: number; pendingInvoices: number; failedInvoices: number;
  topProducts: Array<{ skuId: string; nombre: string; unitsSold: number; revenue: number }>;
}

const fmt = (n: number) => new Intl.NumberFormat('es-BO', { style: 'currency', currency: 'BOB' }).format(n);

function StatCard({ icon: Icon, label, value, sub, color }: {
  icon: React.ElementType; label: string; value: string | number; sub?: string; color: string;
}) {
  return (
    <div className="stat-card">
      <div className="flex items-center justify-between mb-3">
        <span className="text-xs font-semibold text-slate-500 uppercase tracking-wide">{label}</span>
        <div className={`w-9 h-9 rounded-lg flex items-center justify-center ${color}`}>
          <Icon className="w-4.5 h-4.5"/>
        </div>
      </div>
      <div className="text-2xl font-bold text-white">{value}</div>
      {sub && <div className="text-xs text-slate-500 mt-0.5">{sub}</div>}
    </div>
  );
}

const COLORS = ['#3b82f6','#10b981','#f59e0b','#8b5cf6','#ef4444'];

export default function ReportsPage() {
  const { data: report, isLoading, refetch, isFetching } = useQuery<Report>({
    queryKey: ['report-today'],
    queryFn: reportsApi.today,
    refetchInterval: 60_000,
  });

  if (isLoading) return (
    <div className="h-full flex items-center justify-center">
      <div className="text-center text-slate-500">
        <RefreshCw className="w-8 h-8 mx-auto mb-3 animate-spin opacity-50"/>
        <p className="text-sm">Cargando reportes…</p>
      </div>
    </div>
  );

  return (
    <div className="h-full overflow-auto p-4 space-y-5 scrollbar-thin">
      <div className="flex items-center justify-between">
        <div>
          <h1 className="page-title">Reportes del Día</h1>
          <p className="text-sm text-slate-500 mt-0.5">{report?.date}</p>
        </div>
        <button onClick={() => refetch()} className="pos-btn-ghost text-xs">
          <RefreshCw className={`w-3.5 h-3.5 ${isFetching ? 'animate-spin' : ''}`}/>
          Actualizar
        </button>
      </div>

      {/* KPI Grid */}
      <div className="grid grid-cols-2 lg:grid-cols-4 gap-4">
        <StatCard icon={TrendingUp} label="Ventas" value={report?.totalSales ?? 0}
          sub="transacciones completadas" color="bg-blue-500/15 text-blue-400"/>
        <StatCard icon={Package} label="Ingresos" value={fmt(report?.totalRevenue ?? 0)}
          sub="monto total facturado" color="bg-emerald-500/15 text-emerald-400"/>
        <StatCard icon={FileCheck} label="Facturas SIN" value={report?.successfulInvoices ?? 0}
          sub="enviadas exitosamente" color="bg-violet-500/15 text-violet-400"/>
        <StatCard icon={Clock} label="Pendientes" value={report?.pendingInvoices ?? 0}
          sub={`${report?.failedInvoices ?? 0} rechazadas`} color="bg-amber-500/15 text-amber-400"/>
      </div>

      {/* Charts row */}
      <div className="grid lg:grid-cols-2 gap-5">
        {/* Invoice status donut-like bar */}
        <div className="pos-card p-5">
          <h3 className="text-sm font-semibold text-white mb-4">Estado de facturas SIAT</h3>
          {report && (
            <div className="space-y-3">
              {[
                { label: 'Enviadas', value: report.successfulInvoices, color: 'bg-emerald-500' },
                { label: 'Pendientes', value: report.pendingInvoices, color: 'bg-amber-500' },
                { label: 'Rechazadas', value: report.failedInvoices, color: 'bg-red-500' },
              ].map(({ label, value, color }) => {
                const total = report.successfulInvoices + report.pendingInvoices + report.failedInvoices;
                const pct = total > 0 ? Math.round((value / total) * 100) : 0;
                return (
                  <div key={label}>
                    <div className="flex justify-between text-xs mb-1">
                      <span className="text-slate-400">{label}</span>
                      <span className="text-white font-medium">{value} ({pct}%)</span>
                    </div>
                    <div className="h-2 rounded-full overflow-hidden" style={{background:'var(--pos-border)'}}>
                      <div className={`h-full rounded-full transition-all duration-500 ${color}`}
                           style={{ width: `${pct}%` }}/>
                    </div>
                  </div>
                );
              })}
            </div>
          )}
        </div>

        {/* Top products bar chart */}
        <div className="pos-card p-5">
          <h3 className="text-sm font-semibold text-white mb-4">Top productos (unidades vendidas)</h3>
          {report?.topProducts && report.topProducts.length > 0 ? (
            <ResponsiveContainer width="100%" height={180}>
              <BarChart data={report.topProducts} margin={{ top: 5, right: 10, bottom: 5, left: 0 }}>
                <XAxis dataKey="skuId" tick={{ fontSize: 10, fill: '#64748b' }} axisLine={false} tickLine={false}/>
                <YAxis tick={{ fontSize: 10, fill: '#64748b' }} axisLine={false} tickLine={false}/>
                <Tooltip
                  contentStyle={{ background: 'var(--pos-surface)', border: '1px solid var(--pos-border)', borderRadius: 8, fontSize: 12 }}
                  labelStyle={{ color: '#e2e8f0' }}
                  formatter={(v: number) => [v, 'Unidades']}/>
                <Bar dataKey="unitsSold" radius={[4, 4, 0, 0]}>
                  {report.topProducts.map((_, i) => (
                    <Cell key={i} fill={COLORS[i % COLORS.length]}/>
                  ))}
                </Bar>
              </BarChart>
            </ResponsiveContainer>
          ) : (
            <div className="h-[180px] flex items-center justify-center text-slate-600 text-sm">
              Sin datos de ventas hoy
            </div>
          )}
        </div>
      </div>

      {/* Top products table */}
      {report?.topProducts && report.topProducts.length > 0 && (
        <div className="pos-card overflow-hidden">
          <div className="px-5 py-3" style={{borderBottom:'1px solid var(--pos-border)'}}>
            <h3 className="text-sm font-semibold text-white">Detalle top productos</h3>
          </div>
          <table className="w-full">
            <thead>
              <tr>
                <th className="table-th">#</th>
                <th className="table-th">Producto</th>
                <th className="table-th text-right">Unidades</th>
                <th className="table-th text-right">Ingresos</th>
              </tr>
            </thead>
            <tbody>
              {report.topProducts.map((p, i) => (
                <tr key={p.skuId} className="hover:bg-white/[0.02] transition-colors">
                  <td className="table-td">
                    <span className="font-bold text-slate-400 text-xs">{i + 1}</span>
                  </td>
                  <td className="table-td">
                    <div className="font-medium text-sm text-white">{p.nombre || p.skuId}</div>
                    <div className="text-xs text-slate-500 font-mono">{p.skuId}</div>
                  </td>
                  <td className="table-td text-right font-semibold text-white">{p.unitsSold}</td>
                  <td className="table-td text-right font-semibold text-emerald-400">{fmt(p.revenue)}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </div>
  );
}
