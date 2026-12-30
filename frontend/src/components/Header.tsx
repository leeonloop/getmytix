import { useEffect, useRef, useState } from 'react';
import { Link, NavLink, useLocation, useNavigate, useSearchParams } from 'react-router-dom';
import { useQuery } from '@tanstack/react-query';
import { Bell, ChevronDown, Clapperboard, LayoutDashboard, LogOut, MapPin, Search, Ticket, User as UserIcon } from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import { api, isDemoMode } from '../lib/api';

export const CITIES = ['Bangalore', 'Hyderabad'];

/**
 * Sticky glass header. City + search live in the URL query string, so the home
 * grid is shareable/bookmarkable and the header stays a pure control surface.
 */
export default function Header() {
  const { user, logout } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();
  const [params] = useSearchParams();
  const city = params.get('city') || 'Bangalore';
  const [search, setSearch] = useState(params.get('search') || '');
  const [menuOpen, setMenuOpen] = useState(false);
  const [bellOpen, setBellOpen] = useState(false);
  const [demo, setDemo] = useState(isDemoMode());
  const menuRef = useRef<HTMLDivElement>(null);

  // Reflect mock-fallback activation in a small honest "Demo mode" badge.
  useEffect(() => {
    const onDemo = (e: Event) => setDemo((e as CustomEvent<boolean>).detail);
    window.addEventListener('getmytix:demo-mode', onDemo);
    return () => window.removeEventListener('getmytix:demo-mode', onDemo);
  }, []);

  useEffect(() => { setMenuOpen(false); setBellOpen(false); }, [location.pathname]);
  useEffect(() => {
    const close = (e: MouseEvent) => { if (menuRef.current && !menuRef.current.contains(e.target as Node)) { setMenuOpen(false); setBellOpen(false); } };
    document.addEventListener('mousedown', close);
    return () => document.removeEventListener('mousedown', close);
  }, []);

  const { data: notifications = [] } = useQuery({
    queryKey: ['notifications', user?.email],
    queryFn: () => api.notifications(),
    enabled: !!user,
    staleTime: 60_000,
  });

  const goHome = (next: Record<string, string>) => {
    const q = new URLSearchParams({ city, ...(search ? { search } : {}), ...next });
    if (!q.get('search')) q.delete('search');
    navigate(`/?${q.toString()}`);
  };

  return (
    <header className="sticky top-0 z-40 border-b border-white/10 bg-ink-950/75 backdrop-blur-xl">
      <div className="mx-auto flex max-w-7xl items-center gap-3 px-4 py-3 sm:gap-5 sm:px-6">
        <Link to={`/?city=${city}`} className="flex shrink-0 items-center gap-2" aria-label="GETMYTIX home">
          <span className="grid h-9 w-9 place-items-center rounded-xl bg-gradient-to-br from-brand-600 to-accent-500 shadow-glow">
            <Ticket size={19} className="text-white" aria-hidden />
          </span>
          <span className="font-display text-lg font-extrabold tracking-tight text-white">
            GET<span className="text-brand-500">MY</span>TIX
          </span>
        </Link>

        {demo && (
          <span className="chip shrink-0 border-accent-500/40 text-accent-300" title="Backend unreachable — showing rich mock data">
            Demo mode
          </span>
        )}

        {/* City selector */}
        <label className="relative hidden shrink-0 items-center sm:flex">
          <MapPin size={16} className="pointer-events-none absolute left-3 text-brand-400" aria-hidden />
          <span className="sr-only">Select city</span>
          <select
            value={city} onChange={(e) => goHome({ city: e.target.value })}
            className="cursor-pointer appearance-none rounded-full border border-white/10 bg-white/5 py-2 pl-9 pr-8 text-sm font-medium text-zinc-100 [&>option]:bg-ink-900"
          >
            {CITIES.map((c) => <option key={c} value={c}>{c}</option>)}
          </select>
          <ChevronDown size={14} className="pointer-events-none absolute right-3 text-zinc-400" aria-hidden />
        </label>

        {/* Search */}
        <form
          className="relative min-w-0 flex-1" role="search"
          onSubmit={(e) => { e.preventDefault(); goHome({ search }); }}
        >
          <Search size={16} className="pointer-events-none absolute left-3.5 top-1/2 -translate-y-1/2 text-zinc-500" aria-hidden />
          <input
            value={search} onChange={(e) => setSearch(e.target.value)}
            placeholder="Search movies, events, concerts…"
            aria-label="Search movies, events and concerts"
            className="w-full rounded-full border border-white/10 bg-white/5 py-2.5 pl-10 pr-4 text-sm text-zinc-50 placeholder-zinc-500 focus:border-brand-400 focus:outline-none"
          />
        </form>

        <nav className="hidden items-center gap-1 lg:flex" aria-label="Primary">
          <NavLink to={`/?city=${city}&type=MOVIE`} className="rounded-full px-3 py-2 text-sm font-medium text-zinc-300 hover:bg-white/5 hover:text-white">Movies</NavLink>
          <NavLink to={`/?city=${city}&type=EVENT`} className="rounded-full px-3 py-2 text-sm font-medium text-zinc-300 hover:bg-white/5 hover:text-white">Events</NavLink>
          <NavLink to={`/?city=${city}&type=CONCERT`} className="rounded-full px-3 py-2 text-sm font-medium text-zinc-300 hover:bg-white/5 hover:text-white">Concerts</NavLink>
        </nav>

        <div ref={menuRef} className="relative flex shrink-0 items-center gap-2">
          {user ? (
            <>
              <button
                onClick={() => { setBellOpen((v) => !v); setMenuOpen(false); }}
                className="relative grid h-10 w-10 place-items-center rounded-full border border-white/10 bg-white/5 hover:bg-white/10"
                aria-label={`Notifications (${notifications.length})`} aria-expanded={bellOpen}
              >
                <Bell size={17} aria-hidden />
                {notifications.length > 0 && <span className="absolute -right-0.5 -top-0.5 grid min-h-[18px] min-w-[18px] place-items-center rounded-full bg-brand-600 px-1 text-[10px] font-bold">{notifications.length}</span>}
              </button>
              {bellOpen && (
                <div className="absolute right-0 top-12 w-80 max-w-[90vw] rounded-2xl glass-strong p-3 shadow-card" role="menu" aria-label="Notifications">
                  <p className="px-2 pb-2 font-display text-sm font-bold">Notifications</p>
                  {notifications.length === 0 && <p className="px-2 py-3 text-sm text-zinc-400">Nothing new yet.</p>}
                  <ul className="max-h-72 space-y-1 overflow-y-auto scroll-thin">
                    {notifications.map((n) => (
                      <li key={n.id} className="rounded-xl bg-white/5 px-3 py-2.5">
                        <p className="text-sm font-semibold text-zinc-100">{n.title}</p>
                        <p className="text-xs leading-relaxed text-zinc-400">{n.message}</p>
                      </li>
                    ))}
                  </ul>
                </div>
              )}
              <button
                onClick={() => { setMenuOpen((v) => !v); setBellOpen(false); }}
                className="flex items-center gap-2 rounded-full border border-white/10 bg-white/5 py-1.5 pl-1.5 pr-3 hover:bg-white/10"
                aria-expanded={menuOpen} aria-haspopup="menu"
              >
                <span className="grid h-7 w-7 place-items-center rounded-full bg-gradient-to-br from-brand-500 to-accent-500 text-xs font-bold text-white">
                  {user.name.split(' ').map((w) => w[0]).slice(0, 2).join('')}
                </span>
                <span className="hidden max-w-[110px] truncate text-sm font-medium sm:block">{user.name.split(' ')[0]}</span>
                <ChevronDown size={14} className="text-zinc-400" aria-hidden />
              </button>
              {menuOpen && (
                <div className="absolute right-0 top-12 w-60 rounded-2xl glass-strong p-2 shadow-card" role="menu">
                  <div className="px-3 py-2">
                    <p className="truncate text-sm font-semibold">{user.name}</p>
                    <p className="truncate text-xs text-zinc-400">{user.email} · {user.role}</p>
                  </div>
                  <Link to="/my-tickets" className="flex items-center gap-2.5 rounded-xl px-3 py-2.5 text-sm hover:bg-white/5"><Ticket size={16} aria-hidden /> My Tickets</Link>
                  {user.role === 'ADMIN' && <Link to="/admin" className="flex items-center gap-2.5 rounded-xl px-3 py-2.5 text-sm hover:bg-white/5"><LayoutDashboard size={16} aria-hidden /> Admin Dashboard</Link>}
                  {user.role === 'ORGANIZER' && <Link to="/organizer" className="flex items-center gap-2.5 rounded-xl px-3 py-2.5 text-sm hover:bg-white/5"><Clapperboard size={16} aria-hidden /> Organizer Dashboard</Link>}
                  <button onClick={() => { logout(); navigate('/'); }} className="flex w-full items-center gap-2.5 rounded-xl px-3 py-2.5 text-left text-sm text-brand-300 hover:bg-white/5">
                    <LogOut size={16} aria-hidden /> Log out
                  </button>
                </div>
              )}
            </>
          ) : (
            <>
              <Link to="/my-tickets" className="hidden rounded-full px-3 py-2 text-sm font-medium text-zinc-300 hover:text-white sm:block">My Tickets</Link>
              <Link to="/login" className="btn-primary !px-5 !py-2.5 text-sm"><UserIcon size={15} aria-hidden /> Sign in</Link>
            </>
          )}
        </div>
      </div>

      {/* Mobile city row */}
      <div className="flex gap-2 px-4 pb-3 sm:hidden" role="group" aria-label="Select city">
        {CITIES.map((c) => (
          <button key={c} onClick={() => goHome({ city: c })}
            className={`rounded-full px-4 py-1.5 text-sm font-medium transition ${city === c ? 'bg-brand-600 text-white' : 'border border-white/10 bg-white/5 text-zinc-300'}`}
            aria-pressed={city === c}>
            <MapPin size={13} className="mr-1 inline" aria-hidden />{c}
          </button>
        ))}
      </div>
    </header>
  );
}
