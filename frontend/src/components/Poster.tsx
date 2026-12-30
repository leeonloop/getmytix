import type { EventItem } from '../types';

/**
 * Poster art generated with pure CSS/SVG gradients (no external images, so the
 * catalogue renders instantly and offline). Each event carries a hue; when the
 * backend supplies a real posterUrl we use it instead.
 */
export default function Poster({ event, tall = false }: { event: EventItem; tall?: boolean }) {
  const hue = event.hue ?? (String(event.title).split('').reduce((a, c) => a + c.charCodeAt(0), 0) % 360);
  if (event.posterUrl) {
    return <img src={event.posterUrl} alt={`${event.title} poster`} className={`w-full object-cover ${tall ? 'h-full min-h-[320px]' : 'aspect-[2/3]'}`} loading="lazy" />;
  }
  const initials = event.title.split(' ').filter(Boolean).slice(0, 2).map((w) => w[0]).join('');
  return (
    <div
      role="img" aria-label={`${event.title} poster artwork`}
      className={`relative w-full overflow-hidden ${tall ? 'h-full min-h-[320px]' : 'aspect-[2/3]'}`}
      style={{ background: `linear-gradient(155deg, hsl(${hue} 85% 42%) 0%, hsl(${(hue + 45) % 360} 80% 26%) 55%, hsl(${(hue + 90) % 360} 70% 14%) 100%)` }}
    >
      {/* Decorative SVG: orbit rings + ticket perforation dots */}
      <svg className="absolute inset-0 h-full w-full opacity-40" viewBox="0 0 200 300" preserveAspectRatio="xMidYMid slice" aria-hidden>
        <circle cx="165" cy="45" r="70" fill="none" stroke="white" strokeOpacity=".35" strokeWidth="1.5" />
        <circle cx="165" cy="45" r="45" fill="white" fillOpacity=".12" />
        <circle cx="25" cy="255" r="55" fill="none" stroke="white" strokeOpacity=".25" strokeWidth="1.5" />
        <path d="M0 210 Q 60 170 110 205 T 220 190" fill="none" stroke="white" strokeOpacity=".35" strokeWidth="2" />
        {Array.from({ length: 9 }).map((_, i) => <circle key={i} cx={18 + i * 21} cy="282" r="2.4" fill="white" fillOpacity=".5" />)}
      </svg>
      <div className="absolute inset-0 flex flex-col justify-between p-4">
        <span className="self-start rounded-full bg-black/35 px-2.5 py-1 text-[11px] font-bold uppercase tracking-widest text-white/90 backdrop-blur">
          {event.type}
        </span>
        <div>
          <div className="font-display text-5xl font-extrabold text-white/25">{initials}</div>
          <div className="mt-1 font-display text-lg font-bold leading-tight text-white drop-shadow">{event.title}</div>
          <div className="text-xs font-medium uppercase tracking-wider text-white/75">{event.genre}</div>
        </div>
      </div>
    </div>
  );
}
