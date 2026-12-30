import { useSearchParams } from 'react-router-dom';
import { Link } from 'react-router-dom';
import { useQuery } from '@tanstack/react-query';
import { motion } from 'framer-motion';
import { CalendarDays, Clapperboard, Music4, Sparkles, Star, Ticket } from 'lucide-react';
import { api } from '../lib/api';
import EventCard from '../components/EventCard';
import Poster from '../components/Poster';
import type { EventType } from '../types';

const TABS: Array<{ key: EventType | 'ALL'; label: string; icon: typeof Clapperboard }> = [
  { key: 'ALL', label: 'All', icon: Sparkles },
  { key: 'MOVIE', label: 'Movies', icon: Clapperboard },
  { key: 'EVENT', label: 'Events', icon: CalendarDays },
  { key: 'CONCERT', label: 'Concerts', icon: Music4 },
];

/** Home: gradient hero with the top-rated featured event, category tabs, card grid. */
export default function Home() {
  const [params, setParams] = useSearchParams();
  const city = params.get('city') || 'Bangalore';
  const search = params.get('search') || '';
  const type = (params.get('type') as EventType | null) || 'ALL';

  const { data: events = [], isLoading, isError } = useQuery({
    queryKey: ['events', city, search, type],
    queryFn: () => api.events({ city, search: search || undefined, type: type === 'ALL' ? undefined : type }),
  });
  // Featured = highest rated in this city (independent of the active tab/search).
  const { data: cityEvents = [] } = useQuery({
    queryKey: ['events-featured', city],
    queryFn: () => api.events({ city }),
  });
  const featured = [...cityEvents].sort((a, b) => b.rating - a.rating)[0];

  const setType = (t: string) => {
    const next = new URLSearchParams(params);
    if (t === 'ALL') next.delete('type'); else next.set('type', t);
    setParams(next);
  };

  return (
    <main>
      {/* ---------- Hero ---------- */}
      <section className="relative overflow-hidden">
        <div className="pointer-events-none absolute inset-0 bg-[radial-gradient(55rem_24rem_at_75%_0%,rgba(225,29,72,.35),transparent_60%),radial-gradient(40rem_20rem_at_10%_100%,rgba(245,158,11,.18),transparent_55%)]" aria-hidden />
        <div className="relative mx-auto grid max-w-7xl items-center gap-10 px-4 pb-14 pt-12 sm:px-6 lg:grid-cols-[1.15fr_.85fr] lg:pt-16">
          <motion.div initial={{ opacity: 0, y: 24 }} animate={{ opacity: 1, y: 0 }} transition={{ duration: 0.55 }}>
            <span className="chip border-brand-500/40 text-brand-300"><Sparkles size={13} aria-hidden /> Now booking in {city}</span>
            <h1 className="mt-5 font-display text-4xl font-extrabold leading-[1.05] tracking-tight text-white sm:text-6xl">
              Your next big night<br />
              <span className="bg-gradient-to-r from-brand-400 via-rose-300 to-accent-400 bg-clip-text text-transparent">starts with a seat.</span>
            </h1>
            <p className="mt-5 max-w-xl text-base leading-relaxed text-zinc-400 sm:text-lg">
              Movies, gigs, comedy and festivals across Bangalore &amp; Hyderabad — pick your exact seats,
              pay in seconds, walk in with a QR ticket.
            </p>
            <div className="mt-7 flex flex-wrap gap-3">
              <a href="#shows" className="btn-primary"><Ticket size={17} aria-hidden /> Browse shows</a>
              <button onClick={() => setType('CONCERT')} className="btn-ghost"><Music4 size={16} aria-hidden /> Live concerts</button>
            </div>
            <dl className="mt-9 flex gap-8 text-sm">
              {[['4.8★', 'avg. rating'], ['2 cities', 'BLR · HYD'], ['60 sec', 'to checkout']].map(([v, l]) => (
                <div key={l}><dt className="sr-only">{l}</dt><dd className="font-display text-xl font-bold text-white">{v}</dd><dd className="text-zinc-500">{l}</dd></div>
              ))}
            </dl>
          </motion.div>

          {featured && (
            <motion.div initial={{ opacity: 0, scale: 0.96, rotate: 1 }} animate={{ opacity: 1, scale: 1, rotate: 0 }} transition={{ duration: 0.6, delay: 0.15 }} className="relative mx-auto w-full max-w-sm lg:max-w-md">
              <div className="absolute -inset-6 rounded-[2.5rem] bg-brand-600/25 blur-3xl" aria-hidden />
              <Link to={`/events/${featured.id}`} className="relative block overflow-hidden rounded-[2rem] border border-white/15 shadow-card" aria-label={`Featured: ${featured.title} — book now`}>
                <Poster event={featured} tall />
                <div className="absolute inset-x-0 bottom-0 bg-gradient-to-t from-black/85 via-black/40 to-transparent p-5 pt-16">
                  <span className="chip bg-brand-600/90 text-white">Featured {featured.type.toLowerCase()}</span>
                  <h2 className="mt-2 font-display text-2xl font-extrabold text-white">{featured.title}</h2>
                  <p className="mt-1 flex items-center gap-2 text-sm text-zinc-300">
                    <Star size={14} className="text-accent-400" fill="currentColor" aria-hidden /> {featured.rating.toFixed(1)}
                    <span aria-hidden>·</span> {featured.venueName}
                  </p>
                </div>
              </Link>
            </motion.div>
          )}
        </div>
      </section>

      {/* ---------- Category tabs + grid ---------- */}
      <section id="shows" className="mx-auto max-w-7xl scroll-mt-24 px-4 pb-20 sm:px-6">
        <div className="flex flex-wrap items-end justify-between gap-4">
          <div>
            <h2 className="font-display text-2xl font-extrabold text-white sm:text-3xl">
              {search ? `Results for “${search}”` : type === 'ALL' ? `Trending in ${city}` : `${TABS.find((t) => t.key === type)?.label} in ${city}`}
            </h2>
            <p className="mt-1 text-sm text-zinc-500">{isLoading ? 'Loading shows…' : `${events.length} show${events.length === 1 ? '' : 's'} available`}</p>
          </div>
          <div className="flex gap-2" role="tablist" aria-label="Category">
            {TABS.map(({ key, label, icon: Icon }) => (
              <button key={key} role="tab" aria-selected={type === key} onClick={() => setType(key)}
                className={`inline-flex items-center gap-1.5 rounded-full px-4 py-2 text-sm font-semibold transition ${type === key ? 'bg-gradient-to-r from-brand-600 to-brand-500 text-white shadow-glow' : 'border border-white/10 bg-white/5 text-zinc-300 hover:bg-white/10'}`}>
                <Icon size={15} aria-hidden /> {label}
              </button>
            ))}
          </div>
        </div>

        {isError && <p className="mt-10 rounded-2xl border border-brand-500/30 bg-brand-600/10 p-5 text-brand-200">Couldn’t load shows right now. Please refresh in a moment.</p>}

        {isLoading ? (
          <div className="mt-8 grid grid-cols-2 gap-4 sm:grid-cols-3 sm:gap-6 lg:grid-cols-4" aria-label="Loading shows">
            {Array.from({ length: 8 }).map((_, i) => <div key={i} className="skeleton aspect-[2/3.4]" />)}
          </div>
        ) : events.length === 0 ? (
          <div className="mt-10 rounded-3xl glass p-10 text-center">
            <p className="font-display text-xl font-bold text-white">Nothing matches — yet.</p>
            <p className="mx-auto mt-2 max-w-md text-sm text-zinc-400">Try another city or clear your search. New shows drop every Friday.</p>
            <button className="btn-ghost mt-5" onClick={() => setParams({ city })}>Clear filters</button>
          </div>
        ) : (
          <div className="mt-8 grid grid-cols-2 gap-4 sm:grid-cols-3 sm:gap-6 lg:grid-cols-4">
            {events.map((ev, i) => <EventCard key={ev.id} event={ev} index={i} />)}
          </div>
        )}
      </section>
    </main>
  );
}
