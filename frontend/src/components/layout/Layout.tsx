import { Outlet, NavLink, useNavigate } from 'react-router-dom';
import { ShoppingCart, Package, BarChart3, FileText, LogOut, Menu, X, Wifi, WifiOff, Zap } from 'lucide-react';
import { useState, useEffect } from 'react';
import { useAuthStore } from '@/store/auth';
import { posApi } from '@/api';
import clsx from 'clsx';

const NAV = [
  { to: '/pos',       icon: ShoppingCart, label: 'Punto de Venta' },
  { to: '/inventory', icon: Package,      label: 'Inventario'      },
  { to: '/reports',   icon: BarChart3,    label: 'Reportes'        },
  { to: '/invoices',  icon: FileText,     label: 'Facturas'        },
];

export default function Layout() {
  const [open, setOpen] = useState(false);
  const [online, setOnline] = useState<boolean|null>(null);
  const { user, logout } = useAuthStore();
  const nav = useNavigate();

  useEffect(() => {
    posApi.health().then(()=>setOnline(true)).catch(()=>setOnline(false));
    const id = setInterval(() => {
      posApi.health().then(()=>setOnline(true)).catch(()=>setOnline(false));
    }, 30000);
    return () => clearInterval(id);
  }, []);

  const handleLogout = () => { logout(); nav('/login'); };

  const Sidebar = () => (
    <div className="flex flex-col h-full">
      <div className="px-5 py-5" style={{borderBottom:'1px solid var(--pos-border)'}}>
        <div className="flex items-center gap-3">
          <div className="w-9 h-9 rounded-xl bg-blue-600/20 border border-blue-500/30 flex items-center justify-center">
            <Zap className="w-5 h-5 text-blue-400"/>
          </div>
          <div>
            <div className="font-bold text-white text-sm">Lusan POS</div>
            <div className="text-xs text-slate-500">v2.0 Bolivia</div>
          </div>
        </div>
        <div className="flex mt-3 h-0.5 rounded overflow-hidden">
          <div className="flex-1 bg-red-600/70"/><div className="flex-1 bg-yellow-400/70"/><div className="flex-1 bg-green-600/70"/>
        </div>
      </div>

      <nav className="flex-1 p-3 space-y-0.5">
        <div className="text-[10px] font-semibold text-slate-600 uppercase tracking-wider px-3 mb-2">Módulos</div>
        {NAV.map(({to,icon:Icon,label}) => (
          <NavLink key={to} to={to} onClick={()=>setOpen(false)}
            className={({isActive}) => clsx('sidebar-item', isActive && 'active')}>
            <Icon className="w-4 h-4 shrink-0" strokeWidth={1.8}/>
            <span>{label}</span>
          </NavLink>
        ))}
      </nav>

      <div className="p-3" style={{borderTop:'1px solid var(--pos-border)'}}>
        <div className={clsx('flex items-center gap-1.5 text-xs px-3 py-1.5 rounded-lg mb-2',
          online===true  ? 'bg-emerald-500/10 text-emerald-400' :
          online===false ? 'bg-red-500/10 text-red-400' : 'bg-slate-500/10 text-slate-400')}>
          {online===true  ? <Wifi className="w-3 h-3"/> : <WifiOff className="w-3 h-3"/>}
          <span>{online===true?'SIAT Online':online===false?'SIAT Offline':'Verificando...'}</span>
        </div>
        <div className="flex items-center gap-2 px-3 py-2 rounded-lg mb-1">
          <div className="w-7 h-7 rounded-full bg-blue-600/20 flex items-center justify-center text-blue-400 text-xs font-bold">
            {user?.nombreCompleto?.[0] ?? '?'}
          </div>
          <div className="flex-1 min-w-0">
            <div className="text-xs font-medium text-white truncate">{user?.nombreCompleto}</div>
            <div className="text-[10px] text-slate-500">{user?.rol}</div>
          </div>
        </div>
        <button onClick={handleLogout} className="sidebar-item text-red-400 hover:text-red-300" style={{color:''}}>
          <LogOut className="w-4 h-4 text-red-400"/><span className="text-red-400">Cerrar sesión</span>
        </button>
      </div>
    </div>
  );

  return (
    <div className="flex h-screen overflow-hidden">
      {/* Desktop sidebar */}
      <aside className="hidden lg:flex flex-col w-56 shrink-0" style={{background:'var(--pos-surface)',borderRight:'1px solid var(--pos-border)'}}>
        <Sidebar/>
      </aside>

      {/* Mobile overlay */}
      {open && (
        <div className="fixed inset-0 z-50 lg:hidden">
          <div className="absolute inset-0 bg-black/60" onClick={()=>setOpen(false)}/>
          <aside className="absolute left-0 top-0 bottom-0 w-56 flex flex-col" style={{background:'var(--pos-surface)'}}>
            <Sidebar/>
          </aside>
        </div>
      )}

      {/* Content */}
      <div className="flex-1 flex flex-col overflow-hidden">
        <header className="h-12 flex items-center px-4 gap-3 shrink-0 lg:hidden" style={{background:'var(--pos-surface)',borderBottom:'1px solid var(--pos-border)'}}>
          <button onClick={()=>setOpen(!open)} className="pos-btn-ghost p-2">
            {open?<X className="w-5 h-5"/>:<Menu className="w-5 h-5"/>}
          </button>
          <span className="font-bold text-white text-sm">Lusan POS</span>
        </header>
        <main className="flex-1 overflow-hidden">
          <Outlet/>
        </main>
      </div>
    </div>
  );
}
