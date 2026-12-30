/**
 * MOCK FALLBACK DATA LAYER
 * ------------------------
 * When the gateway (VITE_API_URL) is unreachable, api.ts transparently serves
 * everything from here so the full product demo — browsing, seat maps, locking,
 * payment, QR tickets, admin stats — works standalone with no backend.
 * Bookings / added events persist in localStorage. This is demo data only;
 * shapes match the real API contract in types.ts one-to-one.
 */
import type { AdminStats, AppNotification, AuthResponse, Booking, EventItem, NewEventInput, Payment, Seat, Show, User } from '../types';
import { seeded } from './format';

const delay = (ms = 260) => new Promise((r) => setTimeout(r, ms));

/* ---------------- Demo accounts (same credentials as the seeded backend) ---------------- */
const DEMO_USERS: Array<User & { password: string }> = [
  { id: 1, name: 'Aarav Admin', email: 'admin@getmytix.in', password: 'Admin@123', role: 'ADMIN' },
  { id: 2, name: 'Olivia Organizer', email: 'organizer@getmytix.in', password: 'Organizer@123', role: 'ORGANIZER' },
  { id: 3, name: 'Leelam Yadu', email: 'user@getmytix.in', password: 'User@123', role: 'USER' },
];

/* ---------------- Catalogue: Bangalore + Hyderabad ---------------- */
const CATALOGUE: EventItem[] = [
  { id: 1, title: 'Neon Monsoon', type: 'MOVIE', city: 'Bangalore', venueName: 'PVR Orion Mall, Rajajinagar', language: 'Hindi', genre: 'Romance · Drama', durationMins: 142, rating: 8.7, hue: 338, description: 'Two strangers keep meeting every time it rains in Mumbai — and every meeting rewrites the last. A lush, rain-soaked romance shot entirely on monsoon nights, with a soundtrack you will hum for weeks.' },
  { id: 2, title: 'KGF: Chapter Zero', type: 'MOVIE', city: 'Bangalore', venueName: 'INOX Garuda Mall', language: 'Kannada', genre: 'Action · Thriller', durationMins: 158, rating: 9.1, hue: 28, description: 'Before the legend, there was the mine. A young drifter arrives in the gold fields with nothing but a promise — and leaves as the name everyone whispers. Dolby Atmos, laser projection.' },
  { id: 3, title: 'The Last Local', type: 'MOVIE', city: 'Hyderabad', venueName: 'AMB Cinemas, Gachibowli', language: 'Telugu', genre: 'Thriller · Mystery', durationMins: 131, rating: 8.4, hue: 210, description: 'The 11:47 local never reaches its last station. One night, one missing passenger, and a conductor who has seen this exact night before. A tight, twisty mystery.' },
  { id: 4, title: 'Skyline Heist', type: 'MOVIE', city: 'Hyderabad', venueName: 'PVR Inorbit, Hitech City', language: 'English', genre: 'Action · Heist', durationMins: 124, rating: 8.2, hue: 262, description: 'Five specialists, one impossible vault on the 88th floor, and a storm that grounds every helicopter in the city. The year\u2019s slickest heist, in IMAX.' },
  { id: 5, title: 'Paper Boats', type: 'MOVIE', city: 'Bangalore', venueName: 'Cinepolis Nexus Koramangala', language: 'Malayalam', genre: 'Family · Drama', durationMins: 118, rating: 9.3, hue: 168, description: 'A grandfather, a granddaughter, and a hundred paper boats down a Kochi canal. The gentlest film of the year — bring tissues, leave smiling.' },
  { id: 6, title: 'Bangalore Comedy Carnival', type: 'EVENT', city: 'Bangalore', venueName: 'Good Shepherd Auditorium', language: 'English · Hindi', genre: 'Stand-up Comedy', durationMins: 120, rating: 8.9, hue: 45, description: 'Six headliners, one stage, zero filters. Traffic, landlords, startups and shaadi season — the city roasts itself for two hours straight.' },
  { id: 7, title: 'Hyderabad Food & Craft Fest', type: 'EVENT', city: 'Hyderabad', venueName: 'Hitex Exhibition Centre', language: '—', genre: 'Food · Lifestyle', durationMins: 480, rating: 8.5, hue: 16, description: '120+ food stalls, craft brewers, indie makers and a biryani championship judged live. Day pass includes all tastings in the chef\u2019s arena.' },
  { id: 8, title: 'Startup Demo Night BLR', type: 'EVENT', city: 'Bangalore', venueName: 'WeWork Galaxy, Residency Road', language: 'English', genre: 'Tech · Networking', durationMins: 180, rating: 8.1, hue: 190, description: 'Twelve early-stage teams demo live to founders, angels and curious builders. Includes networking mixer and product teardown panel.' },
  { id: 9, title: 'Classical Dawn: Raga by the Lake', type: 'EVENT', city: 'Hyderabad', venueName: 'Shilparamam Amphitheatre', language: '—', genre: 'Classical Music', durationMins: 150, rating: 9.0, hue: 280, description: 'Sunrise ragas as the light breaks over the lake — veena, mridangam and flute in an open-air amphitheatre. Chai and filter coffee on the house.' },
  { id: 10, title: 'Arijit Live — India Tour', type: 'CONCERT', city: 'Bangalore', venueName: 'Nice Grounds, Madavara', language: 'Hindi', genre: 'Bollywood · Live', durationMins: 180, rating: 9.6, hue: 348, description: 'The voice of a generation, live under the Bangalore sky. Full orchestra, three hours, every song you have ever cried to in a cab.' },
  { id: 11, title: 'Sunburn Arena ft. Nucleya', type: 'CONCERT', city: 'Hyderabad', venueName: 'GMR Arena, Shamshabad', language: '—', genre: 'EDM · Bass', durationMins: 240, rating: 8.8, hue: 300, description: 'Bass drops, dhol samples and a light show you can see from the runway. India\u2019s biggest electronic night returns to Hyderabad.' },
  { id: 12, title: 'Indie Waves: Prateek Kuhad', type: 'CONCERT', city: 'Bangalore', venueName: 'Phoenix Mall of Asia Lawns', language: 'Hindi · English', genre: 'Indie · Acoustic', durationMins: 150, rating: 9.2, hue: 200, description: 'An intimate open-air evening of cold/mess, kasoor and new unreleased songs — string quartet, fairy lights, Bangalore weather doing its thing.' },
  { id: 13, title: 'Sufi Night with Harshdeep', type: 'CONCERT', city: 'Hyderabad', venueName: 'Taramati Baradari', language: 'Punjabi · Urdu', genre: 'Sufi · Folk', durationMins: 135, rating: 9.0, hue: 120, description: 'Sufi kalams and folk ballads inside a 400-year-old caravanserai. Limited seats, candle-lit courtyard, unforgettable acoustics.' },
];

/* Events added via Admin/Organizer in demo mode persist locally and join the catalogue. */
const ADDED_KEY = 'getmytix_mock_events';
const addedEvents = (): EventItem[] => { try { return JSON.parse(localStorage.getItem(ADDED_KEY) || '[]'); } catch { return []; } };
export const allMockEvents = () => [...addedEvents(), ...CATALOGUE];

/* ---------------- Shows: generated for the next 3 days per event ---------------- */
const SHOW_TIMES: Record<string, string[]> = {
  MOVIE: ['10:30', '13:45', '17:00', '20:30', '23:00'],
  EVENT: ['11:00', '16:00', '19:30'],
  CONCERT: ['18:00', '19:30'],
};
const ALT_VENUES: Record<string, string[]> = {
  Bangalore: ['PVR Orion Mall, Rajajinagar', 'INOX Garuda Mall', 'Cinepolis Nexus Koramangala', 'PVR Vega City, Bannerghatta Rd'],
  Hyderabad: ['AMB Cinemas, Gachibowli', 'PVR Inorbit, Hitech City', 'Asian Cine Square, Uppal', 'Cinepolis Mantra Mall'],
};

function categoriesFor(ev: EventItem, showId: string) {
  const rnd = seeded(showId);
  const base = ev.type === 'CONCERT' ? 1499 : ev.type === 'EVENT' ? 699 : 280;
  const mk = (id: string, name: string, mult: number, total: number) => {
    const booked = Math.floor(total * (0.25 + rnd() * 0.55));
    return { id, name, price: Math.round((base * mult) / 10) * 10 - 1, totalSeats: total, availableSeats: total - booked, reservedSeating: true };
  };
  return ev.type === 'MOVIE'
    ? [mk('silver', 'Silver', 1, 96), mk('gold', 'Gold', 1.6, 80), mk('recliner', 'Recliner', 2.6, 32)]
    : [mk('silver', 'Silver', 1, 120), mk('gold', 'Gold', 1.8, 90), mk('platinum', 'Platinum', 3, 40)];
}

export function mockShows(eventId: string | number): Show[] {
  const ev = allMockEvents().find((e) => String(e.id) === String(eventId));
  if (!ev) return [];
  const venues = [ev.venueName, ...(ALT_VENUES[ev.city] || []).filter((v) => v !== ev.venueName).slice(0, ev.type === 'MOVIE' ? 2 : 0)];
  const shows: Show[] = [];
  for (let day = 0; day < 3; day++) {
    venues.forEach((venue, vi) => {
      SHOW_TIMES[ev.type].slice(0, vi === 0 ? undefined : 3).forEach((t, ti) => {
        const [h, m] = t.split(':').map(Number);
        const start = new Date(); start.setDate(start.getDate() + day); start.setHours(h, m, 0, 0);
        if (start.getTime() < Date.now() - 30 * 60000) return; // hide shows already started
        const id = `${ev.id}-${day}-${vi}-${ti}`;
        shows.push({ id, eventId: ev.id, venueName: venue, city: ev.city, startTime: start.toISOString(), categories: categoriesFor(ev, id) });
      });
    });
  }
  return shows.sort((a, b) => a.startTime.localeCompare(b.startTime));
}

/* ---------------- Seat map generation ----------------
   Rows A–C = front category, D–H = middle, I–J = premium (mirrors category order
   from the show). ~35% pre-booked, deterministically, so the map looks lived-in. */
export function mockSeats(showId: string): Seat[] {
  const [eventId] = showId.split('-');
  const ev = allMockEvents().find((e) => String(e.id) === eventId);
  const show = ev ? mockShows(ev.id).find((s) => String(s.id) === showId) : undefined;
  const cats = show?.categories ?? categoriesFor(ev ?? CATALOGUE[0], showId);
  const rnd = seeded('seats-' + showId);
  const rows: Array<{ label: string; cat: number; count: number }> = [
    ...['A', 'B', 'C'].map((label) => ({ label, cat: 0, count: 16 })),
    ...['D', 'E', 'F', 'G', 'H'].map((label) => ({ label, cat: 1, count: 16 })),
    ...['I', 'J'].map((label) => ({ label, cat: 2, count: 12 })),
  ];
  const seats: Seat[] = [];
  rows.forEach(({ label, cat, count }) => {
    const c = cats[Math.min(cat, cats.length - 1)];
    for (let n = 1; n <= count; n++) {
      const r = rnd();
      seats.push({
        id: `${showId}-${label}${n}`, categoryId: c.id, categoryName: c.name,
        rowLabel: label, seatNumber: n, label: `${label}${n}`,
        status: r < 0.32 ? 'BOOKED' : r < 0.37 ? 'LOCKED' : 'AVAILABLE', price: c.price,
      });
    }
  });
  return seats;
}

/* ---------------- Mock bookings / notifications (localStorage) ---------------- */
const BOOKINGS_KEY = 'getmytix_mock_bookings';
const readBookings = (): Booking[] => { try { return JSON.parse(localStorage.getItem(BOOKINGS_KEY) || '[]'); } catch { return []; } };
const writeBookings = (b: Booking[]) => localStorage.setItem(BOOKINGS_KEY, JSON.stringify(b));

const code = () => 'GMT' + Math.random().toString(36).slice(2, 8).toUpperCase();

export const mockApi = {
  async login(email: string, password: string): Promise<AuthResponse> {
    await delay();
    const u = DEMO_USERS.find((x) => x.email === email.trim().toLowerCase() && x.password === password);
    if (!u) throw new Error('Invalid email or password. Try a demo account below.');
    const { password: _pw, ...user } = u;
    return { token: 'mock-jwt-' + btoa(user.email), user };
  },
  async register(name: string, email: string, _password: string): Promise<AuthResponse> {
    await delay();
    const user: User = { id: Date.now(), name, email: email.trim().toLowerCase(), role: 'USER' };
    return { token: 'mock-jwt-' + btoa(user.email), user };
  },
  async events(params: { type?: string; city?: string; search?: string }): Promise<EventItem[]> {
    await delay(180);
    return allMockEvents().filter((e) =>
      (!params.type || e.type === params.type) &&
      (!params.city || e.city === params.city) &&
      (!params.search || `${e.title} ${e.genre} ${e.venueName}`.toLowerCase().includes(params.search.toLowerCase())));
  },
  async event(id: string) { await delay(150); return allMockEvents().find((e) => String(e.id) === id) ?? null; },
  async shows(eventId: string) { await delay(150); return mockShows(eventId); },
  async seats(showId: string) { await delay(200); return mockSeats(showId); },
  async lock(input: { showId: string; eventTitle: string; showTime: string; seatLabels: string[]; totalAmount: number; venueName?: string; city?: string }): Promise<Booking> {
    await delay(350);
    const booking: Booking = {
      id: 'mock-' + Date.now(), bookingCode: code(), status: 'LOCKED',
      totalAmount: input.totalAmount, seatLabels: input.seatLabels, eventTitle: input.eventTitle,
      showTime: input.showTime, showId: input.showId, venueName: input.venueName, city: input.city,
      expiresAt: new Date(Date.now() + 5 * 60000).toISOString(), createdAt: new Date().toISOString(),
    };
    writeBookings([booking, ...readBookings()]);
    return booking;
  },
  async pay(_bookingId: string, _amount: number): Promise<Payment> {
    await delay(900); // simulate gateway latency
    return { id: 'pay-' + Date.now(), status: 'SUCCESS', transactionRef: 'TXN' + Math.random().toString(36).slice(2, 12).toUpperCase() };
  },
  async confirm(bookingId: string): Promise<Booking> {
    await delay(300);
    const list = readBookings();
    const b = list.find((x) => String(x.id) === String(bookingId));
    if (b) { b.status = 'CONFIRMED'; writeBookings(list); return b; }
    throw new Error('Booking not found');
  },
  async myBookings(): Promise<Booking[]> { await delay(180); return readBookings(); },
  async notifications(): Promise<AppNotification[]> {
    await delay(120);
    const confirmed = readBookings().filter((b) => b.status === 'CONFIRMED');
    return [
      ...confirmed.map((b) => ({ id: 'n-' + b.id, title: 'Booking confirmed 🎟️', message: `${b.eventTitle} · ${b.seatLabels.join(', ')} · Code ${b.bookingCode}`, createdAt: b.createdAt })),
      { id: 'n-welcome', title: 'Welcome to GETMYTIX', message: 'Weekend shows in Bangalore & Hyderabad are live. Grab your seats before they go!', createdAt: new Date().toISOString() },
    ];
  },
  async createEvent(input: NewEventInput): Promise<EventItem> {
    await delay(300);
    const ev: EventItem = { ...input, id: 'local-' + Date.now(), rating: 8.5, hue: Math.floor(Math.random() * 360), posterUrl: '' };
    localStorage.setItem(ADDED_KEY, JSON.stringify([ev, ...addedEvents()]));
    return ev;
  },
  async stats(): Promise<AdminStats> {
    await delay(200);
    const evs = allMockEvents();
    const shows = evs.flatMap((e) => mockShows(e.id));
    const totalSeats = shows.reduce((s, sh) => s + sh.categories.reduce((a, c) => a + c.totalSeats, 0), 0);
    const bookedSeats = shows.reduce((s, sh) => s + sh.categories.reduce((a, c) => a + (c.totalSeats - c.availableSeats), 0), 0)
      + readBookings().filter((b) => b.status === 'CONFIRMED').reduce((a, b) => a + b.seatLabels.length, 0);
    return {
      totalEvents: evs.length, totalShows: shows.length,
      movies: evs.filter((e) => e.type === 'MOVIE').length,
      events: evs.filter((e) => e.type === 'EVENT').length,
      concerts: evs.filter((e) => e.type === 'CONCERT').length,
      totalSeats, bookedSeats, occupancyPercent: totalSeats ? Math.round((bookedSeats / totalSeats) * 1000) / 10 : 0,
    };
  },
};
