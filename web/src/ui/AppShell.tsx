import { Heart, Home, MapPin, MessageSquare, Plus, Search, User } from 'lucide-react';
import { useEffect, useState } from 'react';
import { Link, NavLink, Outlet, useLocation, useNavigate, useSearchParams } from 'react-router-dom';
import { useFeed } from '../session/AppData';
import { useProfile } from '../session/Session';

export function Wordmark() {
  return (
    <Link to="/" className="wordmark" aria-label="KampüsPazar ana sayfa">
      kampüs<span>pazar</span>
    </Link>
  );
}

/** Canlı veri göstergesi: sunucuya bağlıyken yeşil, önbellekten okunurken gri. */
export function LiveBadge() {
  const { fromCache, loading } = useFeed();
  const offline = fromCache && !loading;
  return (
    <span className={`live ${offline ? 'offline' : ''}`} title={offline ? 'Sunucuya bağlanılamıyor' : 'Veriler anlık güncellenir'}>
      <i /> {offline ? 'Çevrimdışı' : 'Canlı'}
    </span>
  );
}

function HeaderSearch() {
  const navigate = useNavigate();
  const location = useLocation();
  const [params] = useSearchParams();
  const [q, setQ] = useState(params.get('q') ?? '');
  useEffect(() => {
    if (location.pathname === '/') setQ(params.get('q') ?? '');
  }, [location.pathname, params]);
  return (
    <form
      className="search"
      role="search"
      onSubmit={(e) => {
        e.preventDefault();
        const next = new URLSearchParams(location.pathname === '/' ? params : undefined);
        if (q.trim()) next.set('q', q.trim());
        else next.delete('q');
        navigate({ pathname: '/', search: next.toString() });
      }}
    >
      <Search size={20} />
      <input
        value={q}
        onChange={(e) => {
          setQ(e.target.value);
          // Ana sayfadayken yazdıkça filtrele (uygulamadaki gibi anlık arama).
          if (location.pathname === '/') {
            const next = new URLSearchParams(params);
            if (e.target.value) next.set('q', e.target.value);
            else next.delete('q');
            navigate({ pathname: '/', search: next.toString() }, { replace: true });
          }
        }}
        placeholder="Ürün, marka veya kategori ara"
        aria-label="Ara"
      />
    </form>
  );
}

const TABS = [
  { to: '/', label: 'Ana Sayfa', icon: Home, end: true },
  { to: '/favoriler', label: 'Favoriler', icon: Heart },
  { to: '/sat', label: 'Sat', icon: Plus, sell: true },
  { to: '/mesajlar', label: 'Mesajlar', icon: MessageSquare },
  { to: '/profil', label: 'Profil', icon: User },
];

export function AppShell() {
  const me = useProfile();
  const { pathname } = useLocation();
  useEffect(() => {
    window.scrollTo(0, 0);
  }, [pathname]);
  const inChat = /^\/mesajlar\/.+/.test(pathname);
  return (
    <div className={`shell ${inChat ? 'in-chat' : ''}`}>
      <header className="topbar">
        <div className="topbar-inner">
          <Wordmark />
          <HeaderSearch />
          <div className="topbar-right">
            <LiveBadge />
            <span className="campus-pill">
              <MapPin size={16} /> {me.campus.toUpperCase()}
            </span>
            <nav className="topnav" aria-label="Ana menü">
              {TABS.filter((t) => !t.sell && t.to !== '/').map((t) => (
                <NavLink key={t.to} to={t.to} className="topnav-link">
                  <t.icon size={22} />
                  <span>{t.label}</span>
                </NavLink>
              ))}
            </nav>
            <Link to="/sat" className="btn btn-primary sell-btn">
              <Plus size={18} /> <span>Sat</span>
            </Link>
          </div>
        </div>
      </header>
      <main className="page">
        <Outlet />
      </main>
      <nav className="tabbar" aria-label="Alt menü">
        {TABS.map((t) => (
          <NavLink key={t.to} to={t.to} end={t.end} className={`tab ${t.sell ? 'tab-sell' : ''}`}>
            <span className="tab-icon">
              <t.icon size={t.sell ? 22 : 22} />
            </span>
            <span className="tab-label">{t.label}</span>
          </NavLink>
        ))}
      </nav>
    </div>
  );
}
