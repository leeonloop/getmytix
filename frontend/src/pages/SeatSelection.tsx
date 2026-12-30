import { useMemo, useState } from 'react';
import { useLocation, useNavigate, useParams } from 'react-router-dom';
import { useMutation, useQuery } from '@tanstack/react-query';
import { ArrowLeft, Loader2, Lock, MapPin } from 'lucide-react';
import { api } from '../lib/api';
import { fmtDateTime, inr } from '../lib/format';
import { useAuth } from '../context/AuthContext';
import type { Seat } from '../types';

const MAX_SEATS = 10;
/** Category colour system (also used in the legend) — keyed by position, not name,
 *  so backend category names can vary (Silver/Gold/Recliner, GA/VIP…). */
const CAT_STYLES = [
  { ring: 'border-sky-400/70 text-sky-300 hover:bg-sky-400/20', dot: 'bg-sky-400' },
  { ring: 'border-violet-400/70 text-violet-300 hover:bg-violet-400/20', dot: 'bg-violet-400' },
  { ring: 'border-accent-400/80 text-accent-300 hover:bg-accent-400/20', dot: 'bg-accent-400' },
  { ring: 'border-emerald-400/70 text-emerald-300 hover:bg-emerald-400/20', dot: 'bg-emerald-400' },
];

interface ShowState { eventTitle?: string; venueName?: string; city?: string; startTime?: string }

/** Interactive seat map: curved screen, aisle gaps, category colours, 10-seat cap. */
export default function SeatSelection() {
  const { showId = '' } = useParams();
  const navigate = useNavigate();
  const location = useLocation();
  const { user } = useAuth();
  const meta = (location.state || {}) as ShowState;
  const [selected, setSelected] = useState<Seat[]>([]);
  const [error, setError] = useState('');

  const { data: seats = [], isLoading } = useQuery({ queryKey: ['seats', showId], queryFn: () => api.seats(showId) });

  const categories = useMemo(() => {
    const map = new Map<string, { name: string; price: number }>();
    seats.forEach((s) => map.set(String(s.categoryId), { name: s.categoryName, price: s.price }));
    return [...map.entries()].map(([id, v], i) => ({ id, ...v, style: CAT_STYLES[i % CAT_STYLES.length] }));
  }, [seats]);
  const catStyle = (categoryId: Seat['categoryId']) =>
    categories.find((c) => c.id === String(categoryId))?.style ?? CAT_STYLES[0];

  const rows = useMemo(() => {
    const map = new Map<string, Seat[]>();
    seats.forEach((s) => map.set(s.rowLabel, [...(map.get(s.rowLabel) || []), s]));
    return [...map.entries()].sort(([a], [b]) => a.localeCompare(b));
  }, [seats]);

  const total = selected.reduce((a, s) => a + s.price, 0);

  const toggle = (seat: Seat) => {
    setError('');
    setSelected((prev) => {
      if (prev.some((s) => s.label === seat.label)) return prev.filter((s) => s.label !== seat.label);
      if (prev.length >= MAX_SEATS) { setError(`You can select up to ${MAX_SEATS} seats per booking.`); return prev; }
      return [...prev, seat].sort((a, b) => a.label.localeCompare(b.label, undefined, { numeric: true }));
    });
  };

  const lockMutation = useMutation({
    mutationFn: () => api.lock({
      showId, eventTitle: meta.eventTitle || 'Your show', showTime: meta.startTime || new Date().toISOString(),
      seatLabels: selected.map((s) => s.label), totalAmount: total, venueName: meta.venueName, city: meta.city,
    }),
    onSuccess: (booking) => {
      // Persist the pending booking so checkout survives a refresh mid-payment.
      sessionStorage.setItem('getmytix_pending_booking', JSON.stringify({ ...booking, venueName: meta.venueName, city: meta.city }));
      navigate('/checkout');
    },
    onError: (e) => setError(e instanceof Error ? e.message : 'Could not lock seats. Please try again.'),
  });

  const proceed = () => {
    if (!user) { navigate('/login', { state: { from: location.pathname, showState: meta } }); return; }
    lockMutation.mutate();
  };

  return (
    <main className="mx-auto max-w-6xl px-4 pb-36 pt-8 sm:px-6">
      <button onClick={() => navigate(-1)} className="inline-flex items-center gap-1.5 text-sm font-medium text-zinc-300 hover:text-white">
        <ArrowLeft size={15} aria-hidden /> Back to shows
      </button>
      <h1 className="mt-3 font-display text-3xl font-extrabold text-white">{meta.eventTitle || 'Select your seats'}</h1>
      <p className="mt-1.5 flex flex-wrap items-center gap-x-3 gap-y-1 text-sm text-zinc-400">
        {meta.startTime && <span>{fmtDateTime(meta.startTime)}</span>}
        {meta.venueName && <span className="inline-flex items-center gap-1"><MapPin size={13} aria-hidden /> {meta.venueName}{meta.city ? `, ${meta.city}` : ''}</span>}
      </p>

      {/* Legend */}
      <div className="mt-6 flex flex-wrap gap-x-5 gap-y-2 text-sm text-zinc-300" aria-label="Seat legend">
        {categories.map((c) => (
          <span key={c.id} className="inline-flex items-center gap-2">
            <span className={`h-3 w-3 rounded-[4px] border-2 ${c.style.ring}`} aria-hidden /> {c.name} · {inr(c.price)}
          </span>
        ))}
        <span className="inline-flex items-center gap-2"><span className="h-3 w-3 rounded-[4px] bg-brand-600" aria-hidden /> Selected</span>
        <span className="inline-flex items-center gap-2"><span className="h-3 w-3 rounded-[4px] bg-zinc-700" aria-hidden /> Booked</span>
      </div>

      {isLoading ? <div className="skeleton mt-8 h-96" aria-label="Loading seat map" /> : (
        <section className="mt-6 overflow-x-auto rounded-3xl glass p-4 scroll-thin sm:p-8" aria-label="Seat map">
          <div className="mx-auto min-w-[560px] max-w-2xl">
            {/* Curved screen indicator */}
            <div aria-hidden className="mx-auto mb-2 h-10 w-4/5 rounded-[100%] border-t-4 border-brand-400/80 bg-gradient-to-b from-brand-500/25 to-transparent shadow-[0_-6px_30px_rgba(244,63,94,.35)]" />
            <p className="mb-8 text-center text-[11px] font-bold uppercase tracking-[.35em] text-zinc-500">Screen this way</p>

            <div className="space-y-2">
              {rows.map(([rowLabel, rowSeats]) => {
                const sorted = [...rowSeats].sort((a, b) => a.seatNumber - b.seatNumber);
                const aisleAfter = Math.floor(sorted.length / 2);
                return (
                  <div key={rowLabel} className="flex items-center justify-center gap-1.5">
                    <span className="w-5 shrink-0 text-center text-xs font-bold text-zinc-500" aria-hidden>{rowLabel}</span>
                    {sorted.map((seat, i) => {
                      const isSelected = selected.some((s) => s.label === seat.label);
                      const unavailable = seat.status !== 'AVAILABLE';
                      return (
                        <span key={seat.id} className="contents">
                          {i === aisleAfter && <span className="w-6 shrink-0" aria-hidden />}
                          <button
                            type="button" disabled={unavailable} onClick={() => toggle(seat)}
                            aria-pressed={isSelected}
                            aria-label={`Seat ${seat.label}, ${seat.categoryName}, ${inr(seat.price)}${unavailable ? ', unavailable' : isSelected ? ', selected' : ''}`}
                            title={`${seat.label} · ${seat.categoryName} · ${inr(seat.price)}`}
                            className={`grid h-8 w-8 shrink-0 place-items-center rounded-t-lg rounded-b-[4px] border text-[10px] font-semibold transition sm:h-9 sm:w-9 ${
                              unavailable
                                ? 'cursor-not-allowed border-zinc-800 bg-zinc-800/80 text-zinc-600'
                                : isSelected
                                  ? 'border-brand-500 bg-gradient-to-b from-brand-500 to-brand-700 text-white shadow-glow'
                                  : `bg-white/[.03] ${catStyle(seat.categoryId).ring}`
                            }`}
                          >
                            {seat.seatNumber}
                          </button>
                        </span>
                      );
                    })}
                    <span className="w-5 shrink-0 text-center text-xs font-bold text-zinc-500" aria-hidden>{rowLabel}</span>
                  </div>
                );
              })}
            </div>
            <p className="mt-8 text-center text-xs text-zinc-500">Best view: rows D–H, centre seats · Recliner rows have extra legroom</p>
          </div>
        </section>
      )}

      {error && <p role="alert" className="mt-4 rounded-2xl border border-brand-500/30 bg-brand-600/10 px-4 py-3 text-sm text-brand-200">{error}</p>}

      {/* Sticky summary bar */}
      <div className="fixed inset-x-0 bottom-0 z-30 border-t border-white/10 bg-ink-950/85 backdrop-blur-xl">
        <div className="mx-auto flex max-w-6xl flex-wrap items-center gap-3 px-4 py-4 sm:px-6">
          <div className="min-w-0 flex-1">
            <p className="truncate text-sm text-zinc-300">
              {selected.length ? <><strong className="text-white">{selected.length} seat{selected.length > 1 ? 's' : ''}</strong> · {selected.map((s) => s.label).join(', ')}</> : 'Select up to 10 seats to continue'}
            </p>
            <p className="font-display text-lg font-extrabold text-white">{selected.length ? inr(total) : '—'} <span className="text-xs font-normal text-zinc-500">incl. taxes</span></p>
          </div>
          <button onClick={proceed} disabled={!selected.length || lockMutation.isPending} className="btn-primary min-w-[190px]">
            {lockMutation.isPending ? <><Loader2 size={17} className="animate-spin" aria-hidden /> Locking seats…</> : <><Lock size={16} aria-hidden /> {user ? 'Proceed to pay' : 'Sign in to book'}</>}
          </button>
        </div>
      </div>
    </main>
  );
}
