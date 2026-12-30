import { useEffect, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { useMutation, useQueryClient } from '@tanstack/react-query';
import { motion } from 'framer-motion';
import { QRCodeSVG } from 'qrcode.react';
import { BadgeCheck, CreditCard, Loader2, Lock, MapPin, ShieldCheck, Smartphone, Timer, Ticket } from 'lucide-react';
import { api } from '../lib/api';
import { fmtDateTime, inr } from '../lib/format';
import type { Booking } from '../types';

/** Pending (locked) booking handed over from seat selection via sessionStorage. */
function readPending(): Booking | null {
  try { return JSON.parse(sessionStorage.getItem('getmytix_pending_booking') || 'null'); } catch { return null; }
}

/**
 * Checkout: 5-minute seat-lock countdown, mock card/UPI payment with real
 * validation, then payment -> confirm -> QR ticket success screen.
 */
export default function Checkout() {
  const navigate = useNavigate();
  const queryClient = useQueryClient();
  const [booking] = useState<Booking | null>(readPending);
  const [confirmed, setConfirmed] = useState<Booking | null>(null);
  const [method, setMethod] = useState<'CARD' | 'UPI'>('CARD');
  const [error, setError] = useState('');
  const [form, setForm] = useState({ card: '', expiry: '', cvv: '', name: '', upi: '' });
  const [secondsLeft, setSecondsLeft] = useState(() =>
    booking?.expiresAt ? Math.max(0, Math.floor((new Date(booking.expiresAt).getTime() - Date.now()) / 1000)) : 300);

  useEffect(() => {
    if (confirmed) return;
    const t = setInterval(() => setSecondsLeft((s) => Math.max(0, s - 1)), 1000);
    return () => clearInterval(t);
  }, [confirmed]);

  // Pay exactly the locked amount so the payment always matches the booking record.
  const grandTotal = booking?.totalAmount || 0;

  const payMutation = useMutation({
    mutationFn: async () => {
      if (!booking) throw new Error('No booking in progress');
      // 1) charge (idempotency key generated inside api.pay)  2) confirm the booking
      const payment = await api.pay(booking.id, grandTotal, method);
      if (!/SUCCESS|PAID|COMPLETED/i.test(payment.status)) throw new Error('Payment was not successful. Please retry.');
      return api.confirm(booking.id, payment.id);
    },
    onSuccess: (b) => {
      sessionStorage.removeItem('getmytix_pending_booking');
      setConfirmed({ ...booking, ...b, venueName: booking?.venueName, city: booking?.city });
      queryClient.invalidateQueries({ queryKey: ['my-bookings'] });
      queryClient.invalidateQueries({ queryKey: ['notifications'] });
    },
    onError: (e) => setError(e instanceof Error ? e.message : 'Payment failed. Your seats are still locked — please retry.'),
  });

  const validate = (): string => {
    if (secondsLeft <= 0) return 'Your seat lock has expired. Please pick your seats again.';
    if (method === 'CARD') {
      if (form.card.replace(/\s/g, '').length < 15) return 'Enter a valid 16-digit card number.';
      if (!/^(0[1-9]|1[0-2])\/\d{2}$/.test(form.expiry)) return 'Expiry must be MM/YY.';
      if (!/^\d{3,4}$/.test(form.cvv)) return 'Enter the 3-digit CVV.';
      if (form.name.trim().length < 3) return 'Enter the name on the card.';
    } else if (!/^[\w.\-]{2,}@[a-zA-Z]{2,}$/.test(form.upi.trim())) {
      return 'Enter a valid UPI ID, e.g. yourname@okhdfcbank.';
    }
    return '';
  };

  const submit = (e: React.FormEvent) => {
    e.preventDefault();
    const problem = validate();
    setError(problem);
    if (!problem) payMutation.mutate();
  };

  const formatCard = (v: string) => v.replace(/\D/g, '').slice(0, 16).replace(/(\d{4})(?=\d)/g, '$1 ');
  const formatExpiry = (v: string) => {
    const d = v.replace(/\D/g, '').slice(0, 4);
    return d.length > 2 ? `${d.slice(0, 2)}/${d.slice(2)}` : d;
  };

  if (!booking && !confirmed) {
    return (
      <main className="mx-auto max-w-3xl px-4 py-20 text-center">
        <Ticket className="mx-auto text-zinc-600" size={44} aria-hidden />
        <h1 className="mt-4 font-display text-3xl font-extrabold">No booking in progress</h1>
        <p className="mt-3 text-zinc-400">Pick a show and your seats first — we’ll hold them for 5 minutes while you pay.</p>
        <Link to="/" className="btn-primary mt-6">Browse shows</Link>
      </main>
    );
  }

  /* ---------------- Success screen with QR ticket ---------------- */
  if (confirmed) {
    return (
      <main className="mx-auto max-w-2xl px-4 pb-20 pt-12 sm:px-6">
        <motion.div initial={{ opacity: 0, scale: 0.95 }} animate={{ opacity: 1, scale: 1 }} transition={{ type: 'spring', stiffness: 160, damping: 18 }}>
          <div className="text-center">
            <span className="mx-auto grid h-16 w-16 place-items-center rounded-full bg-emerald-500/15 text-emerald-400"><BadgeCheck size={34} aria-hidden /></span>
            <h1 className="mt-4 font-display text-3xl font-extrabold text-white">You’re in! 🎉</h1>
            <p className="mt-2 text-zinc-400">Booking confirmed. Show this QR at the entry — no printout needed.</p>
          </div>
          <article className="mt-8 overflow-hidden rounded-[2rem] glass shadow-card" aria-label="Your ticket">
            <div className="bg-gradient-to-r from-brand-700 via-brand-600 to-accent-500 px-6 py-5">
              <p className="text-xs font-bold uppercase tracking-widest text-white/80">GETMYTIX · M-Ticket</p>
              <h2 className="mt-1 font-display text-2xl font-extrabold text-white">{confirmed.eventTitle}</h2>
              <p className="text-sm text-white/85">{fmtDateTime(confirmed.showTime)}{confirmed.venueName ? ` · ${confirmed.venueName}` : ''}</p>
            </div>
            <div className="grid items-center gap-6 p-6 sm:grid-cols-[1fr_auto]">
              <dl className="space-y-3 text-sm">
                <div><dt className="text-zinc-500">Seats</dt><dd className="font-display text-lg font-bold text-white">{confirmed.seatLabels.join(', ')}</dd></div>
                <div><dt className="text-zinc-500">Booking code</dt><dd className="font-mono text-lg font-bold tracking-widest text-accent-300">{confirmed.bookingCode}</dd></div>
                <div><dt className="text-zinc-500">Amount paid</dt><dd className="font-semibold text-white">{inr(confirmed.totalAmount)}</dd></div>
                <div><dt className="text-zinc-500">Status</dt><dd><span className="chip border-emerald-500/40 text-emerald-300">{confirmed.status}</span></dd></div>
              </dl>
              <div className="mx-auto rounded-2xl bg-white p-3">
                <QRCodeSVG value={`GETMYTIX:${confirmed.bookingCode}:${confirmed.eventTitle}:${confirmed.seatLabels.join(',')}`} size={168} aria-label={`QR code for booking ${confirmed.bookingCode}`} />
              </div>
            </div>
          </article>
          <div className="mt-6 flex flex-wrap justify-center gap-3">
            <Link to="/my-tickets" className="btn-primary">View my tickets</Link>
            <Link to="/" className="btn-ghost">Book another show</Link>
          </div>
        </motion.div>
      </main>
    );
  }

  /* ---------------- Payment screen ---------------- */
  const mm = String(Math.floor(secondsLeft / 60)).padStart(2, '0');
  const ss = String(secondsLeft % 60).padStart(2, '0');
  const b = booking!;

  return (
    <main className="mx-auto max-w-6xl px-4 pb-20 pt-8 sm:px-6">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <h1 className="font-display text-3xl font-extrabold text-white">Checkout</h1>
        <span className={`chip ${secondsLeft < 60 ? 'border-brand-500/50 text-brand-300' : 'border-accent-500/40 text-accent-300'}`} role="timer" aria-label={`Seats locked for ${mm} minutes ${ss} seconds`}>
          <Timer size={14} aria-hidden /> Seats locked · {mm}:{ss}
        </span>
      </div>

      <div className="mt-7 grid gap-6 lg:grid-cols-[1fr_380px]">
        {/* Payment form */}
        <form onSubmit={submit} className="rounded-3xl glass p-6 sm:p-8" noValidate>
          <h2 className="flex items-center gap-2 font-display text-lg font-bold text-white"><ShieldCheck className="text-emerald-400" size={19} aria-hidden /> Secure payment</h2>
          <div className="mt-5 grid grid-cols-2 gap-2 rounded-2xl border border-white/10 bg-white/5 p-1.5" role="tablist" aria-label="Payment method">
            {([['CARD', 'Card', CreditCard], ['UPI', 'UPI', Smartphone]] as const).map(([key, label, Icon]) => (
              <button key={key} type="button" role="tab" aria-selected={method === key} onClick={() => setMethod(key)}
                className={`flex items-center justify-center gap-2 rounded-xl py-2.5 text-sm font-semibold transition ${method === key ? 'bg-gradient-to-r from-brand-600 to-brand-500 text-white shadow-glow' : 'text-zinc-300 hover:bg-white/5'}`}>
                <Icon size={16} aria-hidden /> {label}
              </button>
            ))}
          </div>

          {method === 'CARD' ? (
            <div className="mt-6 space-y-4">
              <div>
                <label htmlFor="card" className="label">Card number</label>
                <input id="card" inputMode="numeric" autoComplete="cc-number" placeholder="4242 4242 4242 4242" className="input font-mono tracking-wider"
                  value={form.card} onChange={(e) => setForm({ ...form, card: formatCard(e.target.value) })} />
              </div>
              <div className="grid grid-cols-2 gap-4">
                <div>
                  <label htmlFor="expiry" className="label">Expiry (MM/YY)</label>
                  <input id="expiry" inputMode="numeric" autoComplete="cc-exp" placeholder="12/28" className="input"
                    value={form.expiry} onChange={(e) => setForm({ ...form, expiry: formatExpiry(e.target.value) })} />
                </div>
                <div>
                  <label htmlFor="cvv" className="label">CVV</label>
                  <input id="cvv" inputMode="numeric" autoComplete="cc-csc" placeholder="•••" type="password" maxLength={4} className="input"
                    value={form.cvv} onChange={(e) => setForm({ ...form, cvv: e.target.value.replace(/\D/g, '') })} />
                </div>
              </div>
              <div>
                <label htmlFor="cardname" className="label">Name on card</label>
                <input id="cardname" autoComplete="cc-name" placeholder="LEELAM YADU" className="input"
                  value={form.name} onChange={(e) => setForm({ ...form, name: e.target.value })} />
              </div>
            </div>
          ) : (
            <div className="mt-6">
              <label htmlFor="upi" className="label">UPI ID</label>
              <input id="upi" placeholder="yourname@okhdfcbank" className="input" autoComplete="off"
                value={form.upi} onChange={(e) => setForm({ ...form, upi: e.target.value })} />
              <p className="mt-2 text-xs text-zinc-500">A collect request will be sent to your UPI app. Approve it to confirm.</p>
            </div>
          )}

          {error && <p role="alert" className="mt-5 rounded-2xl border border-brand-500/30 bg-brand-600/10 px-4 py-3 text-sm text-brand-200">{error}</p>}
          {secondsLeft <= 0 && (
            <button type="button" onClick={() => navigate('/')} className="btn-ghost mt-5 w-full">Lock expired — pick seats again</button>
          )}

          <button type="submit" disabled={payMutation.isPending || secondsLeft <= 0} className="btn-primary mt-6 w-full !py-4 text-base">
            {payMutation.isPending ? <><Loader2 size={18} className="animate-spin" aria-hidden /> Processing payment…</> : <><Lock size={16} aria-hidden /> Pay {inr(grandTotal)}</>}
          </button>
          <p className="mt-3 text-center text-xs text-zinc-500">Demo checkout — no real money moves. 256-bit encrypted · PCI-DSS compliant flow.</p>
        </form>

        {/* Booking summary */}
        <aside className="h-fit rounded-3xl glass p-6" aria-label="Booking summary">
          <h2 className="font-display text-lg font-bold text-white">Booking summary</h2>
          <p className="mt-4 font-display text-xl font-extrabold text-white">{b.eventTitle}</p>
          <p className="mt-1 text-sm text-zinc-400">{fmtDateTime(b.showTime)}</p>
          {b.venueName && <p className="mt-1 flex items-center gap-1 text-sm text-zinc-400"><MapPin size={13} aria-hidden /> {b.venueName}{b.city ? `, ${b.city}` : ''}</p>}
          <p className="mt-3"><span className="chip">Seats: {b.seatLabels.join(', ')}</span></p>
          <dl className="mt-5 space-y-2.5 border-t border-dashed border-white/15 pt-5 text-sm">
            <div className="flex justify-between"><dt className="text-zinc-400">Tickets ({b.seatLabels.length})</dt><dd className="font-medium text-white">{inr(b.totalAmount)}</dd></div>
            <div className="flex justify-between"><dt className="text-zinc-400">Convenience fee</dt><dd className="font-medium text-emerald-300">FREE</dd></div>
            <div className="flex justify-between border-t border-white/10 pt-3 text-base"><dt className="font-semibold text-white">Total payable</dt><dd className="font-display font-extrabold text-accent-300">{inr(grandTotal)}</dd></div>
          </dl>
          <p className="mt-4 rounded-xl bg-white/5 px-3.5 py-3 text-xs leading-relaxed text-zinc-400">
            Booking code <span className="font-mono font-bold text-zinc-200">{b.bookingCode}</span> · Free cancellation up to 4 hours before the show.
          </p>
        </aside>
      </div>
    </main>
  );
}
