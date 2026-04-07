/**
 * CheckoutComponent.tsx
 *
 * Full POS checkout screen built with:
 *   - React 19 useState / useEffect for state management
 *   - useCart custom hook for cart operations
 *   - Axios via posApi for the backend call
 *   - Tailwind CSS dark theme (POS-optimised — high contrast, touch-friendly)
 *
 * Key UX flows:
 *   1. Cashier fills NIT + name, picks products from grid
 *   2. Clicks "Finalizar Venta" → loading state with animated step display
 *   3. Backend calls MockSiatClient (1.5s delay) → returns CUF
 *   4. Success screen shows CUF prominently — cashier prints receipt
 *   5. "Nueva Venta" resets all state
 */

import { useState, useEffect, useCallback } from 'react'
import {
  ShoppingCart, Trash2, Plus, Minus, CheckCircle2,
  AlertCircle, Loader2, Receipt, RotateCcw,
  Package, Zap, Wifi, WifiOff,
} from 'lucide-react'
import axios from 'axios'
import type { CheckoutResponse, CheckoutState, Product } from '@/types'
import { posApi, inventoryApi } from '@/api'
import { useCart } from '@/hooks/useCart'
import clsx from 'clsx'

// ─── Loading steps shown during the 1.5s SIAT mock delay ─────────────────────
const LOADING_STEPS = [
  'Validando carrito...',
  'Conectando con SIAT...',
  'Emitiendo factura electrónica...',
  'Decrementando inventario...',
  'Finalizando venta...',
]

// ─── Helpers ──────────────────────────────────────────────────────────────────
const fmt = (n: number) =>
  new Intl.NumberFormat('es-BO', { style: 'currency', currency: 'BOB' }).format(n)

export default function CheckoutComponent() {
  // ── Cart state ────────────────────────────────────────────────────────────
  const { items, total, addItem, removeItem, updateQty, clearCart } = useCart()

  // ── Customer data ─────────────────────────────────────────────────────────
  const [nitCliente,    setNitCliente]    = useState('')
  const [nombreCliente, setNombreCliente] = useState('')
  const [metodoPago,    setMetodoPago]    = useState(1)

  // ── Checkout state machine ────────────────────────────────────────────────
  const [checkoutState, setCheckoutState] = useState<CheckoutState>({ phase: 'idle' })

  // ── Products (loaded from inventory API) ──────────────────────────────────
  const [products,        setProducts]        = useState<Product[]>([])
  const [productsLoading, setProductsLoading] = useState(true)

  // ── Loading step animation ────────────────────────────────────────────────
  const [stepIdx, setStepIdx] = useState(0)

  // ── Backend health ────────────────────────────────────────────────────────
  const [backendOnline, setBackendOnline] = useState<boolean | null>(null)

  // ── Load products on mount ────────────────────────────────────────────────
  useEffect(() => {
    inventoryApi.listStock()
      .then(setProducts)
      .catch(() => setProducts([]))
      .finally(() => setProductsLoading(false))
  }, [])

  // ── Check backend health ──────────────────────────────────────────────────
  useEffect(() => {
    posApi.health()
      .then(() => setBackendOnline(true))
      .catch(() => setBackendOnline(false))
  }, [])

  // ── Animate loading steps while checkout is in progress ───────────────────
  useEffect(() => {
    if (checkoutState.phase !== 'loading') return
    setStepIdx(0)
    const interval = setInterval(() => {
      setStepIdx(i => Math.min(i + 1, LOADING_STEPS.length - 1))
    }, 400)
    return () => clearInterval(interval)
  }, [checkoutState.phase])

  // ── Checkout handler ──────────────────────────────────────────────────────
  const handleCheckout = useCallback(async () => {
    if (items.length === 0 || !nitCliente.trim() || !nombreCliente.trim()) return

    setCheckoutState({ phase: 'loading', step: LOADING_STEPS[0] })

    try {
      const result: CheckoutResponse = await posApi.checkout({
        nitCliente:         nitCliente.trim(),
        nombreCliente:      nombreCliente.trim(),
        items:              items.map(i => ({
          skuId:          i.skuId,
          descripcion:    i.descripcion,
          cantidad:       i.cantidad,
          precioUnitario: i.precioUnitario,
          descuento:      i.descuento,
        })),
        descuentoAdicional: 0,
        codigoMetodoPago:   metodoPago,
        posTerminalId:      'POS-001',
        cashierUserId:      'CAJERO-DEMO',
      })

      setCheckoutState({ phase: 'success', result })
    } catch (err) {
      let message = 'Error desconocido al procesar la venta.'
      let code: string | undefined

      if (axios.isAxiosError(err)) {
        const data = err.response?.data
        message = data?.message ?? err.message
        code    = data?.errorCode
      }
      setCheckoutState({ phase: 'error', message, code })
    }
  }, [items, nitCliente, nombreCliente, metodoPago])

  // ── Reset ─────────────────────────────────────────────────────────────────
  const resetAll = useCallback(() => {
    clearCart()
    setNitCliente('')
    setNombreCliente('')
    setMetodoPago(1)
    setCheckoutState({ phase: 'idle' })
  }, [clearCart])

  const canCheckout =
    items.length > 0 && nitCliente.trim().length > 0 && nombreCliente.trim().length > 0

  // ═══════════════════════════════════════════════════════════════════════════
  // RENDER — SUCCESS SCREEN
  // ═══════════════════════════════════════════════════════════════════════════
  if (checkoutState.phase === 'success') {
    const { result } = checkoutState
    return (
      <div className="min-h-screen bg-[#0f1117] flex items-center justify-center p-6">
        <div className="w-full max-w-md animate-slide-up">
          {/* Success card */}
          <div className="pos-card p-8 text-center">
            {/* Icon */}
            <div className="relative inline-flex mb-6">
              <div className="w-20 h-20 rounded-full bg-emerald-500/20 border border-emerald-500/30
                              flex items-center justify-center">
                <CheckCircle2 className="w-10 h-10 text-emerald-400" />
              </div>
              <div className="absolute inset-0 rounded-full border-2 border-emerald-500/40
                              animate-pulse-ring" />
            </div>

            <h2 className="text-2xl font-bold text-white mb-1">
              {result.contingency ? 'Venta en contingencia' : '¡Venta completada!'}
            </h2>
            <p className="text-slate-400 text-sm mb-6">{result.message}</p>

            {/* CUF — the star of the show */}
            <div className="bg-[#0f1117] border border-emerald-500/30 rounded-xl p-5 mb-5 text-left">
              <div className="flex items-center gap-2 mb-3">
                <Receipt className="w-4 h-4 text-emerald-400" />
                <span className="text-xs font-semibold text-emerald-400 uppercase tracking-wider">
                  CUF — Código Único de Factura
                </span>
              </div>
              <p className="cuf-display">{result.cuf}</p>
              {result.codigoRecepcion && (
                <div className="mt-3 pt-3 border-t border-[#2a2d3a]">
                  <span className="text-xs text-slate-500">Código de recepción SIN:</span>
                  <p className="font-mono text-xs text-slate-300 mt-0.5">{result.codigoRecepcion}</p>
                </div>
              )}
            </div>

            {/* Sale summary */}
            <div className="grid grid-cols-2 gap-3 mb-6">
              {[
                ['N° Venta',  `#${result.saleId}`],
                ['Cliente',   result.nombreCliente],
                ['Total',     fmt(result.montoTotal)],
                ['Estado SIAT', result.siatStatus],
              ].map(([label, value]) => (
                <div key={label} className="bg-[#0f1117] rounded-lg p-3 text-left">
                  <div className="text-xs text-slate-500 mb-0.5">{label}</div>
                  <div className="text-sm font-medium text-white truncate">{value}</div>
                </div>
              ))}
            </div>

            {result.contingency && (
              <div className="flex items-start gap-2 p-3 mb-5 rounded-lg
                              bg-amber-500/10 border border-amber-500/20 text-left">
                <AlertCircle className="w-4 h-4 text-amber-400 shrink-0 mt-0.5" />
                <p className="text-xs text-amber-300 leading-relaxed">
                  La factura fue emitida en modo contingencia. 
                  Será enviada a SIN en las próximas 48 horas.
                </p>
              </div>
            )}

            <button onClick={resetAll} className="pos-btn-primary w-full text-base py-3">
              <RotateCcw className="w-4 h-4" /> Nueva Venta
            </button>
          </div>
        </div>
      </div>
    )
  }

  // ═══════════════════════════════════════════════════════════════════════════
  // RENDER — MAIN POS SCREEN
  // ═══════════════════════════════════════════════════════════════════════════
  return (
    <div className="min-h-screen bg-[#0f1117] flex flex-col">

      {/* ── Top bar ──────────────────────────────────────────────────────── */}
      <header className="border-b border-[#2a2d3a] px-6 py-3 flex items-center gap-4">
        <div className="flex items-center gap-2.5">
          <div className="w-8 h-8 rounded-lg bg-blue-600/20 border border-blue-500/30
                          flex items-center justify-center">
            <Zap className="w-4 h-4 text-blue-400" />
          </div>
          <div>
            <div className="font-bold text-white text-sm leading-tight">Lusan POS</div>
            <div className="text-[10px] text-slate-500 leading-tight">Bolivia — POC</div>
          </div>
        </div>

        {/* Bolivia stripe */}
        <div className="flex h-1 w-16 rounded-full overflow-hidden gap-0">
          <div className="flex-1 bg-red-600/70" />
          <div className="flex-1 bg-yellow-400/70" />
          <div className="flex-1 bg-green-600/70" />
        </div>

        <div className="flex-1" />

        {/* Backend status */}
        <div className={clsx(
          'flex items-center gap-1.5 text-xs px-2.5 py-1 rounded-full border',
          backendOnline === true  && 'bg-emerald-500/10 border-emerald-500/20 text-emerald-400',
          backendOnline === false && 'bg-red-500/10 border-red-500/20 text-red-400',
          backendOnline === null  && 'bg-slate-500/10 border-slate-500/20 text-slate-400',
        )}>
          {backendOnline === true  && <><Wifi className="w-3 h-3" /> Backend online</>}
          {backendOnline === false && <><WifiOff className="w-3 h-3" /> Backend offline</>}
          {backendOnline === null  && <><Loader2 className="w-3 h-3 animate-spin" /> Conectando...</>}
        </div>

        <div className="text-xs text-slate-500">POS-001</div>
      </header>

      {/* ── Main layout ───────────────────────────────────────────────────── */}
      <div className="flex flex-1 overflow-hidden">

        {/* ── LEFT: Product grid ─────────────────────────────────────────── */}
        <div className="flex-1 overflow-y-auto p-5 border-r border-[#2a2d3a]">
          <div className="flex items-center gap-2 mb-4">
            <Package className="w-4 h-4 text-slate-400" />
            <h2 className="text-sm font-semibold text-slate-300">Productos</h2>
            {!productsLoading && (
              <span className="text-xs text-slate-500 ml-auto">{products.length} ítems</span>
            )}
          </div>

          {productsLoading ? (
            <div className="grid grid-cols-2 gap-3">
              {[...Array(6)].map((_, i) => (
                <div key={i} className="pos-card h-24 animate-pulse" />
              ))}
            </div>
          ) : products.length === 0 ? (
            <div className="text-center py-16 text-slate-500">
              <Package className="w-10 h-10 mx-auto mb-2 opacity-30" />
              <p className="text-sm">Sin productos. Verifica el backend.</p>
            </div>
          ) : (
            <div className="grid grid-cols-2 lg:grid-cols-3 gap-3">
              {products.map(p => {
                const inCart = items.find(i => i.skuId === p.skuId)
                return (
                  <button
                    key={p.skuId}
                    onClick={() => addItem(p)}
                    disabled={p.cantidad === 0}
                    className={clsx(
                      'pos-card p-4 text-left transition-all duration-150 group',
                      'hover:border-blue-500/50 hover:bg-[#1f2233]',
                      'active:scale-[0.97]',
                      p.cantidad === 0 && 'opacity-40 cursor-not-allowed',
                      inCart && 'border-blue-500/40 bg-blue-600/5'
                    )}
                  >
                    <div className="flex items-start justify-between mb-2">
                      <div className="w-8 h-8 rounded-lg bg-blue-600/20 flex items-center
                                      justify-center text-blue-400 text-xs font-mono shrink-0">
                        {p.skuId.replace('SKU-', '')}
                      </div>
                      {inCart && (
                        <span className="text-[10px] bg-blue-600 text-white px-1.5 py-0.5 rounded-full font-medium">
                          ×{inCart.cantidad}
                        </span>
                      )}
                    </div>
                    <div className="text-sm font-medium text-white leading-snug mb-1 line-clamp-2">
                      {p.nombre}
                    </div>
                    <div className="flex items-center justify-between">
                      <span className="text-base font-bold text-blue-400">
                        {fmt(p.precioVenta)}
                      </span>
                      <span className={clsx(
                        'text-[10px] px-1.5 py-0.5 rounded-full',
                        p.cantidad > 10 ? 'bg-emerald-500/15 text-emerald-400' :
                        p.cantidad > 0  ? 'bg-amber-500/15 text-amber-400' :
                                          'bg-red-500/15 text-red-400'
                      )}>
                        {p.cantidad > 0 ? `${p.cantidad} uds` : 'Sin stock'}
                      </span>
                    </div>
                  </button>
                )
              })}
            </div>
          )}
        </div>

        {/* ── RIGHT: Cart + customer + checkout ────────────────────────── */}
        <div className="w-[380px] shrink-0 flex flex-col overflow-hidden">

          {/* Cart header */}
          <div className="px-5 py-4 border-b border-[#2a2d3a] flex items-center justify-between">
            <div className="flex items-center gap-2">
              <ShoppingCart className="w-4 h-4 text-slate-400" />
              <span className="text-sm font-semibold text-slate-300">Carrito</span>
              {items.length > 0 && (
                <span className="bg-blue-600 text-white text-[10px] font-bold
                                 w-5 h-5 rounded-full flex items-center justify-center">
                  {items.length}
                </span>
              )}
            </div>
            {items.length > 0 && (
              <button onClick={clearCart} className="text-xs text-slate-500 hover:text-red-400 transition-colors">
                Limpiar
              </button>
            )}
          </div>

          {/* Cart items */}
          <div className="flex-1 overflow-y-auto px-4 py-3 space-y-2">
            {items.length === 0 ? (
              <div className="text-center py-12 text-slate-600">
                <ShoppingCart className="w-10 h-10 mx-auto mb-2 opacity-30" />
                <p className="text-sm">Carrito vacío</p>
                <p className="text-xs mt-1">Agrega productos desde la izquierda</p>
              </div>
            ) : (
              items.map(item => (
                <div key={item.skuId}
                     className="pos-card px-3 py-2.5 flex items-center gap-3 animate-fade-in">
                  <div className="flex-1 min-w-0">
                    <div className="text-sm font-medium text-white truncate">{item.descripcion}</div>
                    <div className="text-xs text-slate-500 mt-0.5">{fmt(item.precioUnitario)} c/u</div>
                  </div>
                  <div className="flex items-center gap-1 shrink-0">
                    <button
                      onClick={() => updateQty(item.skuId, item.cantidad - 1)}
                      className="w-6 h-6 rounded-md bg-white/5 hover:bg-white/10
                                 flex items-center justify-center text-slate-400 hover:text-white
                                 transition-colors"
                    >
                      <Minus className="w-3 h-3" />
                    </button>
                    <span className="w-6 text-center text-sm font-medium">{item.cantidad}</span>
                    <button
                      onClick={() => updateQty(item.skuId, item.cantidad + 1)}
                      className="w-6 h-6 rounded-md bg-white/5 hover:bg-white/10
                                 flex items-center justify-center text-slate-400 hover:text-white
                                 transition-colors"
                    >
                      <Plus className="w-3 h-3" />
                    </button>
                  </div>
                  <div className="text-sm font-semibold text-white shrink-0 w-16 text-right">
                    {fmt(item.subTotal)}
                  </div>
                  <button
                    onClick={() => removeItem(item.skuId)}
                    className="text-slate-600 hover:text-red-400 transition-colors shrink-0"
                  >
                    <Trash2 className="w-3.5 h-3.5" />
                  </button>
                </div>
              ))
            )}
          </div>

          {/* Customer form + total + checkout */}
          <div className="border-t border-[#2a2d3a] p-4 space-y-3">

            {/* Customer data */}
            <div className="space-y-2">
              <input
                value={nitCliente}
                onChange={e => setNitCliente(e.target.value)}
                className="pos-input"
                placeholder="NIT / CI del cliente *"
                disabled={checkoutState.phase === 'loading'}
              />
              <input
                value={nombreCliente}
                onChange={e => setNombreCliente(e.target.value)}
                className="pos-input"
                placeholder="Nombre / Razón social *"
                disabled={checkoutState.phase === 'loading'}
              />
              <select
                value={metodoPago}
                onChange={e => setMetodoPago(Number(e.target.value))}
                className="pos-input"
                disabled={checkoutState.phase === 'loading'}
              >
                <option value={1}>Efectivo</option>
                <option value={2}>Tarjeta</option>
                <option value={3}>Transferencia</option>
              </select>
            </div>

            {/* Total */}
            <div className="flex items-center justify-between py-2 border-t border-[#2a2d3a]">
              <span className="text-sm text-slate-400">Total</span>
              <span className="text-2xl font-bold text-white">{fmt(total)}</span>
            </div>

            {/* Error banner */}
            {checkoutState.phase === 'error' && (
              <div className="flex items-start gap-2 p-3 rounded-lg
                              bg-red-500/10 border border-red-500/20 animate-fade-in">
                <AlertCircle className="w-4 h-4 text-red-400 shrink-0 mt-0.5" />
                <div>
                  <p className="text-xs text-red-300 font-medium">
                    {checkoutState.code ?? 'ERROR'}
                  </p>
                  <p className="text-xs text-red-400 mt-0.5">{checkoutState.message}</p>
                </div>
              </div>
            )}

            {/* Checkout button */}
            <button
              onClick={handleCheckout}
              disabled={!canCheckout || checkoutState.phase === 'loading'}
              className={clsx(
                'w-full py-4 rounded-xl font-bold text-base transition-all duration-200',
                'disabled:opacity-50 disabled:cursor-not-allowed',
                checkoutState.phase === 'loading'
                  ? 'bg-blue-600/40 text-blue-300 cursor-not-allowed'
                  : 'bg-blue-600 hover:bg-blue-500 text-white shadow-lg shadow-blue-600/30',
              )}
            >
              {checkoutState.phase === 'loading' ? (
                <span className="flex flex-col items-center gap-1">
                  <span className="flex items-center gap-2">
                    <Loader2 className="w-4 h-4 animate-spin-slow" />
                    <span>Procesando...</span>
                  </span>
                  <span className="text-xs font-normal text-blue-300 animate-fade-in">
                    {LOADING_STEPS[stepIdx]}
                  </span>
                </span>
              ) : (
                <span className="flex items-center justify-center gap-2">
                  <Receipt className="w-5 h-5" />
                  Finalizar Venta
                </span>
              )}
            </button>

            {!canCheckout && checkoutState.phase === 'idle' && (
              <p className="text-center text-[11px] text-slate-600">
                {items.length === 0
                  ? 'Agrega al menos un producto'
                  : 'Completa NIT y nombre del cliente'}
              </p>
            )}
          </div>
        </div>
      </div>
    </div>
  )
}
