import { useState, useCallback } from 'react';
export interface CartItem { skuId:string; descripcion:string; cantidad:number; precioUnitario:number; descuento:number; subTotal:number; }
interface Product { skuId:string; nombre:string; precioVenta:number; }
export function useCart() {
  const [items, setItems] = useState<CartItem[]>([]);
  const addItem = useCallback((p:Product, qty=1) => {
    setItems(prev => {
      const ex = prev.find(i=>i.skuId===p.skuId);
      if(ex) return prev.map(i=>i.skuId===p.skuId ? {...i,cantidad:i.cantidad+qty,subTotal:(i.cantidad+qty)*i.precioUnitario-i.descuento}:i);
      return [...prev,{skuId:p.skuId,descripcion:p.nombre,cantidad:qty,precioUnitario:p.precioVenta,descuento:0,subTotal:p.precioVenta*qty}];
    });
  },[]);
  const removeItem = useCallback((sku:string) => setItems(p=>p.filter(i=>i.skuId!==sku)),[]);
  const updateQty = useCallback((sku:string, qty:number) => {
    if(qty<=0){removeItem(sku);return;}
    setItems(p=>p.map(i=>i.skuId===sku?{...i,cantidad:qty,subTotal:qty*i.precioUnitario-i.descuento}:i));
  },[removeItem]);
  const clearCart = useCallback(()=>setItems([]),[]);
  const total = items.reduce((s,i)=>s+i.subTotal,0);
  return {items,total,addItem,removeItem,updateQty,clearCart};
}
