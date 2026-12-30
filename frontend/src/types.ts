/**
 * Shared domain types — these mirror the GETMYTIX gateway API contract exactly,
 * so the same shapes are returned by the real backend and by the mock fallback.
 */
export type Role = 'USER' | 'ADMIN' | 'ORGANIZER';
export type EventType = 'MOVIE' | 'EVENT' | 'CONCERT';
export type SeatStatus = 'AVAILABLE' | 'LOCKED' | 'BOOKED';

export interface User { id: number | string; name: string; email: string; role: Role }
export interface AuthResponse { token: string; user: User }

export interface EventItem {
  id: number | string;
  title: string;
  type: EventType;
  description: string;
  city: string;
  venueName: string;
  posterUrl?: string;
  language: string;
  genre: string;
  durationMins: number;
  rating: number;
  /** Client-only hue used to generate CSS/SVG poster art when no poster image exists. */
  hue?: number;
}

export interface SeatCategory {
  id: number | string;
  name: string;
  price: number;
  totalSeats: number;
  availableSeats: number;
  reservedSeating: boolean;
}

export interface Show {
  id: number | string;
  eventId: number | string;
  venueName: string;
  city: string;
  startTime: string; // ISO string
  categories: SeatCategory[];
}

export interface Seat {
  id: number | string;
  categoryId: number | string;
  categoryName: string;
  rowLabel: string;
  seatNumber: number;
  label: string; // e.g. "F12"
  status: SeatStatus;
  price: number;
}

export interface Booking {
  id: number | string;
  bookingCode: string;
  status: string; // LOCKED | CONFIRMED | CANCELLED | EXPIRED …
  totalAmount: number;
  expiresAt?: string;
  seatLabels: string[];
  eventTitle: string;
  showTime: string;
  showId?: number | string;
  venueName?: string;
  city?: string;
  createdAt?: string;
}

export interface Payment { id: number | string; status: string; transactionRef: string }

export interface AppNotification {
  id: number | string;
  title: string;
  message: string;
  createdAt?: string;
  read?: boolean;
}

export interface AdminStats {
  totalEvents: number;
  totalShows: number;
  movies: number;
  events: number;
  concerts: number;
  totalSeats: number;
  bookedSeats: number;
  occupancyPercent: number;
}

export interface NewEventInput {
  title: string; type: EventType; city: string; venueName: string;
  description: string; genre: string; language: string; durationMins: number;
}
