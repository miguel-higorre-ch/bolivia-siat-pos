import { useState, useEffect, useRef, useCallback } from 'react';
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query';
import { inventoryApi, posApi } from '@/api';
import { useCart, type CartItem } from '@/hooks/useCart';
import { useAuthStore } from '@/store/auth';
import {
  ShoppingCart, Plus, Minus, Trash2, Search, Barcode,
  CheckCircle2, AlertCircle, Loader2, Receipt, RotateCcw,
  CreditCard, Banknote, ArrowUpRight, X, ChevronDown
} from 'lucide-react';
import clsx from 'clsx';
import toast from 'react-hot-toast';

const fmt = (n: number) =>
  new Intl.NumberFormat('es-BO', { style: 'currency', currency: 'BOB' }).format(n);

const STEPS = [
  'Validando carrito…',
  'Conectando con SIAT Bolivia…',
  'Emitiendo factura electrónica…',
  'Registrando en SIN…',
  'Actualizando inventario…',
];

interface Product {
  skuId: string; nombre: string; categoria: string;
  codigoBarra: string; cantidad: number; precioVenta: number;
}

type Phase = 'idle' | 'loading' | 'success' | 'error';
interface CheckoutResult {
  saleId: number; cuf: string; codigoRecepcion: string | null;
  siatStatus: string; montoTotal: number; nombreCliente: string;
  fechaEmision: string; contingency: boolean; message: string;
}

export default function PosPage() {
  const { items, total, addItem, removeItem, updateQty, clearCart } = useCart();
  const user = useAuthStore(s => s.user);
  const qc = useQueryClient();

  // UI state
  const [category, setCategory] = useState('Todos');
  const [search, setSearch] = useState('');
  const [barcodeInput, setBarcodeInput] = useState('');
  const barcodeRef = useRef<HTMLInputElement>(null);

  // Customer
  const [nit, setNit] = useState('');
  const [nombre, setNombre] = useState('');
  const [metodoPago, setMetodoPago] = useState(1);
  const [discountOpen, setDiscountOpen] = useState(false);
  const [globalDisc, setGlobalDisc] = useState(0);

  // Checkout state
  const [phase, setPhase] = useState<Phase>('idle');
  const [step, setStep] = useState(0);
  const [result, setResult] = useState<CheckoutResult | null>(null);
  const [errorMsg, setErrorMsg] = useState('');

  // Products
  const { data: products = [], isLoading } = useQuery<Product[]>({
    queryKey: ['products'],
    queryFn: inventoryApi.list,
    staleTime: 30_000,
  });
  const { data: categories = [] } = useQuery<string[]>({
    queryKey: ['categories'],
    queryFn: inventoryApi.categories,
  });

  // Filtered products
  const allCats = ['Todos', ...categories];
  const filtered = products.filter(p => {
    const inCat = category === 'Todos' || p.categoria === category;
    const inSearch = !search || p.nombre.toLowerCase().includes(search.toLowerCase())
      || p.skuId.toLowerCase().includes(search.toLowerCase());
    return inCat && inSearch;
  });

  // Barcode scanner — auto-focus, handle Enter
  const handleBarcode = useCallback(async (e: React.KeyboardEvent) => {
    if (e.key !== 'Enter' || !barcodeInput.trim()) return;
    try {
      const p: Product = await inventoryApi.byBarcode(barcodeInput.trim());
      addItem(p);
      setBarcodeInput('');
      toast.success(`${p.nombre} agregado`);
    } catch {
      toast.error('Producto no encontrado: ' + barcodeInput);
      setBarcodeInput('');
    }
  }, [barcodeInput, addItem]);

  // Loading step animation
  useEffect(() => {
    if (phase !== 'loading') return;
    setStep(0);
    const id = setInterval(() => setStep(s => Math.min(s + 1, STEPS.length - 1)), 500);
    return () => clearInterval(id);
  }, [phase]);

  // Checkout mutation
  const checkoutMutation = useMutation({
    mutationFn: () => posApi.checkout({
      nitCliente: nit.trim(),
      nombreCliente: nombre.trim(),
      codigoMetodoPago: metodoPago,
      descuentoAdicional: globalDisc,
      posTerminalId: 'POS-001',
      cashierUserId: user?.username ?? 'CAJERO',
      items: items.map(i => ({
        skuId: i.skuId, descripcion: i.descripcion,
        cantidad: i.cantidad, precioUnitario: i.precioUnitario, descuento: i.descuento,
      })),
    }),
    onMutate: () => { setPhase('loading'); setErrorMsg(''); },
    onSuccess: (data) => {
      setResult(data);
      setPhase('success');
      qc.invalidateQueries({ queryKey: ['products'] });
      qc.invalidateQueries({ queryKey: ['report-today'] });
    },
    onError: (err: any) => {
      setErrorMsg(err?.response?.data?.message ?? err.message ?? 'Error al procesar venta');
      setPhase('error');
    },
  });

  const canCheckout = items.length > 0 && nit.trim().length > 0 && nombre.trim().length > 0;
  const finalTotal  = Math.max(total - globalDisc, 0);

  // Reset
  const resetAll = () => {
    clearCart(); setNit(''); setNombre(''); setMetodoPago(1);
    setGlobalDisc(0); setPhase('idle'); setResult(null); setErrorMsg('');
    barcodeRef.current?.focus();
  };

  // ── SUCCESS SCREEN ───────────────────────────────────────────────────────
  if (phase === 'success' && result) {
    return (
      <div className="h-full flex items-center justify-center p-6 overflow-auto">
        <div className="w-full max-w-md">
          <div className="pos-card p-8 text-center">
            <div className="relative inline-flex mb-5">
              <div className="w-20 h-20 rounded-full bg-emerald-500/15 border border-emerald-500/25 flex items-center justify-center">
                <CheckCircle2 className="w-10 h-10 text-emerald-400"/>
              </div>
              <div className="absolute inset-0 rounded-full border-2 border-emerald-400/30 animate-ping"/>
            </div>
            <h2 className="text-xl font-bold text-white mb-1">
              {result.contingency ? 'Venta en contingencia' : '¡Venta completada!'}
            </h2>
            <p className="text-slate-400 text-sm mb-5">{result.message}</p>

            {/* CUF */}
            <div className="rounded-xl p-4 mb-4 text-left" style={{background:'var(--pos-bg)',border:'1px solid rgba(16,185,129,.2)'}}>
              <div className="flex items-center gap-2 mb-2">
                <Receipt className="w-4 h-4 text-emerald-400"/>
                <span className="text-xs font-bold text-emerald-400 uppercase tracking-widest">CUF</span>
              </div>
              <p className="cuf-text">{result.cuf}</p>
              {result.codigoRecepcion && (
                <div className="mt-2 pt-2" style={{borderTop:'1px solid var(--pos-border)'}}>
                  <div className="text-xs text-slate-500">Recepción SIN:</div>
                  <div className="font-mono text-xs text-slate-300 mt-0.5">{result.codigoRecepcion}</div>
                </div>
              )}
            </div>

            {/* Summary grid */}
            <div className="grid grid-cols-2 gap-2 mb-5">
              {[['Venta','#'+result.saleId],['Cliente',result.nombreCliente],
                ['Total',fmt(result.montoTotal)],['SIAT',result.siatStatus]].map(([l,v])=>(
                <div key={l} className="rounded-lg p-2.5 text-left" style={{background:'var(--pos-bg)',border:'1px solid var(--pos-border)'}}>
                  <div className="text-xs text-slate-500">{l}</div>
                  <div className="text-sm font-medium text-white truncate">{v}</div>
                </div>
              ))}
            </div>

            {result.contingency && (
              <div className="flex items-start gap-2 p-3 rounded-lg mb-4 text-left"
                   style={{background:'rgba(245,158,11,.08)',border:'1px solid rgba(245,158,11,.2)'}}>
                <AlertCircle className="w-4 h-4 text-amber-400 shrink-0 mt-0.5"/>
                <p className="text-xs text-amber-300">Factura en modo contingencia. Se enviará a SIN dentro de 48 horas.</p>
              </div>
            )}
            <button onClick={resetAll} className="pos-btn-primary w-full py-3 text-base">
              <RotateCcw className="w-4 h-4"/> Nueva Venta
            </button>
          </div>
        </div>
      </div>
    );
  }

  // ── MAIN POS ─────────────────────────────────────────────────────────────
  return (
    <div className="flex h-full overflow-hidden">

      {/* ── LEFT: Products ──────────────────────────────────────────────── */}
      <div className="flex-1 flex flex-col overflow-hidden" style={{borderRight:'1px solid var(--pos-border)'}}>

        {/* Toolbar */}
        <div className="px-4 py-3 flex gap-2 shrink-0" style={{borderBottom:'1px solid var(--pos-border)',background:'var(--pos-surface)'}}>
          {/* Barcode */}
          <div className="relative">
            <Barcode className="absolute left-2.5 top-1/2 -translate-y-1/2 w-4 h-4 text-slate-500"/>
            <input ref={barcodeRef} value={barcodeInput}
              onChange={e=>setBarcodeInput(e.target.value)}
              onKeyDown={handleBarcode}
              className="pos-input pl-8 w-44 text-xs" placeholder="Código de barras…"/>
          </div>
          {/* Search */}
          <div className="relative flex-1">
            <Search className="absolute left-2.5 top-1/2 -translate-y-1/2 w-4 h-4 text-slate-500"/>
            <input value={search} onChange={e=>setSearch(e.target.value)}
              className="pos-input pl-8 text-xs w-full" placeholder="Buscar producto…"/>
            {search && <button onClick={()=>setSearch('')} className="absolute right-2.5 top-1/2 -translate-y-1/2 text-slate-500 hover:text-white"><X className="w-3.5 h-3.5"/></button>}
          </div>
        </div>

        {/* Category tabs */}
        <div className="flex gap-1 px-4 py-2 overflow-x-auto shrink-0 scrollbar-thin" style={{borderBottom:'1px solid var(--pos-border)'}}>
          {allCats.map(cat => (
            <button key={cat} onClick={()=>setCategory(cat)}
              className={clsx('px-3 py-1.5 rounded-lg text-xs font-medium whitespace-nowrap transition-all',
                category===cat ? 'bg-blue-600 text-white' : 'text-slate-400 hover:text-white hover:bg-white/5')}>
              {cat}
            </button>
          ))}
        </div>

        {/* Product grid */}
        <div className="flex-1 overflow-y-auto p-4 scrollbar-thin">
          {isLoading ? (
            <div className="grid grid-cols-3 xl:grid-cols-4 gap-3">
              {[...Array(12)].map((_,i)=>(
                <div key={i} className="pos-card h-28 animate-pulse"/>
              ))}
            </div>
          ) : filtered.length === 0 ? (
            <div className="text-center py-20 text-slate-500">
              <Search className="w-10 h-10 mx-auto mb-3 opacity-30"/>
              <p className="text-sm">Sin productos en esta categoría</p>
            </div>
          ) : (
            <div className="grid grid-cols-3 xl:grid-cols-4 gap-3">
              {filtered.map(p => {
                const inCart = items.find(i=>i.skuId===p.skuId);
                const outOfStock = p.cantidad === 0;
                return (
                  <button key={p.skuId} onClick={()=>{ if(!outOfStock){ addItem(p); }}}
                    disabled={outOfStock}
                    className={clsx('product-card text-left', inCart&&'in-cart', outOfStock&&'opacity-40 cursor-not-allowed grayscale')}>
                    <div className="flex justify-between items-start mb-2">
                      <span className="text-[10px] font-mono text-slate-500 bg-white/5 px-1.5 py-0.5 rounded">
                        {p.skuId.replace('SKU-','')}
                      </span>
                      {inCart && (
                        <span className="text-[10px] bg-blue-600 text-white px-1.5 py-0.5 rounded-full font-bold">
                          ×{inCart.cantidad}
                        </span>
                      )}
                    </div>
                    <div className="text-xs font-medium text-white leading-snug mb-2 line-clamp-2 min-h-[2.5rem]">
                      {p.nombre}
                    </div>
                    <div className="flex items-end justify-between">
                      <span className="text-sm font-bold text-blue-400">{fmt(p.precioVenta)}</span>
                      <span className={clsx('badge text-[10px]',
                        p.cantidad > 20 ? 'badge-green' : p.cantidad > 0 ? 'badge-amber' : 'badge-red')}>
                        {p.cantidad > 0 ? `${p.cantidad}u` : 'Sin stock'}
                      </span>
                    </div>
                  </button>
                );
              })}
            </div>
          )}
        </div>
      </div>

      {/* ── RIGHT: Cart + Checkout ─────────────────────────────────────── */}
      <div className="w-80 xl:w-96 shrink-0 flex flex-col overflow-hidden">

        {/* Cart header */}
        <div className="px-4 py-3 flex items-center justify-between shrink-0"
             style={{borderBottom:'1px solid var(--pos-border)',background:'var(--pos-surface)'}}>
          <div className="flex items-center gap-2">
            <ShoppingCart className="w-4 h-4 text-slate-400"/>
            <span className="text-sm font-semibold text-white">Carrito</span>
            {items.length>0 && (
              <span className="bg-blue-600 text-white text-[10px] font-bold w-5 h-5 rounded-full flex items-center justify-center">
                {items.length}
              </span>
            )}
          </div>
          {items.length>0 && (
            <button onClick={clearCart} className="text-xs text-slate-500 hover:text-red-400 transition-colors">
              Vaciar
            </button>
          )}
        </div>

        {/* Cart items */}
        <div className="flex-1 overflow-y-auto px-3 py-2 space-y-1.5 scrollbar-thin">
          {items.length===0 ? (
            <div className="text-center py-12 text-slate-600">
              <ShoppingCart className="w-10 h-10 mx-auto mb-2 opacity-20"/>
              <p className="text-sm">Carrito vacío</p>
              <p className="text-xs mt-1 text-slate-700">Escanea o selecciona productos</p>
            </div>
          ) : items.map((item: CartItem) => (
            <div key={item.skuId} className="pos-surface2 px-3 py-2.5 flex items-center gap-2">
              <div className="flex-1 min-w-0">
                <div className="text-xs font-medium text-white truncate">{item.descripcion}</div>
                <div className="text-[10px] text-slate-500 mt-0.5">{fmt(item.precioUnitario)} c/u</div>
              </div>
              <div className="flex items-center gap-1 shrink-0">
                <button onClick={()=>updateQty(item.skuId, item.cantidad-1)}
                  className="w-6 h-6 rounded-md flex items-center justify-center text-slate-400 hover:text-white hover:bg-white/10 transition-colors">
                  <Minus className="w-3 h-3"/>
                </button>
                <span className="w-6 text-center text-xs font-bold text-white">{item.cantidad}</span>
                <button onClick={()=>updateQty(item.skuId, item.cantidad+1)}
                  className="w-6 h-6 rounded-md flex items-center justify-center text-slate-400 hover:text-white hover:bg-white/10 transition-colors">
                  <Plus className="w-3 h-3"/>
                </button>
              </div>
              <div className="text-xs font-bold text-white shrink-0 w-14 text-right">
                {fmt(item.subTotal)}
              </div>
              <button onClick={()=>removeItem(item.skuId)}
                className="text-slate-600 hover:text-red-400 transition-colors ml-1 shrink-0">
                <Trash2 className="w-3.5 h-3.5"/>
              </button>
            </div>
          ))}
        </div>

        {/* Customer + checkout */}
        <div className="shrink-0 px-3 pb-3 pt-2 space-y-2" style={{borderTop:'1px solid var(--pos-border)'}}>
          <input value={nit} onChange={e=>setNit(e.target.value)}
            className="pos-input text-xs" placeholder="NIT / CI del cliente *"
            disabled={phase==='loading'}/>
          <input value={nombre} onChange={e=>setNombre(e.target.value)}
            className="pos-input text-xs" placeholder="Nombre / Razón social *"
            disabled={phase==='loading'}/>

          {/* Payment method */}
          <div className="grid grid-cols-3 gap-1.5">
            {[[1,'Efectivo',<Banknote className="w-3 h-3"/>],
              [2,'Tarjeta',<CreditCard className="w-3 h-3"/>],
              [3,'Transfer',<ArrowUpRight className="w-3 h-3"/>]].map(([v,l,ic])=>(
              <button key={Number(v)} onClick={()=>setMetodoPago(Number(v))}
                className={clsx('flex items-center justify-center gap-1 py-2 rounded-lg text-[11px] font-medium transition-all',
                  metodoPago===v ? 'bg-blue-600 text-white' : 'text-slate-400 hover:bg-white/5')}
                style={metodoPago!==v ? {background:'var(--pos-bg)',border:'1px solid var(--pos-border)'} : {}}>
                {ic as React.ReactNode}{l as string}
              </button>
            ))}
          </div>

          {/* Discount */}
          <div>
            <button onClick={()=>setDiscountOpen(!discountOpen)}
              className="flex items-center gap-1 text-xs text-slate-500 hover:text-slate-300 transition-colors">
              <ChevronDown className={clsx('w-3 h-3 transition-transform', discountOpen&&'rotate-180')}/>
              Descuento adicional {globalDisc>0&&<span className="text-blue-400">(-{fmt(globalDisc)})</span>}
            </button>
            {discountOpen && (
              <input type="number" value={globalDisc} min={0}
                onChange={e=>setGlobalDisc(Math.max(0,Number(e.target.value)))}
                className="pos-input text-xs mt-1" placeholder="0.00"/>
            )}
          </div>

          {/* Total */}
          <div className="flex items-center justify-between py-2"
               style={{borderTop:'1px solid var(--pos-border)',borderBottom:'1px solid var(--pos-border)'}}>
            <div className="text-sm text-slate-400">
              {globalDisc>0 && <div className="text-xs line-through text-slate-600">{fmt(total)}</div>}
              TOTAL
            </div>
            <span className="text-2xl font-bold text-white">{fmt(finalTotal)}</span>
          </div>

          {/* Error */}
          {phase==='error' && (
            <div className="flex items-start gap-2 p-2.5 rounded-lg text-xs"
                 style={{background:'rgba(239,68,68,.08)',border:'1px solid rgba(239,68,68,.2)'}}>
              <AlertCircle className="w-4 h-4 text-red-400 shrink-0 mt-0.5"/>
              <div className="text-red-300">{errorMsg}</div>
            </div>
          )}

          {/* Checkout button */}
          <button onClick={()=>checkoutMutation.mutate()}
            disabled={!canCheckout || phase==='loading'}
            className={clsx('w-full py-4 rounded-xl font-bold text-sm transition-all duration-200',
              !canCheckout||phase==='loading' ? 'opacity-50 cursor-not-allowed' : '',
              phase==='loading' ? 'bg-blue-600/40 text-blue-300' : 'pos-btn-green')}
            style={phase!=='loading'&&canCheckout ? {background:'#059669',fontSize:'1rem',padding:'1rem'} : {}}>
            {phase==='loading' ? (
              <div className="flex flex-col items-center gap-1">
                <div className="flex items-center gap-2">
                  <Loader2 className="w-4 h-4 animate-spin"/>
                  <span>Procesando…</span>
                </div>
                <span className="text-xs font-normal text-blue-300 animate-pulse">{STEPS[step]}</span>
              </div>
            ) : (
              <div className="flex items-center justify-center gap-2">
                <Receipt className="w-5 h-5"/>
                Finalizar Venta
              </div>
            )}
          </button>
          {!canCheckout && phase==='idle' && (
            <p className="text-center text-[11px] text-slate-600">
              {items.length===0 ? 'Agrega productos al carrito' : 'Completa NIT y nombre del cliente'}
            </p>
          )}
        </div>
      </div>
    </div>
  );
}
