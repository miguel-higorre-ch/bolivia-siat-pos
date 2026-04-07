import { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { ShoppingCart, Eye, EyeOff, Loader2, Zap } from 'lucide-react';
import { authApi } from '@/api';
import { useAuthStore } from '@/store/auth';

export default function LoginPage() {
  const [u, setU] = useState('');
  const [p, setP] = useState('');
  const [show, setShow] = useState(false);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');
  const login = useAuthStore(s => s.login);
  const nav = useNavigate();

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!u || !p) return;
    setLoading(true); setError('');
    try {
      const data = await authApi.login(u, p);
      login(data.token, { username: data.username, nombreCompleto: data.nombreCompleto, rol: data.rol });
      nav('/pos');
    } catch {
      setError('Credenciales incorrectas. Verifique su usuario y contraseña.');
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="min-h-screen flex items-center justify-center p-4"
         style={{ background: 'var(--pos-bg)' }}>
      <div className="absolute inset-0 overflow-hidden pointer-events-none">
        <div className="absolute -top-32 -right-32 w-64 h-64 bg-blue-900/20 rounded-full blur-3xl" />
        <div className="absolute -bottom-32 -left-32 w-64 h-64 bg-blue-800/15 rounded-full blur-3xl" />
      </div>
      <div className="relative w-full max-w-sm">
        <div className="pos-card p-8">
          <div className="text-center mb-8">
            <div className="w-14 h-14 rounded-2xl bg-blue-600/20 border border-blue-500/30 flex items-center justify-center mx-auto mb-4">
              <ShoppingCart className="w-7 h-7 text-blue-400" />
            </div>
            <h1 className="text-2xl font-bold text-white">Lusan POS</h1>
            <p className="text-slate-400 text-sm mt-1">Sistema de Facturación Bolivia</p>
            <div className="flex gap-0 mx-auto mt-3 w-20 h-1 rounded-full overflow-hidden">
              <div className="flex-1 bg-red-600" /><div className="flex-1 bg-yellow-400" /><div className="flex-1 bg-green-600" />
            </div>
          </div>
          <form onSubmit={handleSubmit} className="space-y-4">
            <div>
              <label className="text-xs font-medium text-slate-400 block mb-1.5">Usuario</label>
              <input value={u} onChange={e=>setU(e.target.value)} className="pos-input" placeholder="admin" autoComplete="username" />
            </div>
            <div>
              <label className="text-xs font-medium text-slate-400 block mb-1.5">Contraseña</label>
              <div className="relative">
                <input value={p} onChange={e=>setP(e.target.value)} type={show?'text':'password'} className="pos-input pr-10" placeholder="••••••••" autoComplete="current-password" />
                <button type="button" onClick={()=>setShow(!show)} className="absolute right-3 top-1/2 -translate-y-1/2 text-slate-500 hover:text-slate-300">
                  {show ? <EyeOff className="w-4 h-4"/> : <Eye className="w-4 h-4"/>}
                </button>
              </div>
            </div>
            {error && <div className="text-red-400 text-xs bg-red-500/10 border border-red-500/20 rounded-lg px-3 py-2">{error}</div>}
            <button type="submit" disabled={loading||!u||!p} className="pos-btn-primary w-full py-3 mt-2">
              {loading ? <Loader2 className="w-4 h-4 animate-spin"/> : <Zap className="w-4 h-4"/>}
              {loading ? 'Ingresando...' : 'Ingresar al Sistema'}
            </button>
          </form>
          <div className="mt-5 p-3 rounded-lg text-xs text-slate-500 font-mono" style={{background:'var(--pos-bg)',border:'1px solid var(--pos-border)'}}>
            <div className="text-slate-400 font-medium mb-1.5">Demo credentials:</div>
            <div>admin / admin123 → ADMIN</div>
            <div>cajero1 / cajero123 → CAJERO</div>
          </div>
        </div>
      </div>
    </div>
  );
}
