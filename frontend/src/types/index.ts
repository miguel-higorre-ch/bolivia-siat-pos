export interface User { username: string; nombreCompleto: string; rol: string; }
export interface AuthState { token: string | null; user: User | null; isAuth: boolean; login(t:string,u:User):void; logout():void; }

export interface Product { id?:number; skuId:string; nombre:string; categoria:string; codigoBarra:string; locationId:number; cantidad:number; precioVenta:number; precioCosto?:number; }
export interface CartItem { skuId:string; descripcion:string; cantidad:number; precioUnitario:number; descuento:number; subTotal:number; }

export interface CheckoutRequest {
  nitCliente:string; nombreCliente:string; codigoMetodoPago:number;
  descuentoAdicional:number; posTerminalId:string; cashierUserId:string;
  items: Array<{skuId:string;descripcion:string;cantidad:number;precioUnitario:number;descuento:number}>;
}
export interface CheckoutResponse {
  saleId:number; cuf:string; codigoRecepcion:string|null; siatStatus:string;
  montoTotal:number; nombreCliente:string; fechaEmision:string; contingency:boolean; message:string;
}
export interface Sale {
  id:number; posTerminalId:string; cashierUserId:string; nitCliente:string;
  nombreCliente:string; montoTotal:number; status:string; cuf:string|null;
  siatStatus:string|null; createdAt:string; completedAt:string|null;
}
export interface SalesReport {
  date:string; totalSales:number; totalRevenue:number;
  successfulInvoices:number; pendingInvoices:number; failedInvoices:number;
  topProducts:Array<{skuId:string;nombre:string;unitsSold:number;revenue:number}>;
}
export type PayMethod = 1|2|3;
export const PAY_LABELS:Record<number,string> = {1:'Efectivo',2:'Tarjeta',3:'Transferencia'};
