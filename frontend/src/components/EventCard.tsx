import { Link } from 'react-router-dom';
import { motion } from 'framer-motion';
import { MapPin, Star } from 'lucide-react';
import type { EventItem } from '../types';
import Poster from './Poster';

/** Catalogue card: poster, rating badge, genre/language, venue. Whole card is the link. */
export default function EventCard({ event, index = 0 }: { event: EventItem; index?: number }) {
  return (
    <motion.div
      initial={{ opacity: 0, y: 24 }} whileInView={{ opacity: 1, y: 0 }}
      viewport={{ once: true, margin: '-40px' }} transition={{ duration: 0.45, delay: (index % 8) * 0.05 }}
    >
      <Link
        to={`/events/${event.id}`}
        className="group block overflow-hidden rounded-3xl glass shadow-card transition duration-300 hover:-translate-y-1.5 hover:border-brand-500/40"
        aria-label={`View shows for ${event.title}`}
      >
        <div className="relative overflow-hidden">
          <div className="transition duration-500 group-hover:scale-[1.05]"><Poster event={event} /></div>
          <span className="absolute right-3 top-3 inline-flex items-center gap-1 rounded-full bg-black/60 px-2 py-1 text-xs font-bold text-accent-300 backdrop-blur">
            <Star size={12} fill="currentColor" aria-hidden /> {event.rating.toFixed(1)}
          </span>
        </div>
        <div className="space-y-1.5 p-4">
          <h3 className="truncate font-display text-base font-bold text-white">{event.title}</h3>
          <p className="truncate text-sm text-zinc-400">{event.genre} · {event.language}</p>
          <p className="flex items-center gap-1 truncate text-xs text-zinc-500">
            <MapPin size={12} aria-hidden /> {event.venueName}, {event.city}
          </p>
          <span className="inline-block pt-1 text-sm font-semibold text-brand-400 group-hover:text-brand-300">Book tickets →</span>
        </div>
      </Link>
    </motion.div>
  );
}
