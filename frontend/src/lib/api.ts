/**
 * API client with graceful mock fallback.
 *
 * Strategy: try the real gateway first with a short timeout. If it is
 * unreachable (network error / timeout — NOT a 4xx business error), flip the
 * app into "Demo mode" and serve the same contract from lib/mock.ts, so the
 * UI is fully demoable standalone. A 4xx from a reachable backend is a real
 * answer (e.g. wrong password) and is surfaced to the user, never masked.
 */
import type { AdminStats, AppNotification, AuthResponse, Booking, EventItem, NewEventInput, Payment, Seat, Show, User } from '../types';
import { mockApi } from './mock';

const BASE = (import.meta.env.VITE_API_URL as string | undefined) || 'http://localhost:8080';
const TIMEOUT_MS = 2500;

/* Demo-mode flag: module state + a window event so the header badge can react. */
let demoMode = false;
export const isDemoMode = () => demoMode;
function setDemoMode(on: boolean) {
  if (demoMode !== on) {
    demoMode = on;
    window.dispatchEvent(new CustomEvent('getmytix:demo-mode', { detail: on }));
  }
}

export const tokenStore = {
  get: () => localStorage.getItem('getmytix_token'),
  set: (t: string) => localStorage.setItem('getmytix_token', t),
  clear: () => localStorage.removeItem('getmytix_token'),
};

class ApiError extends Error { constructor(public status: number, message: string) { super(message); } }

async function request<T>(path: string, init: RequestInit = {}): Promise<T> {
  const controller = new AbortController();
  const timer = setTimeout(() => controller.abort(), TIMEOUT_MS);
  try {
    // Never send a stale token on auth endpoints — it makes login itself 401.
    const token = path.startsWith('/api/auth/') ? null : tokenStore.get();
    const res = await fetch(`${BASE}${path}`, {
      ...init,
      signal: controller.signal,
      headers: {
        'Content-Type': 'application/json',
        ...(token ? { Authorization: `Bearer ${token}` } : {}),
        ...(init.headers || {}),
      },
    });
    if (!res.ok) {
      let msg = `Request failed (${res.status})`;
      try { const body = await res.json(); msg = body.message || body.error || msg; } catch { /* keep default */ }
      throw new ApiError(res.status, msg);
    }
    setDemoMode(false);
    const data = await res.json();
    // Spring Page<T> responses wrap the list in { content: [...] }.
    if (data && !Array.isArray(data) && Array.isArray(data.content)) return data.content as T;
    return data as T;
  } finally {
    clearTimeout(timer);
  }
}

/** Run the real call; only fall back to mock when the backend is unreachable. */
async function withFallback<T>(real: () => Promise<T>, mock: () => Promise<T>): Promise<T> {
  if (demoMode) return mock(); // already known unreachable — don't stall every screen
  try {
    return await real();
  } catch (err) {
    if (err instanceof ApiError && err.status < 500) throw err; // real business error
    setDemoMode(true);
    return mock();
  }
}

const post = (body: unknown): RequestInit => ({ method: 'POST', body: JSON.stringify(body) });

export const api = {
  register: (name: string, email: string, password: string) =>
    withFallback<AuthResponse>(() => request('/api/auth/register', post({ name, email, password })), () => mockApi.register(name, email, password)),
  login: (email: string, password: string) =>
    withFallback<AuthResponse>(() => request('/api/auth/login', post({ email, password })), () => mockApi.login(email, password)),
  me: () => request<User>('/api/users/me'),

  events: (params: { type?: string; city?: string; search?: string }) => {
    const q = new URLSearchParams(Object.entries(params).filter(([, v]) => v) as [string, string][]);
    return withFallback<EventItem[]>(() => request(`/api/events?${q}`), () => mockApi.events(params));
  },
  event: (id: string) => withFallback<EventItem>(() => request(`/api/events/${id}`), async () => {
    const ev = await mockApi.event(id);
    if (!ev) throw new Error('Event not found');
    return ev;
  }),
  shows: (eventId: string) => withFallback<Show[]>(() => request(`/api/shows?eventId=${eventId}`), () => mockApi.shows(eventId)),
  seats: (showId: string) => withFallback<Seat[]>(async () => { const r = await request<{ seats: Seat[] }>(`/api/shows/${showId}/seats`); return Array.isArray(r) ? r : r.seats; }, () => mockApi.seats(showId)),

  lock: (input: { showId: string | number; eventTitle: string; showTime: string; seatLabels: string[]; totalAmount: number; venueName?: string; city?: string }) =>
    withFallback<Booking>(() => request('/api/bookings/lock', post(input)), () => mockApi.lock({ ...input, showId: String(input.showId) })),

  pay: (bookingId: string | number, amount: number, method: string) =>
    withFallback<Payment>(
      () => request('/api/payments', post({ bookingId, amount, idempotencyKey: crypto.randomUUID(), method })),
      () => mockApi.pay(String(bookingId), amount)),

  confirm: (bookingId: string | number, paymentId: string | number) =>
    withFallback<Booking>(() => request(`/api/bookings/${bookingId}/confirm`, post({ paymentId })), () => mockApi.confirm(String(bookingId))),

  myBookings: () => withFallback<Booking[]>(() => request('/api/bookings/my'), () => mockApi.myBookings()),
  notifications: () => withFallback<AppNotification[]>(() => request('/api/notifications/my'), () => mockApi.notifications()),

  adminStats: () => withFallback<AdminStats>(() => request('/api/admin/stats'), () => mockApi.stats()),
  organizerStats: () => withFallback<AdminStats>(() => request('/api/organizer/stats'), () => mockApi.stats()),
  createEvent: (input: NewEventInput, asOrganizer = false) =>
    withFallback<EventItem>(() => request(asOrganizer ? '/api/organizer/events' : '/api/admin/events', post(input)), () => mockApi.createEvent(input)),
  createVenue: (input: { name: string; city: string; address?: string }) =>
    withFallback(() => request('/api/admin/venues', post(input)), async () => ({ ...input, id: 'venue-' + Date.now() })),
  createShow: (input: { eventId: string | number; venueName: string; city: string; startTime: string }) =>
    withFallback(() => request('/api/admin/shows', post(input)), async () => ({ ...input, id: 'show-' + Date.now() })),
};
