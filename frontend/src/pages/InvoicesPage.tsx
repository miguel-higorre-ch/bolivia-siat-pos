import { useState } from 'react';
import { useQuery } from '@tanstack/react-query';
import { reportsApi } from '@/api';
import { FileText, Search, RefreshCw, Download, CheckCircle2, Clock, XCircle, AlertCircle } from 'lucide-react';
import clsx from 'clsx';

interface Sale {
  id: number; posTerminalId: string; cashierUserId: string;
  nitCliente: string; nombreCliente: string; montoTotal: number;
  status: string; cuf: string | null; siatStatus: string | null;
  createdAt: string; completedAt: string | null;
  lines?: Array<{ skuId: string; descripcion: string; cantidad: number; precioUnitario: number; subTotal: number }>;
}

const fmt = (n: number) =>
  new Intl.NumberFormat('es-BO', { style: 'currency', currency: 'BOB' }).format(n);

const fmtDate = (s: string) => {
  try { return new Date(s).toLocaleString('es-BO', { dateStyle: 'short', timeStyle: 'short' }); }
  catch { return s; }
};

const statusConfig: Record<string, { label: string; icon: React.ElementType; cls: string }> = {
  SENT:             { label: 'Enviada',    icon: CheckCircle2, cls: 'badge-green'  },
  QUEUED_FOR_RETRY: { label: 'Pendiente',  icon: Clock,        cls: 'badge-amber'  },
  UPLOADED:         { label: 'Subida',     icon: CheckCircle2, cls: 'badge-green'  },
  REJECTED:         { label: 'Rechazada', icon: XCircle,       cls: 'badge-red'    },
  COMPLETED:        { label: 'Completada', icon: CheckCircle2, cls: 'badge-green'  },
  PENDING:          { label: 'Pendiente',  icon: Clock,        cls: 'badge-amber'  },
  FAILED:           { label: 'Fallida',    icon: XCircle,      cls: 'badge-red'    },
};

export default function InvoicesPage() {
  const [page, setPage] = useState(0);
  const [search, setSearch] = useState('');
  const [selected, setSelected] = useState<Sale | null>(null);

  const { data, isLoading, refetch, isFetching } = useQuery({
    queryKey: ['recent-sales', page],
    queryFn: () => reportsApi.recent(page, 20),
    staleTime: 10_000,
  });

  const sales: Sale[] = data?.content ?? [];
  const totalPages: number = data?.totalPages ?? 1;
  const totalElements: number = data?.totalElements ?? 0;

  const filtered = sales.filter(s =>
    !search ||
    s.nombreCliente?.toLowerCase().includes(search.toLowerCase()) ||
    s.nitCliente?.includes(search) ||
    s.cuf?.toLowerCase().includes(search.toLowerCase()) ||
    String(s.id).includes(search)
  );

  return (
    <div className="h-full flex overflow-hidden p-4 gap-4">

      {/* ── List panel ──────────────────────────────────────────────────── */}
      <div className="flex-1 flex flex-col gap-4 overflow-hidden min-w-0">
        <div className="flex items-center justify-between shrink-0">
          <div>
            <h1 className="page-title">Facturas</h1>
            <p className="text-sm text-slate-500 mt-0.5">{totalElements} registros</p>
          </div>
          <button onClick={() => refetch()} disabled={isFetching} className="pos-btn-ghost text-xs">
            <RefreshCw className={clsx('w-3.5 h-3.5', isFetching && 'animate-spin')}/>
            Actualizar
          </button>
        </div>

        {/* Search */}
        <div className="relative shrink-0">
          <Search className="absolute left-3 top-1/2 -translate-y-1/2 w-4 h-4 text-slate-500"/>
          <input value={search} onChange={e => setSearch(e.target.value)}
            className="pos-input pl-9 max-w-sm"
            placeholder="Buscar por nombre, NIT, CUF o N°…"/>
        </div>

        {/* Table */}
        <div className="pos-card flex-1 overflow-hidden flex flex-col">
          <div className="overflow-auto flex-1 scrollbar-thin">
            <table className="w-full">
              <thead className="sticky top-0">
                <tr>
                  {['N°','Cliente','Fecha','Total','Estado','SIAT','CUF'].map(h => (
                    <th key={h} className="table-th whitespace-nowrap">{h}</th>
                  ))}
                </tr>
              </thead>
              <tbody>
                {isLoading ? (
                  [...Array(8)].map((_, i) => (
                    <tr key={i}>
                      {[...Array(7)].map((_, j) => (
                        <td key={j} className="table-td">
                          <div className="h-4 bg-white/5 rounded animate-pulse"/>
                        </td>
                      ))}
                    </tr>
                  ))
                ) : filtered.length === 0 ? (
                  <tr>
                    <td colSpan={7} className="text-center py-16 text-slate-500">
                      <FileText className="w-10 h-10 mx-auto mb-3 opacity-20"/>
                      <p className="text-sm">Sin resultados</p>
                    </td>
                  </tr>
                ) : filtered.map(s => {
                  const st = statusConfig[s.siatStatus ?? s.status] ?? statusConfig['PENDING'];
                  const StatusIcon = st.icon;
                  return (
                    <tr key={s.id}
                      onClick={() => setSelected(s)}
                      className={clsx(
                        'cursor-pointer transition-colors hover:bg-white/[0.03]',
                        selected?.id === s.id && 'bg-blue-600/10'
                      )}>
                      <td className="table-td">
                        <span className="font-mono text-xs text-blue-400">#{s.id}</span>
                      </td>
                      <td className="table-td">
                        <div className="font-medium text-sm text-white max-w-[140px] truncate">
                          {s.nombreCliente}
                        </div>
                        <div className="text-xs text-slate-500 font-mono">{s.nitCliente}</div>
                      </td>
                      <td className="table-td text-xs text-slate-400 whitespace-nowrap">
                        {fmtDate(s.createdAt)}
                      </td>
                      <td className="table-td font-semibold text-white whitespace-nowrap">
                        {fmt(s.montoTotal)}
                      </td>
                      <td className="table-td">
                        <span className={clsx('badge', statusConfig[s.status]?.cls ?? 'badge-gray')}>
                          {statusConfig[s.status]?.label ?? s.status}
                        </span>
                      </td>
                      <td className="table-td">
                        <div className={clsx('flex items-center gap-1', st.cls.replace('badge-','text-').replace('green','emerald-400').replace('amber','amber-400').replace('red','red-400').replace('gray','slate-400'))}>
                          <StatusIcon className="w-3.5 h-3.5 shrink-0"/>
                          <span className="text-xs">{st.label}</span>
                        </div>
                      </td>
                      <td className="table-td">
                        {s.cuf ? (
                          <span className="font-mono text-[10px] text-emerald-400 truncate block max-w-[120px]">
                            {s.cuf.substring(0, 20)}…
                          </span>
                        ) : <span className="text-slate-600 text-xs">—</span>}
                      </td>
                    </tr>
                  );
                })}
              </tbody>
            </table>
          </div>

          {/* Pagination */}
          {totalPages > 1 && (
            <div className="flex items-center justify-between px-4 py-2.5 shrink-0"
                 style={{borderTop:'1px solid var(--pos-border)',background:'var(--pos-surface2)'}}>
              <span className="text-xs text-slate-500">
                Página {page + 1} de {totalPages}
              </span>
              <div className="flex gap-1">
                <button onClick={() => setPage(p => Math.max(0, p - 1))}
                  disabled={page === 0}
                  className="pos-btn-ghost px-3 py-1.5 text-xs disabled:opacity-30">
                  ← Anterior
                </button>
                <button onClick={() => setPage(p => Math.min(totalPages - 1, p + 1))}
                  disabled={page >= totalPages - 1}
                  className="pos-btn-ghost px-3 py-1.5 text-xs disabled:opacity-30">
                  Siguiente →
                </button>
              </div>
            </div>
          )}
        </div>
      </div>

      {/* ── Detail panel ────────────────────────────────────────────────── */}
      {selected && (
        <div className="w-80 shrink-0 flex flex-col gap-3">
          <div className="pos-card p-5 flex-1 overflow-auto scrollbar-thin">
            <div className="flex items-start justify-between mb-4">
              <div>
                <h2 className="font-bold text-white">Venta #{selected.id}</h2>
                <p className="text-xs text-slate-500 mt-0.5">{fmtDate(selected.createdAt)}</p>
              </div>
              <button onClick={() => setSelected(null)}
                className="text-slate-500 hover:text-white p-1 transition-colors">
                <XCircle className="w-4 h-4"/>
              </button>
            </div>

            {/* Client */}
            <div className="rounded-lg p-3 mb-3" style={{background:'var(--pos-bg)',border:'1px solid var(--pos-border)'}}>
              <div className="text-xs text-slate-500 mb-1">Cliente</div>
              <div className="font-medium text-white text-sm">{selected.nombreCliente}</div>
              <div className="font-mono text-xs text-slate-400 mt-0.5">NIT: {selected.nitCliente}</div>
            </div>

            {/* CUF */}
            {selected.cuf && (
              <div className="rounded-lg p-3 mb-3" style={{background:'var(--pos-bg)',border:'1px solid rgba(16,185,129,.2)'}}>
                <div className="flex items-center gap-1.5 mb-1.5">
                  <CheckCircle2 className="w-3.5 h-3.5 text-emerald-400"/>
                  <span className="text-xs font-bold text-emerald-400 uppercase tracking-widest">CUF</span>
                </div>
                <p className="cuf-text">{selected.cuf}</p>
              </div>
            )}

            {/* SIAT status */}
            <div className="grid grid-cols-2 gap-2 mb-3">
              <div className="rounded-lg p-2.5" style={{background:'var(--pos-bg)',border:'1px solid var(--pos-border)'}}>
                <div className="text-xs text-slate-500 mb-0.5">Estado venta</div>
                <span className={clsx('badge', statusConfig[selected.status]?.cls)}>
                  {statusConfig[selected.status]?.label ?? selected.status}
                </span>
              </div>
              <div className="rounded-lg p-2.5" style={{background:'var(--pos-bg)',border:'1px solid var(--pos-border)'}}>
                <div className="text-xs text-slate-500 mb-0.5">Estado SIAT</div>
                <span className={clsx('badge', statusConfig[selected.siatStatus ?? '']?.cls ?? 'badge-gray')}>
                  {statusConfig[selected.siatStatus ?? '']?.label ?? selected.siatStatus ?? '—'}
                </span>
              </div>
            </div>

            {/* Contingency warning */}
            {selected.siatStatus === 'QUEUED_FOR_RETRY' && (
              <div className="flex items-start gap-2 p-3 rounded-lg mb-3"
                   style={{background:'rgba(245,158,11,.08)',border:'1px solid rgba(245,158,11,.2)'}}>
                <AlertCircle className="w-4 h-4 text-amber-400 shrink-0 mt-0.5"/>
                <p className="text-xs text-amber-300">
                  Esta factura está en modo contingencia y será enviada a SIN dentro del plazo de 48 horas.
                </p>
              </div>
            )}

            {/* Total */}
            <div className="rounded-lg p-3 flex justify-between items-center"
                 style={{background:'var(--pos-bg)',border:'1px solid var(--pos-border)'}}>
              <span className="text-sm text-slate-400">Total Facturado</span>
              <span className="text-xl font-bold text-white">{fmt(selected.montoTotal)}</span>
            </div>

            {/* Actions */}
            <div className="mt-4 flex gap-2">
              <button className="pos-btn-ghost flex-1 text-xs py-2">
                <Download className="w-3.5 h-3.5"/> PDF
              </button>
              <button className="pos-btn-ghost flex-1 text-xs py-2"
                onClick={() => navigator.clipboard.writeText(selected.cuf ?? '').then(() => {})}>
                Copiar CUF
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
