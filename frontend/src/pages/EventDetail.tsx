import { useMemo, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { useQuery } from '@tanstack/react-query';
import { motion } from 'framer-motion';
import { ArrowLeft, Clock, Globe2, MapPin, Star, Ticket } from 'lucide-react';
import { api } from '../lib/api';
import { durationLabel, fmtDate, fmtTime, inr } from '../lib/format';
import Poster from '../components/Poster';
import type { Show } from '../types';

/** Event detail: banner + about + shows grouped by date, then venue. */
export default function EventDetail() {
  const { id = '' } = useParams();
  const [day, setDay] = useState<string | null>(null);

  const { data: event, isLoading } = useQuery({ queryKey: ['event', id], queryFn: () => api.event(id) });
  const { data: shows = [], isLoading: showsLoading } = useQuery({ queryKey: ['shows', id], queryFn: () => api.shows(id) });

  const days = useMemo(() => [...new Set(shows.map((s) => fmtDate(s.startTime)))], [shows]);
  const activeDay = day && days.includes(day) ? day : days[0];
  const dayShows = shows.filter((s) => fmtDate(s.startTime) === activeDay);
  const byVenue = useMemo(() => {
    const map = new Map<string, Show[]>();
    dayShows.forEach((s) => map.set(s.venueName, [...(map.get(s.venueName) || []), s]));
    return [...map.entries()];
  }, [dayShows]);

  if (isLoading) return <main className="mx-auto max-w-7xl px-4 py-10 sm:px-6"><div className="skeleton h-80" /><div className="skeleton mt-6 h-40" /></main>;
  if (!event) return (
    <main className="mx-auto max-w-3xl px-4 py-20 text-center">
      <h1 className="font-display text-3xl font-extrabold">Show not found</h1>
      <p className="mt-3 text-zinc-400">It may have sold out or been rescheduled.</p>
      <Link to="/" className="btn-primary mt-6">Browse shows</Link>
    </main>
  );

  const priceFrom = shows.length ? Math.min(...shows.flatMap((s) => s.categories.map((c) => c.price))) : null;

  return (
    <main className="pb-20">
      {/* Banner */}
      <section className="relative overflow-hidden border-b border-white/10">
        <div className="absolute inset-0 opacity-45 blur-2xl scale-110" aria-hidden><Poster event={event} tall /></div>
        <div className="absolute inset-0 bg-gradient-to-t from-ink-950 via-ink-950/70 to-ink-950/30" aria-hidden />
        <div className="relative mx-auto grid max-w-7xl gap-8 px-4 py-10 sm:px-6 md:grid-cols-[240px_1fr] md:py-14">
          <motion.div initial={{ opacity: 0, y: 20 }} animate={{ opacity: 1, y: 0 }} className="mx-auto w-48 overflow-hidden rounded-3xl border border-white/20 shadow-card md:w-full">
            <Poster event={event} />
          </motion.div>
          <motion.div initial={{ opacity: 0, y: 20 }} animate={{ opacity: 1, y: 0 }} transition={{ delay: 0.08 }} className="self-end">
            <Link to="/" className="inline-flex items-center gap-1.5 text-sm font-medium text-zinc-300 hover:text-white"><ArrowLeft size={15} aria-hidden /> All shows</Link>
            <h1 className="mt-3 font-display text-4xl font-extrabold tracking-tight text-white sm:text-5xl">{event.title}</h1>
            <div className="mt-4 flex flex-wrap gap-2">
              <span className="chip"><Star size={13} className="text-accent-400" fill="currentColor" aria-hidden /> {event.rating.toFixed(1)} / 10</span>
              <span className="chip">{event.genre}</span>
              <span className="chip"><Globe2 size={13} aria-hidden /> {event.language}</span>
              <span className="chip"><Clock size={13} aria-hidden /> {durationLabel(event.durationMins)}</span>
              <span className="chip"><MapPin size={13} aria-hidden /> {event.city}</span>
              {priceFrom !== null && <span className="chip border-brand-500/40 text-brand-300">From {inr(priceFrom)}</span>}
            </div>
            <p className="mt-5 max-w-2xl leading-relaxed text-zinc-300">{event.description}</p>
          </motion.div>
        </div>
      </section>

      {/* Shows */}
      <section className="mx-auto max-w-7xl px-4 pt-10 sm:px-6" aria-label="Available shows">
        <h2 className="flex items-center gap-2 font-display text-2xl font-extrabold text-white"><Ticket className="text-brand-400" aria-hidden /> Pick a showtime</h2>

        {showsLoading ? <div className="skeleton mt-6 h-48" /> : shows.length === 0 ? (
          <p className="mt-6 rounded-3xl glass p-8 text-zinc-300">No upcoming shows for this title yet — check back soon.</p>
        ) : (
          <>
            <div className="mt-6 flex gap-2 overflow-x-auto pb-1 scroll-thin" role="tablist" aria-label="Show date">
              {days.map((d) => (
                <button key={d} role="tab" aria-selected={activeDay === d} onClick={() => setDay(d)}
                  className={`shrink-0 rounded-2xl px-5 py-3 text-sm font-semibold transition ${activeDay === d ? 'bg-gradient-to-r from-brand-600 to-brand-500 text-white shadow-glow' : 'glass text-zinc-300 hover:bg-white/10'}`}>
                  {d}
                </button>
              ))}
            </div>

            <div className="mt-6 space-y-4">
              {byVenue.map(([venue, venueShows]) => (
                <article key={venue} className="rounded-3xl glass p-5 sm:p-6">
                  <h3 className="flex items-center gap-2 font-display text-base font-bold text-white">
                    <MapPin size={16} className="shrink-0 text-brand-400" aria-hidden /> {venue}
                    <span className="text-sm font-normal text-zinc-500">· {event.city}</span>
                  </h3>
                  <div className="mt-4 flex flex-wrap gap-3">
                    {venueShows.map((show) => {
                      const from = Math.min(...show.categories.map((c) => c.price));
                      const seatsLeft = show.categories.reduce((a, c) => a + c.availableSeats, 0);
                      const fillingFast = seatsLeft < 60;
                      return (
                        <Link key={show.id}
                          to={`/shows/${show.id}/seats`}
                          state={{ eventTitle: event.title, venueName: show.venueName, city: show.city, startTime: show.startTime }}
                          className="group rounded-2xl border border-white/10 bg-white/5 px-5 py-3.5 transition hover:border-brand-500/50 hover:bg-brand-600/10"
                          aria-label={`${fmtTime(show.startTime)} at ${venue}, from ${inr(from)}`}>
                          <span className="block font-display text-base font-bold text-white group-hover:text-brand-300">{fmtTime(show.startTime)}</span>
                          <span className="mt-0.5 block text-xs text-zinc-400">from {inr(from)}</span>
                          <span className={`mt-1 block text-[11px] font-semibold ${fillingFast ? 'text-accent-400' : 'text-emerald-400'}`}>
                            {fillingFast ? `Filling fast · ${seatsLeft} left` : 'Available'}
                          </span>
                        </Link>
                      );
                    })}
                  </div>
                </article>
              ))}
            </div>
            <p className="mt-5 text-xs text-zinc-500">Free cancellation up to 4 hours before showtime · M-Ticket QR entry, no printout needed.</p>
          </>
        )}
      </section>
    </main>
  );
}
