import { lazy, Suspense } from 'react';
import { Link, Route, Routes } from 'react-router-dom';
import { Ticket } from 'lucide-react';
import Header from './components/Header';
import ProtectedRoute from './components/ProtectedRoute';
import Home from './pages/Home';
import EventDetail from './pages/EventDetail';
import SeatSelection from './pages/SeatSelection';
import Checkout from './pages/Checkout';
import MyTickets from './pages/MyTickets';
import { Login, Register } from './pages/AuthPages';
// Dashboards (and Recharts) load on demand so shoppers don't download chart code.
const AdminDashboard = lazy(() => import('./pages/Dashboards').then((m) => ({ default: m.AdminDashboard })));
const OrganizerDashboard = lazy(() => import('./pages/Dashboards').then((m) => ({ default: m.OrganizerDashboard })));

function NotFound() {
  return (
    <main className="mx-auto max-w-3xl px-4 py-24 text-center">
      <p className="font-display text-7xl font-extrabold text-brand-500">404</p>
      <h1 className="mt-3 font-display text-2xl font-bold text-white">This seat doesn’t exist</h1>
      <p className="mt-2 text-zinc-400">The page you’re looking for has left the theatre.</p>
      <Link to="/" className="btn-primary mt-6">Back to shows</Link>
    </main>
  );
}

function Footer() {
  return (
    <footer className="border-t border-white/10 bg-ink-950/60">
      <div className="mx-auto grid max-w-7xl gap-8 px-4 py-12 sm:px-6 md:grid-cols-[1.4fr_1fr_1fr]">
        <div>
          <p className="flex items-center gap-2 font-display text-lg font-extrabold text-white">
            <span className="grid h-8 w-8 place-items-center rounded-lg bg-gradient-to-br from-brand-600 to-accent-500"><Ticket size={16} aria-hidden /></span>
            <span>GET<span className="text-brand-500">MY</span>TIX</span>
          </p>
          <p className="mt-3 max-w-sm text-sm leading-relaxed text-zinc-500">
            Movies, events and concerts in Bangalore &amp; Hyderabad — exact seats, instant QR tickets, zero queues.
          </p>
        </div>
        <nav aria-label="Explore">
          <h2 className="text-sm font-bold uppercase tracking-widest text-zinc-400">Explore</h2>
          <ul className="mt-3 space-y-2 text-sm text-zinc-400">
            <li><Link className="hover:text-white" to="/?type=MOVIE">Movies</Link></li>
            <li><Link className="hover:text-white" to="/?type=EVENT">Events</Link></li>
            <li><Link className="hover:text-white" to="/?type=CONCERT">Concerts</Link></li>
            <li><Link className="hover:text-white" to="/my-tickets">My Tickets</Link></li>
          </ul>
        </nav>
        <div>
          <h2 className="text-sm font-bold uppercase tracking-widest text-zinc-400">Good to know</h2>
          <ul className="mt-3 space-y-2 text-sm text-zinc-400">
            <li>Free cancellation up to 4 hrs before</li>
            <li>Seats held for 5 minutes at checkout</li>
            <li>M-Ticket QR entry, no printouts</li>
          </ul>
        </div>
      </div>
      <div className="border-t border-white/5 py-5 text-center text-xs text-zinc-600">
        © {new Date().getFullYear()} GETMYTIX · Built by Leelam Yadu · Bangalore, India
      </div>
    </footer>
  );
}

/** Route map. Role guards: dashboards are ADMIN / ORGANIZER only; booking pages need sign-in. */
export default function App() {
  return (
    <div className="flex min-h-screen flex-col">
      <Header />
      <div className="flex-1">
        <Routes>
          <Route path="/" element={<Home />} />
          <Route path="/events/:id" element={<EventDetail />} />
          <Route path="/shows/:showId/seats" element={<SeatSelection />} />
          <Route path="/checkout" element={<ProtectedRoute><Checkout /></ProtectedRoute>} />
          <Route path="/my-tickets" element={<ProtectedRoute><MyTickets /></ProtectedRoute>} />
          <Route path="/login" element={<Login />} />
          <Route path="/register" element={<Register />} />
          <Route path="/admin" element={<ProtectedRoute roles={['ADMIN']}><Suspense fallback={<main className="mx-auto max-w-7xl px-4 py-10"><div className="skeleton h-72" /></main>}><AdminDashboard /></Suspense></ProtectedRoute>} />
          <Route path="/organizer" element={<ProtectedRoute roles={['ORGANIZER', 'ADMIN']}><Suspense fallback={<main className="mx-auto max-w-7xl px-4 py-10"><div className="skeleton h-72" /></main>}><OrganizerDashboard /></Suspense></ProtectedRoute>} />
          <Route path="*" element={<NotFound />} />
        </Routes>
      </div>
      <Footer />
    </div>
  );
}
