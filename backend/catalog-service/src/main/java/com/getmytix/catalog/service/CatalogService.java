package com.getmytix.catalog.service;

import com.getmytix.catalog.dto.CatalogDtos.*;
import com.getmytix.catalog.entity.*;
import com.getmytix.catalog.repository.*;
import com.getmytix.common.BusinessException;
import com.getmytix.common.NotFoundException;
import com.getmytix.common.PageResponse;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

/**
 * Catalogue business logic: browsing, show creation with seat generation, stats.
 * Read methods are readOnly transactions (Hibernate skips dirty-checking, and the
 * intent is clear); writes run in a real transaction so a show + its categories +
 * its seats are created atomically - never a half-built seat map.
 */
@Service
public class CatalogService {

    private final EventRepository events;
    private final VenueRepository venues;
    private final ShowRepository shows;
    private final SeatCategoryRepository categories;
    private final SeatRepository seats;

    public CatalogService(EventRepository events, VenueRepository venues, ShowRepository shows,
                          SeatCategoryRepository categories, SeatRepository seats) {
        this.events = events; this.venues = venues; this.shows = shows;
        this.categories = categories; this.seats = seats;
    }

    // ---------- public browsing ----------

    @Transactional(readOnly = true)
    public PageResponse<EventResponse> listEvents(EventType type, String city, String search,
                                                  int page, int size) {
        // Cap page size: an unbounded size=1000000 is a trivial DoS on a public API.
        int safeSize = Math.min(Math.max(size, 1), 50);
        var result = events.search(type, blankToNull(city), blankToNull(search),
                PageRequest.of(Math.max(page, 0), safeSize));
        return PageResponse.of(result.map(EventResponse::from));
    }

    @Transactional(readOnly = true)
    public EventResponse getEvent(Long id) {
        return EventResponse.from(findEvent(id));
    }

    @Transactional(readOnly = true)
    public List<VenueResponse> listVenues() {
        return venues.findAll().stream().map(VenueResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public List<ShowResponse> showsForEvent(Long eventId) {
        findEvent(eventId); // 404 early instead of an empty list for a bogus id
        return shows.findByEventIdOrderByStartTimeAsc(eventId).stream()
                .map(this::toShowResponse).toList();
    }

    @Transactional(readOnly = true)
    public ShowResponse getShow(Long showId) {
        return toShowResponse(findShow(showId));
    }

    @Transactional(readOnly = true)
    public SeatMapResponse seatMap(Long showId) {
        findShow(showId);
        var cats = categories.findByShowId(showId).stream().map(CategoryResponse::from).toList();
        var seatList = seats.findByShowIdOrderByRowLabelAscSeatNumberAsc(showId).stream()
                .map(SeatResponse::from).toList();
        return new SeatMapResponse(showId, cats, seatList);
    }

    // ---------- admin / organizer writes ----------

    @Transactional
    public EventResponse createEvent(EventRequest req, Long organizerId) {
        return EventResponse.from(events.save(req.toEntity(organizerId)));
    }

    @Transactional
    public VenueResponse createVenue(VenueRequest req) {
        return VenueResponse.from(venues.save(new Venue(req.name(), req.city(), req.address())));
    }

    /**
     * Creates a show and, for reserved categories, generates every seat.
     * WHY generate at creation: seat rows are the inventory booking locks against;
     * generating lazily at checkout would race under concurrent buyers.
     */
    @Transactional
    public ShowResponse createShow(ShowRequest req) {
        Event event = findEvent(req.eventId());
        Venue venue = venues.findById(req.venueId())
                .orElseThrow(() -> new NotFoundException("Venue not found: " + req.venueId()));
        Show show = shows.save(new Show(event, venue, req.startTime()));

        for (CategoryRequest cat : req.categories()) {
            if (cat.reservedSeating()) {
                if (cat.rows() == null || cat.rows().isEmpty()
                        || cat.seatsPerRow() == null || cat.seatsPerRow() < 1) {
                    throw BusinessException.badRequest(
                            "Reserved category '" + cat.name() + "' needs rows and seatsPerRow");
                }
                int total = cat.rows().size() * cat.seatsPerRow();
                SeatCategory category = categories.save(
                        new SeatCategory(show, cat.name(), cat.price(), total, true));
                List<Seat> generated = new ArrayList<>(total);
                for (String row : cat.rows()) {
                    for (int n = 1; n <= cat.seatsPerRow(); n++) {
                        generated.add(new Seat(show, category, row, n));
                    }
                }
                seats.saveAll(generated);
            } else {
                if (cat.totalSeats() == null || cat.totalSeats() < 1) {
                    throw BusinessException.badRequest(
                            "General-admission category '" + cat.name() + "' needs totalSeats");
                }
                categories.save(new SeatCategory(show, cat.name(), cat.price(),
                        cat.totalSeats(), false));
            }
        }
        return toShowResponse(show);
    }

    @Transactional(readOnly = true)
    public AdminStats adminStats() {
        long totalSeats = seats.count();
        // Occupancy is approximate here by design: true booked counts live in
        // booking-service. Catalog reports inventory size; a production version
        // would consume booking events to maintain a booked-seat projection.
        return new AdminStats(
                events.countByType(EventType.MOVIE),
                events.countByType(EventType.EVENT),
                events.countByType(EventType.CONCERT),
                shows.count(), venues.count(), totalSeats, 0.0);
    }

    @Transactional(readOnly = true)
    public OrganizerStats organizerStats(Long organizerId) {
        return new OrganizerStats(events.countByOrganizerId(organizerId),
                shows.countByEventOrganizerId(organizerId));
    }

    // ---------- helpers ----------

    private Event findEvent(Long id) {
        return events.findById(id)
                .orElseThrow(() -> new NotFoundException("Event not found: " + id));
    }

    private Show findShow(Long id) {
        return shows.findById(id)
                .orElseThrow(() -> new NotFoundException("Show not found: " + id));
    }

    private ShowResponse toShowResponse(Show show) {
        var cats = categories.findByShowId(show.getId()).stream()
                .map(CategoryResponse::from).toList();
        return new ShowResponse(show.getId(), show.getEvent().getId(), show.getEvent().getTitle(),
                show.getEvent().getType(), show.getVenue().getId(), show.getVenue().getName(),
                show.getVenue().getCity(), show.getStartTime(), cats);
    }

    private String blankToNull(String s) {
        return (s == null || s.isBlank()) ? null : s.trim();
    }
}
