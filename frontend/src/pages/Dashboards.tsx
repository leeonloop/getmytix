import { useState } from 'react';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import {
  Bar, BarChart, CartesianGrid, Cell, Legend, Pie, PieChart, ResponsiveContainer, Tooltip, XAxis, YAxis,
} from 'recharts';
import { CalendarPlus, Clapperboard, LayoutDashboard, Loader2, Percent, Plus, Star, TicketCheck } from 'lucide-react';
import { api } from '../lib/api';
import type { AdminStats, EventType, NewEventInput } from '../types';

const CHART_COLORS = ['#f43f5e', '#f59e0b', '#8b5cf6'];
const tooltipStyle = { background: '#1a1026', border: '1px solid rgba(255,255,255,.15)', borderRadius: 12, color: '#fff' } as const;

/* ---------------- Shared pieces ---------------- */
function StatCards({ stats }: { stats: AdminStats }) {
  const cards = [
    { label: 'Total events', value: stats.totalEvents, icon: Clapperboard },
    { label: 'Total shows', value: stats.totalShows, icon: CalendarPlus },
    { label: 'Seats booked', value: stats.bookedSeats.toLocaleString('en-IN'), icon: TicketCheck },
    { label: 'Occupancy', value: `${stats.occupancyPercent}%`, icon: Percent },
  ];
  return (
    <div className="grid grid-cols-2 gap-4 lg:grid-cols-4">
      {cards.map(({ label, value, icon: Icon }) => (
        <article key={label} className="rounded-3xl glass p-5">
          <span className="grid h-10 w-10 place-items-center rounded-xl bg-brand-600/15 text-brand-400"><Icon size={19} aria-hidden /></span>
          <p className="mt-3 font-display text-3xl font-extrabold text-white">{value}</p>
          <p className="text-sm text-zinc-500">{label}</p>
        </article>
      ))}
    </div>
  );
}

function Charts({ stats }: { stats: AdminStats }) {
  const byType = [
    { name: 'Movies', value: stats.movies },
    { name: 'Events', value: stats.events },
    { name: 'Concerts', value: stats.concerts },
  ];
  const occupancy = [
    { name: 'Booked', value: stats.bookedSeats },
    { name: 'Available', value: Math.max(0, stats.totalSeats - stats.bookedSeats) },
  ];
  return (
    <div className="grid gap-4 lg:grid-cols-2">
      <section className="rounded-3xl glass p-5" aria-label="Events by type chart">
        <h2 className="font-display text-base font-bold text-white">Events by type</h2>
        <div className="mt-4 h-64">
          <ResponsiveContainer width="100%" height="100%">
            <BarChart data={byType}>
              <CartesianGrid stroke="rgba(255,255,255,.07)" vertical={false} />
              <XAxis dataKey="name" tick={{ fill: '#a1a1aa', fontSize: 13 }} axisLine={false} tickLine={false} />
              <YAxis allowDecimals={false} tick={{ fill: '#a1a1aa', fontSize: 13 }} axisLine={false} tickLine={false} />
              <Tooltip contentStyle={tooltipStyle} cursor={{ fill: 'rgba(255,255,255,.04)' }} />
              <Bar dataKey="value" name="Titles" radius={[8, 8, 0, 0]}>
                {byType.map((_, i) => <Cell key={i} fill={CHART_COLORS[i]} />)}
              </Bar>
            </BarChart>
          </ResponsiveContainer>
        </div>
      </section>
      <section className="rounded-3xl glass p-5" aria-label="Seat occupancy chart">
        <h2 className="font-display text-base font-bold text-white">Seat occupancy · {stats.occupancyPercent}%</h2>
        <div className="mt-4 h-64">
          <ResponsiveContainer width="100%" height="100%">
            <PieChart>
              <Pie data={occupancy} dataKey="value" nameKey="name" innerRadius={62} outerRadius={92} paddingAngle={3} stroke="none">
                <Cell fill="#f43f5e" /><Cell fill="#34204d" />
              </Pie>
              <Tooltip contentStyle={tooltipStyle} formatter={(v: number) => v.toLocaleString('en-IN')} />
              <Legend formatter={(v: string) => <span style={{ color: '#d4d4d8' }}>{v}</span>} />
            </PieChart>
          </ResponsiveContainer>
        </div>
      </section>
    </div>
  );
}

const EMPTY_EVENT: NewEventInput = {
  title: '', type: 'MOVIE', city: 'Bangalore', venueName: '', description: '', genre: '', language: 'Hindi', durationMins: 120,
};

/** Add-event form shared by Admin & Organizer (organizer posts to its own endpoint). */
function AddEventForm({ asOrganizer }: { asOrganizer?: boolean }) {
  const queryClient = useQueryClient();
  const [form, setForm] = useState<NewEventInput>(EMPTY_EVENT);
  const [message, setMessage] = useState('');
  const mutation = useMutation({
    mutationFn: () => api.createEvent(form, asOrganizer),
    onSuccess: (ev) => {
      setMessage(`“${ev.title}” is live in ${ev.city}. It now appears in the catalogue.`);
      setForm(EMPTY_EVENT);
      queryClient.invalidateQueries({ queryKey: ['events'] });
      queryClient.invalidateQueries({ queryKey: ['admin-events'] });
      queryClient.invalidateQueries({ queryKey: ['admin-stats'] });
      queryClient.invalidateQueries({ queryKey: ['organizer-stats'] });
    },
    onError: (e) => setMessage(e instanceof Error ? e.message : 'Could not create the event.'),
  });
  const set = (key: keyof NewEventInput) => ({
    value: form[key],
    onChange: (e: React.ChangeEvent<HTMLInputElement | HTMLSelectElement | HTMLTextAreaElement>) =>
      setForm({ ...form, [key]: key === 'durationMins' ? Number(e.target.value) : e.target.value }),
  });

  return (
    <form
      className="rounded-3xl glass p-6"
      onSubmit={(e) => { e.preventDefault(); setMessage(''); mutation.mutate(); }}
    >
      <h2 className="flex items-center gap-2 font-display text-lg font-bold text-white"><Plus className="text-brand-400" aria-hidden /> Add new event</h2>
      <div className="mt-5 grid gap-4 sm:grid-cols-2">
        <div className="sm:col-span-2"><label htmlFor="ev-title" className="label">Title</label>
          <input id="ev-title" required placeholder="e.g. Neon Monsoon" className="input" {...set('title')} /></div>
        <div><label htmlFor="ev-type" className="label">Type</label>
          <select id="ev-type" className="input [&>option]:bg-ink-900" {...set('type')}>
            {(['MOVIE', 'EVENT', 'CONCERT'] as EventType[]).map((t) => <option key={t} value={t}>{t}</option>)}
          </select></div>
        <div><label htmlFor="ev-city" className="label">City</label>
          <select id="ev-city" className="input [&>option]:bg-ink-900" {...set('city')}>
            <option>Bangalore</option><option>Hyderabad</option>
          </select></div>
        <div><label htmlFor="ev-venue" className="label">Venue</label>
          <input id="ev-venue" required placeholder="PVR Orion Mall" className="input" {...set('venueName')} /></div>
        <div><label htmlFor="ev-genre" className="label">Genre</label>
          <input id="ev-genre" required placeholder="Action · Thriller" className="input" {...set('genre')} /></div>
        <div><label htmlFor="ev-lang" className="label">Language</label>
          <input id="ev-lang" required placeholder="Hindi" className="input" {...set('language')} /></div>
        <div><label htmlFor="ev-duration" className="label">Duration (minutes)</label>
          <input id="ev-duration" type="number" min={15} max={720} required className="input" {...set('durationMins')} /></div>
        <div className="sm:col-span-2"><label htmlFor="ev-desc" className="label">Description</label>
          <textarea id="ev-desc" required rows={3} placeholder="What makes this show unmissable?" className="input resize-none" {...set('description')} /></div>
      </div>
      {message && <p role="status" className="mt-4 rounded-2xl border border-emerald-500/30 bg-emerald-500/10 px-4 py-3 text-sm text-emerald-200">{message}</p>}
      <button type="submit" disabled={mutation.isPending} className="btn-primary mt-5">
        {mutation.isPending ? <><Loader2 size={16} className="animate-spin" aria-hidden /> Publishing…</> : 'Publish event'}
      </button>
    </form>
  );
}

/** Basic add-show form (Admin): pick event + venue + start time. */
function AddShowForm() {
  const { data: events = [] } = useQuery({ queryKey: ['admin-events'], queryFn: () => api.events({}) });
  const [form, setForm] = useState({ eventId: '', venueName: '', city: 'Bangalore', startTime: '' });
  const [message, setMessage] = useState('');
  const mutation = useMutation({
    mutationFn: () => api.createShow({ ...form, startTime: new Date(form.startTime).toISOString() }),
    onSuccess: () => setMessage('Show scheduled. It will appear on the event page.'),
    onError: (e) => setMessage(e instanceof Error ? e.message : 'Could not schedule the show.'),
  });
  return (
    <form className="rounded-3xl glass p-6" onSubmit={(e) => { e.preventDefault(); setMessage(''); mutation.mutate(); }}>
      <h2 className="flex items-center gap-2 font-display text-lg font-bold text-white"><CalendarPlus className="text-brand-400" aria-hidden /> Schedule a show</h2>
      <div className="mt-5 grid gap-4 sm:grid-cols-2">
        <div><label htmlFor="sh-event" className="label">Event</label>
          <select id="sh-event" required className="input [&>option]:bg-ink-900" value={form.eventId} onChange={(e) => setForm({ ...form, eventId: e.target.value })}>
            <option value="">Select event…</option>
            {events.map((ev) => <option key={ev.id} value={ev.id}>{ev.title} ({ev.city})</option>)}
          </select></div>
        <div><label htmlFor="sh-venue" className="label">Venue</label>
          <input id="sh-venue" required placeholder="INOX Garuda Mall" className="input" value={form.venueName} onChange={(e) => setForm({ ...form, venueName: e.target.value })} /></div>
        <div><label htmlFor="sh-city" className="label">City</label>
          <select id="sh-city" className="input [&>option]:bg-ink-900" value={form.city} onChange={(e) => setForm({ ...form, city: e.target.value })}>
            <option>Bangalore</option><option>Hyderabad</option>
          </select></div>
        <div><label htmlFor="sh-time" className="label">Start time</label>
          <input id="sh-time" type="datetime-local" required className="input [color-scheme:dark]" value={form.startTime} onChange={(e) => setForm({ ...form, startTime: e.target.value })} /></div>
      </div>
      {message && <p role="status" className="mt-4 rounded-2xl border border-emerald-500/30 bg-emerald-500/10 px-4 py-3 text-sm text-emerald-200">{message}</p>}
      <button type="submit" disabled={mutation.isPending} className="btn-primary mt-5">
        {mutation.isPending ? <><Loader2 size={16} className="animate-spin" aria-hidden /> Scheduling…</> : 'Schedule show'}
      </button>
    </form>
  );
}

function EventsTable({ title }: { title: string }) {
  const { data: events = [], isLoading } = useQuery({ queryKey: ['admin-events'], queryFn: () => api.events({}) });
  return (
    <section className="overflow-hidden rounded-3xl glass" aria-label={title}>
      <h2 className="px-6 pt-6 font-display text-lg font-bold text-white">{title}</h2>
      <div className="mt-4 overflow-x-auto scroll-thin">
        <table className="w-full min-w-[640px] text-left text-sm">
          <thead><tr className="border-y border-white/10 bg-white/[.03] text-xs uppercase tracking-wider text-zinc-500">
            <th className="px-6 py-3 font-semibold">Title</th><th className="px-4 py-3 font-semibold">Type</th>
            <th className="px-4 py-3 font-semibold">City</th><th className="px-4 py-3 font-semibold">Venue</th>
            <th className="px-4 py-3 font-semibold">Genre</th><th className="px-6 py-3 font-semibold">Rating</th>
          </tr></thead>
          <tbody>
            {isLoading && <tr><td colSpan={6} className="px-6 py-6 text-zinc-400">Loading events…</td></tr>}
            {events.map((ev) => (
              <tr key={ev.id} className="border-b border-white/5 transition hover:bg-white/[.03]">
                <td className="px-6 py-3.5 font-semibold text-white">{ev.title}</td>
                <td className="px-4 py-3.5"><span className="chip">{ev.type}</span></td>
                <td className="px-4 py-3.5 text-zinc-300">{ev.city}</td>
                <td className="max-w-[220px] truncate px-4 py-3.5 text-zinc-400">{ev.venueName}</td>
                <td className="px-4 py-3.5 text-zinc-400">{ev.genre}</td>
                <td className="px-6 py-3.5"><span className="inline-flex items-center gap-1 font-semibold text-accent-300"><Star size={13} fill="currentColor" aria-hidden />{ev.rating.toFixed(1)}</span></td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </section>
  );
}

/* ---------------- Pages ---------------- */
export function AdminDashboard() {
  const { data: stats, isLoading } = useQuery({ queryKey: ['admin-stats'], queryFn: () => api.adminStats() });
  return (
    <main className="mx-auto max-w-7xl space-y-6 px-4 pb-20 pt-10 sm:px-6">
      <div>
        <h1 className="flex items-center gap-2.5 font-display text-3xl font-extrabold text-white">
          <LayoutDashboard className="text-brand-400" aria-hidden /> Admin Dashboard
        </h1>
        <p className="mt-1.5 text-sm text-zinc-400">Catalogue health, occupancy and publishing — all in one place.</p>
      </div>
      {isLoading || !stats ? <div className="skeleton h-72" aria-label="Loading statistics" /> : <><StatCards stats={stats} /><Charts stats={stats} /></>}
      <div className="grid items-start gap-6 xl:grid-cols-2">
        <AddEventForm />
        <AddShowForm />
      </div>
      <EventsTable title="All events" />
    </main>
  );
}

export function OrganizerDashboard() {
  const { data: stats, isLoading } = useQuery({ queryKey: ['organizer-stats'], queryFn: () => api.organizerStats() });
  return (
    <main className="mx-auto max-w-7xl space-y-6 px-4 pb-20 pt-10 sm:px-6">
      <div>
        <h1 className="flex items-center gap-2.5 font-display text-3xl font-extrabold text-white">
          <Clapperboard className="text-brand-400" aria-hidden /> Organizer Dashboard
        </h1>
        <p className="mt-1.5 text-sm text-zinc-400">Your shows, your audience — track occupancy and publish new events.</p>
      </div>
      {isLoading || !stats ? <div className="skeleton h-72" aria-label="Loading statistics" /> : <><StatCards stats={stats} /><Charts stats={stats} /></>}
      <AddEventForm asOrganizer />
      <EventsTable title="Your events" />
    </main>
  );
}
