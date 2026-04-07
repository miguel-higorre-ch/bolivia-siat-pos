import api from './client';
export const authApi = {
  login:(u:string,p:string) => api.post('/auth/login',{username:u,password:p}).then(r=>r.data),
};
export const inventoryApi = {
  list:() => api.get('/inventory/stock').then(r=>r.data),
  byBarcode:(b:string) => api.get(`/inventory/stock/barcode/${b}`).then(r=>r.data),
  categories:() => api.get('/inventory/stock/categories').then(r=>r.data),
  byCategory:(c:string) => api.get(`/inventory/stock/category/${c}`).then(r=>r.data),
  adjust:(sku:string,qty:number) => api.put(`/inventory/stock/${sku}/adjust?newQuantity=${qty}`).then(r=>r.data),
};
export const posApi = {
  checkout:(req:any) => api.post('/pos/checkout',req).then(r=>r.data),
  health:() => api.get('/pos/health').then(r=>r.data),
};
export const reportsApi = {
  today:() => api.get('/reports/today').then(r=>r.data),
  recent:(p=0,s=20) => api.get(`/reports/sales/recent?page=${p}&size=${s}`).then(r=>r.data),
};
