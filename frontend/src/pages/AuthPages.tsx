import { useState } from 'react';
import { Link, useLocation, useNavigate } from 'react-router-dom';
import { motion } from 'framer-motion';
import { Loader2, ShieldCheck, Ticket } from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import type { Role } from '../types';

/** Demo accounts seeded in the backend (and mirrored by the mock fallback). */
const DEMO: Array<{ label: string; email: string; password: string; role: Role }> = [
  { label: 'Admin', email: 'admin@getmytix.in', password: 'Admin@123', role: 'ADMIN' },
  { label: 'Organizer', email: 'organizer@getmytix.in', password: 'Organizer@123', role: 'ORGANIZER' },
  { label: 'User', email: 'user@getmytix.in', password: 'User@123', role: 'USER' },
];

function homeFor(role: Role, from?: string) {
  if (from && from !== '/login' && from !== '/register') return from;
  return role === 'ADMIN' ? '/admin' : role === 'ORGANIZER' ? '/organizer' : '/';
}

function Shell({ title, subtitle, children }: { title: string; subtitle: string; children: React.ReactNode }) {
  return (
    <main className="mx-auto flex max-w-md flex-col px-4 pb-20 pt-12 sm:px-6">
      <motion.div initial={{ opacity: 0, y: 20 }} animate={{ opacity: 1, y: 0 }} className="rounded-[2rem] glass p-7 shadow-card sm:p-9">
        <span className="grid h-12 w-12 place-items-center rounded-2xl bg-gradient-to-br from-brand-600 to-accent-500 shadow-glow">
          <Ticket className="text-white" size={22} aria-hidden />
        </span>
        <h1 className="mt-5 font-display text-3xl font-extrabold text-white">{title}</h1>
        <p className="mt-1.5 text-sm text-zinc-400">{subtitle}</p>
        {children}
      </motion.div>
      <p className="mt-5 flex items-center justify-center gap-1.5 text-xs text-zinc-500">
        <ShieldCheck size={13} aria-hidden /> JWT-secured session · your data stays yours
      </p>
    </main>
  );
}

export function Login() {
  const { login } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();
  const from = (location.state as { from?: string } | null)?.from;
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);

  const doLogin = async (e: string, p: string) => {
    setError(''); setBusy(true);
    try {
      const user = await login(e, p);
      navigate(homeFor(user.role, from), { replace: true });
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Login failed. Please try again.');
    } finally { setBusy(false); }
  };

  return (
    <Shell title="Welcome back" subtitle="Sign in to book seats and see your tickets.">
      <form className="mt-7 space-y-4" onSubmit={(e) => { e.preventDefault(); doLogin(email, password); }}>
        <div>
          <label htmlFor="email" className="label">Email</label>
          <input id="email" type="email" required autoComplete="email" placeholder="you@example.com" className="input"
            value={email} onChange={(e) => setEmail(e.target.value)} />
        </div>
        <div>
          <label htmlFor="password" className="label">Password</label>
          <input id="password" type="password" required autoComplete="current-password" placeholder="••••••••" className="input"
            value={password} onChange={(e) => setPassword(e.target.value)} />
        </div>
        {error && <p role="alert" className="rounded-2xl border border-brand-500/30 bg-brand-600/10 px-4 py-3 text-sm text-brand-200">{error}</p>}
        <button type="submit" disabled={busy} className="btn-primary w-full !py-3.5">
          {busy ? <><Loader2 size={17} className="animate-spin" aria-hidden /> Signing in…</> : 'Sign in'}
        </button>
      </form>

      {/* One-tap demo accounts for reviewers / portfolio demos */}
      <div className="mt-7 border-t border-dashed border-white/15 pt-5">
        <p className="text-center text-xs font-semibold uppercase tracking-widest text-zinc-500">Try a demo account</p>
        <div className="mt-3 grid grid-cols-3 gap-2">
          {DEMO.map((d) => (
            <button key={d.role} disabled={busy}
              onClick={() => { setEmail(d.email); setPassword(d.password); doLogin(d.email, d.password); }}
              className="rounded-xl border border-white/10 bg-white/5 px-2 py-2.5 text-sm font-semibold text-zinc-100 transition hover:border-brand-500/50 hover:bg-brand-600/10 disabled:opacity-50">
              {d.label}
            </button>
          ))}
        </div>
        <p className="mt-3 text-center text-xs text-zinc-500">admin@getmytix.in / Admin@123 · organizer@ / Organizer@123 · user@ / User@123</p>
      </div>

      <p className="mt-6 text-center text-sm text-zinc-400">New to GETMYTIX? <Link to="/register" className="font-semibold text-brand-400 hover:text-brand-300">Create an account</Link></p>
    </Shell>
  );
}

export function Register() {
  const { register } = useAuth();
  const navigate = useNavigate();
  const [form, setForm] = useState({ name: '', email: '', password: '', confirm: '' });
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);

  const submit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (form.name.trim().length < 2) return setError('Please enter your name.');
    if (form.password.length < 8) return setError('Password must be at least 8 characters.');
    if (form.password !== form.confirm) return setError('Passwords do not match.');
    setError(''); setBusy(true);
    try {
      await register(form.name.trim(), form.email, form.password);
      navigate('/', { replace: true });
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Registration failed. Please try again.');
    } finally { setBusy(false); }
  };

  const field = (key: keyof typeof form) => ({
    value: form[key],
    onChange: (e: React.ChangeEvent<HTMLInputElement>) => setForm({ ...form, [key]: e.target.value }),
  });

  return (
    <Shell title="Create your account" subtitle="Two minutes to your first QR ticket.">
      <form className="mt-7 space-y-4" onSubmit={submit}>
        <div><label htmlFor="name" className="label">Full name</label>
          <input id="name" required autoComplete="name" placeholder="Leelam Yadu" className="input" {...field('name')} /></div>
        <div><label htmlFor="reg-email" className="label">Email</label>
          <input id="reg-email" type="email" required autoComplete="email" placeholder="you@example.com" className="input" {...field('email')} /></div>
        <div><label htmlFor="reg-password" className="label">Password</label>
          <input id="reg-password" type="password" required autoComplete="new-password" placeholder="At least 8 characters" className="input" {...field('password')} /></div>
        <div><label htmlFor="confirm" className="label">Confirm password</label>
          <input id="confirm" type="password" required autoComplete="new-password" placeholder="Repeat your password" className="input" {...field('confirm')} /></div>
        {error && <p role="alert" className="rounded-2xl border border-brand-500/30 bg-brand-600/10 px-4 py-3 text-sm text-brand-200">{error}</p>}
        <button type="submit" disabled={busy} className="btn-primary w-full !py-3.5">
          {busy ? <><Loader2 size={17} className="animate-spin" aria-hidden /> Creating account…</> : 'Create account'}
        </button>
      </form>
      <p className="mt-6 text-center text-sm text-zinc-400">Already have an account? <Link to="/login" className="font-semibold text-brand-400 hover:text-brand-300">Sign in</Link></p>
    </Shell>
  );
}
