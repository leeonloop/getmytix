package com.getmytix.catalog.dto;

import com.getmytix.catalog.entity.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/** Request/response contracts. Entities never leave the service directly. */
public final class CatalogDtos {
    private CatalogDtos() { }

    public record EventRequest(
            @NotNull EventType type,
            @NotBlank String title,
            String description,
            @NotBlank String city,
            String language, String genre,
            @Positive Integer durationMins,
            @DecimalMin("0.0") @DecimalMax("10.0") Double rating,
            String posterUrl) {
        public Event toEntity(Long organizerId) {
            return new Event(type, title, description, city, language, genre,
                    durationMins, rating, posterUrl, organizerId);
        }
    }

    public record EventResponse(Long id, EventType type, String title, String description,
                                String city, String language, String genre, Integer durationMins,
                                Double rating, String posterUrl, Long organizerId) {
        public static EventResponse from(Event e) {
            return new EventResponse(e.getId(), e.getType(), e.getTitle(), e.getDescription(),
                    e.getCity(), e.getLanguage(), e.getGenre(), e.getDurationMins(),
                    e.getRating(), e.getPosterUrl(), e.getOrganizerId());
        }
    }

    public record VenueRequest(@NotBlank String name, @NotBlank String city, String address) { }

    public record VenueResponse(Long id, String name, String city, String address) {
        public static VenueResponse from(Venue v) {
            return new VenueResponse(v.getId(), v.getName(), v.getCity(), v.getAddress());
        }
    }

    /**
     * One pricing tier in a create-show request.
     * Reserved seating: give rows + seatsPerRow, seats are auto-generated
     * (rows ["A","B","C"] x 10 = A1..C10) and totalSeats is derived.
     * General admission: give totalSeats, no individual seats are created.
     */
    public record CategoryRequest(
            @NotBlank String name,
            @NotNull @DecimalMin("0.0") BigDecimal price,
            boolean reservedSeating,
            List<String> rows,
            Integer seatsPerRow,
            Integer totalSeats) { }

    public record ShowRequest(
            @NotNull Long eventId,
            @NotNull Long venueId,
            @NotNull @Future LocalDateTime startTime,
            @NotEmpty @Valid List<CategoryRequest> categories) { }

    public record CategoryResponse(Long id, String name, BigDecimal price,
                                   int totalSeats, boolean reservedSeating) {
        public static CategoryResponse from(SeatCategory c) {
            return new CategoryResponse(c.getId(), c.getName(), c.getPrice(),
                    c.getTotalSeats(), c.isReservedSeating());
        }
    }

    public record ShowResponse(Long id, Long eventId, String eventTitle, EventType eventType,
                               Long venueId, String venueName, String city,
                               LocalDateTime startTime, List<CategoryResponse> categories) { }

    public record SeatResponse(Long id, String label, String rowLabel, int seatNumber,
                               Long categoryId, String categoryName, BigDecimal price,
                               String status) {
        public static SeatResponse from(Seat s) {
            return new SeatResponse(s.getId(), s.label(), s.getRowLabel(), s.getSeatNumber(),
                    s.getCategory().getId(), s.getCategory().getName(),
                    s.getCategory().getPrice(), s.getStatus().name());
        }
    }

    /** Seat map for a show: categories + individual seats (empty for pure GA shows). */
    public record SeatMapResponse(Long showId, List<CategoryResponse> categories,
                                  List<SeatResponse> seats) { }

    public record AdminStats(long movies, long events, long concerts, long totalShows,
                             long totalVenues, long totalSeats, double occupancyPercent) { }

    public record OrganizerStats(long myEvents, long myShows) { }
}
