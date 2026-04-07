import { useState } from 'react';
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query';
import { inventoryApi } from '@/api';
import { Package, Search, Edit2, Check, X, AlertTriangle } from 'lucide-react';
import clsx from 'clsx';
import toast from 'react-hot-toast';

interface Product {
  skuId: string; nombre: string; categoria: string;
  codigoBarra: string; cantidad: number; precioVenta: number; precioCosto?: number;
}

export default function InventoryPage() {
  const qc = useQueryClient();
  const [search, setSearch] = useState('');
  const [editRow, setEditRow] = useState<string | null>(null);
  const [editQty, setEditQty] = useState(0);

  const { data: products = [], isLoading } = useQuery<Product[]>({
    queryKey: ['products'],
    queryFn: inventoryApi.list,
  });

  const adjustMut = useMutation({
    mutationFn: ({ sku, qty }: { sku: string; qty: number }) =>
      inventoryApi.adjust(sku, qty),
    onSuccess: (_, vars) => {
      toast.success(`Stock actualizado: ${vars.sku} → ${vars.qty}`);
      qc.invalidateQueries({ queryKey: ['products'] });
      setEditRow(null);
    },
    onError: () => toast.error('Error al actualizar stock'),
  });

  const filtered = products.filter(p =>
    !search || p.nombre.toLowerCase().includes(search.toLowerCase()) ||
    p.skuId.toLowerCase().includes(search.toLowerCase()) ||
    p.codigoBarra?.includes(search)
  );

  const lowStock  = products.filter(p => p.cantidad > 0 && p.cantidad <= 10).length;
  const outOfStock = products.filter(p => p.cantidad === 0).length;

  return (
    <div className="h-full flex flex-col overflow-hidden p-4 gap-4">
      {/* Header */}
      <div className="flex items-center justify-between shrink-0">
        <div>
          <h1 className="page-title">Inventario</h1>
          <p className="text-sm text-slate-500 mt-0.5">{products.length} productos registrados</p>
        </div>
        <div className="flex gap-3">
          {lowStock > 0 && (
            <div className="badge-amber py-1.5 px-3 gap-1.5">
              <AlertTriangle className="w-3.5 h-3.5"/>
              {lowStock} bajo stock
            </div>
          )}
          {outOfStock > 0 && (
            <div className="badge-red py-1.5 px-3 gap-1.5">
              <X className="w-3.5 h-3.5"/>
              {outOfStock} sin stock
            </div>
          )}
        </div>
      </div>

      {/* Search */}
      <div className="relative shrink-0">
        <Search className="absolute left-3 top-1/2 -translate-y-1/2 w-4 h-4 text-slate-500"/>
        <input value={search} onChange={e => setSearch(e.target.value)}
          className="pos-input pl-9 max-w-sm" placeholder="Buscar por nombre, SKU o código de barras…"/>
      </div>

      {/* Table */}
      <div className="pos-card flex-1 overflow-hidden flex flex-col">
        <div className="overflow-auto flex-1 scrollbar-thin">
          <table className="w-full">
            <thead className="sticky top-0">
              <tr>
                {['SKU','Nombre','Categoría','Cód. Barras','Stock','Precio Venta','Costo','Estado','Acciones'].map(h=>(
                  <th key={h} className="table-th">{h}</th>
                ))}
              </tr>
            </thead>
            <tbody>
              {isLoading ? [...Array(8)].map((_,i)=>(
                <tr key={i}>
                  {[...Array(9)].map((_,j)=>(
                    <td key={j} className="table-td"><div className="h-4 bg-white/5 rounded animate-pulse"/></td>
                  ))}
                </tr>
              )) : filtered.map(p => (
                <tr key={p.skuId} className="hover:bg-white/[0.02] transition-colors">
                  <td className="table-td">
                    <span className="font-mono text-xs text-blue-400">{p.skuId}</span>
                  </td>
                  <td className="table-td">
                    <div className="font-medium text-sm text-white max-w-[180px] truncate">{p.nombre}</div>
                  </td>
                  <td className="table-td">
                    <span className="badge badge-blue">{p.categoria}</span>
                  </td>
                  <td className="table-td">
                    <span className="font-mono text-xs text-slate-400">{p.codigoBarra}</span>
                  </td>
                  <td className="table-td">
                    {editRow === p.skuId ? (
                      <input type="number" value={editQty} min={0}
                        onChange={e => setEditQty(Number(e.target.value))}
                        className="pos-input w-20 text-xs py-1"
                        autoFocus/>
                    ) : (
                      <span className={clsx('font-bold', p.cantidad===0?'text-red-400':p.cantidad<=10?'text-amber-400':'text-white')}>
                        {p.cantidad}
                      </span>
                    )}
                  </td>
                  <td className="table-td">
                    <span className="font-semibold text-white">
                      Bs. {Number(p.precioVenta).toFixed(2)}
                    </span>
                  </td>
                  <td className="table-td text-slate-400 text-sm">
                    {p.precioCosto ? `Bs. ${Number(p.precioCosto).toFixed(2)}` : '—'}
                  </td>
                  <td className="table-td">
                    <span className={clsx('badge',
                      p.cantidad===0?'badge-red':p.cantidad<=10?'badge-amber':'badge-green')}>
                      {p.cantidad===0?'Sin stock':p.cantidad<=10?'Bajo':'OK'}
                    </span>
                  </td>
                  <td className="table-td">
                    <div className="flex items-center gap-1">
                      {editRow === p.skuId ? (
                        <>
                          <button onClick={() => adjustMut.mutate({ sku: p.skuId, qty: editQty })}
                            className="p-1.5 rounded-lg bg-emerald-500/15 text-emerald-400 hover:bg-emerald-500/25 transition-colors">
                            <Check className="w-3.5 h-3.5"/>
                          </button>
                          <button onClick={() => setEditRow(null)}
                            className="p-1.5 rounded-lg bg-red-500/10 text-red-400 hover:bg-red-500/20 transition-colors">
                            <X className="w-3.5 h-3.5"/>
                          </button>
                        </>
                      ) : (
                        <button onClick={() => { setEditRow(p.skuId); setEditQty(p.cantidad); }}
                          className="p-1.5 rounded-lg hover:bg-white/5 text-slate-400 hover:text-white transition-colors">
                          <Edit2 className="w-3.5 h-3.5"/>
                        </button>
                      )}
                    </div>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>
    </div>
  );
}
