import { Link } from 'react-router-dom';
import { useQuery } from '@tanstack/react-query';
import { motion } from 'framer-motion';
import { QRCodeSVG } from 'qrcode.react';
import { CalendarDays, MapPin, Ticket } from 'lucide-react';
import { api } from '../lib/api';
import { fmtDateTime, inr } from '../lib/format';

const STATUS_STYLES: Record<string, string> = {
  CONFIRMED: 'border-emerald-500/40 text-emerald-300',
  LOCKED: 'border-accent-500/40 text-accent-300',
  CANCELLED: 'border-brand-500/40 text-brand-300',
  EXPIRED: 'border-zinc-500/40 text-zinc-400',
};

/** My Tickets: every booking as a scannable QR card with status. */
export default function MyTickets() {
  const { data: bookings = [], isLoading } = useQuery({ queryKey: ['my-bookings'], queryFn: () => api.myBookings() });

  return (
    <main className="mx-auto max-w-5xl px-4 pb-20 pt-10 sm:px-6">
      <h1 className="flex items-center gap-2.5 font-display text-3xl font-extrabold text-white">
        <Ticket className="text-brand-400" aria-hidden /> My Tickets
      </h1>
      <p className="mt-1.5 text-sm text-zinc-400">Show the QR at entry. Works offline once loaded.</p>

      {isLoading ? (
        <div className="mt-8 space-y-4">{[0, 1].map((i) => <div key={i} className="skeleton h-44" />)}</div>
      ) : bookings.length === 0 ? (
        <div className="mt-10 rounded-3xl glass p-12 text-center">
          <Ticket className="mx-auto text-zinc-600" size={44} aria-hidden />
          <h2 className="mt-4 font-display text-xl font-bold text-white">No tickets yet</h2>
          <p className="mx-auto mt-2 max-w-sm text-sm text-zinc-400">Your booked movies, events and concerts will live here with their QR codes.</p>
          <Link to="/" className="btn-primary mt-6">Find a show</Link>
        </div>
      ) : (
        <ul className="mt-8 space-y-5">
          {bookings.map((b, i) => (
            <motion.li key={b.id} initial={{ opacity: 0, y: 18 }} animate={{ opacity: 1, y: 0 }} transition={{ delay: i * 0.06 }}>
              <article className="overflow-hidden rounded-3xl glass shadow-card" aria-label={`Ticket for ${b.eventTitle}`}>
                <div className="grid sm:grid-cols-[1fr_auto]">
                  <div className="p-6">
                    <div className="flex flex-wrap items-start justify-between gap-3">
                      <h2 className="font-display text-xl font-extrabold text-white">{b.eventTitle}</h2>
                      <span className={`chip ${STATUS_STYLES[b.status] || 'text-zinc-300'}`}>{b.status}</span>
                    </div>
                    <p className="mt-2 flex items-center gap-1.5 text-sm text-zinc-300"><CalendarDays size={14} className="text-brand-400" aria-hidden /> {fmtDateTime(b.showTime)}</p>
                    {b.venueName && <p className="mt-1 flex items-center gap-1.5 text-sm text-zinc-400"><MapPin size={14} aria-hidden /> {b.venueName}{b.city ? `, ${b.city}` : ''}</p>}
                    <dl className="mt-4 flex flex-wrap gap-x-8 gap-y-2 text-sm">
                      <div><dt className="text-zinc-500">Seats</dt><dd className="font-display font-bold text-white">{b.seatLabels.join(', ')}</dd></div>
                      <div><dt className="text-zinc-500">Booking code</dt><dd className="font-mono font-bold tracking-widest text-accent-300">{b.bookingCode}</dd></div>
                      <div><dt className="text-zinc-500">Amount</dt><dd className="font-semibold text-white">{inr(b.totalAmount)}</dd></div>
                    </dl>
                    {b.status === 'LOCKED' && (
                      <Link to="/checkout" className="btn-primary mt-5 !px-5 !py-2.5 text-sm"
                        onClick={() => sessionStorage.setItem('getmytix_pending_booking', JSON.stringify(b))}>
                        Complete payment
                      </Link>
                    )}
                  </div>
                  {/* Perforated QR stub */}
                  <div className="flex items-center justify-center border-t border-dashed border-white/15 bg-white/[.03] p-6 sm:border-l sm:border-t-0">
                    <div className="rounded-2xl bg-white p-2.5">
                      <QRCodeSVG value={`GETMYTIX:${b.bookingCode}:${b.eventTitle}:${b.seatLabels.join(',')}`} size={118} aria-label={`QR code for booking ${b.bookingCode}`} />
                    </div>
                  </div>
                </div>
              </article>
            </motion.li>
          ))}
        </ul>
      )}
    </main>
  );
}
