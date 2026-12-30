package com.getmytix.catalog;

import com.getmytix.catalog.dto.CatalogDtos.*;
import com.getmytix.catalog.entity.EventType;
import com.getmytix.catalog.service.CatalogService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.*;

/** Catalogue browsing filters + seat generation (seed data is present). */
@SpringBootTest
class CatalogServiceTest {

    @Autowired CatalogService catalog;

    @Test
    void seedDataIsPresent() {
        var all = catalog.listEvents(null, null, null, 0, 50);
        assertThat(all.totalElements()).isGreaterThanOrEqualTo(7);
    }

    @Test
    void filterByTypeReturnsOnlyMovies() {
        var movies = catalog.listEvents(EventType.MOVIE, null, null, 0, 50);
        assertThat(movies.content()).isNotEmpty()
                .allMatch(e -> e.type() == EventType.MOVIE);
    }

    @Test
    void filterByCityIsCaseInsensitive() {
        var hyd = catalog.listEvents(null, "hyderabad", null, 0, 50);
        assertThat(hyd.content()).isNotEmpty()
                .allMatch(e -> e.city().equalsIgnoreCase("Hyderabad"));
    }

    @Test
    void searchMatchesTitle() {
        var res = catalog.listEvents(null, null, "Monsoon", 0, 50);
        assertThat(res.content()).extracting(EventResponse::title).contains("Monsoon Heist");
    }

    @Test
    void creatingShowGeneratesReservedSeats() {
        var event = catalog.createEvent(new EventRequest(EventType.MOVIE, "Test Film", "desc",
                "Bangalore", "Hindi", "Drama", 120, 8.0, null), null);
        var venue = catalog.createVenue(new VenueRequest("Test Hall", "Bangalore", "Somewhere"));
        var show = catalog.createShow(new ShowRequest(event.id(), venue.id(),
                LocalDateTime.now().plusDays(2),
                List.of(new CategoryRequest("GOLD", new BigDecimal("300"), true,
                                List.of("A", "B"), 5, null),
                        new CategoryRequest("GENERAL", new BigDecimal("100"), false,
                                null, null, 500))));
        var seatMap = catalog.seatMap(show.id());
        // 2 rows x 5 = 10 individual seats; GA zone contributes none.
        assertThat(seatMap.seats()).hasSize(10);
        assertThat(seatMap.seats()).extracting(SeatResponse::label)
                .contains("A1", "A5", "B1", "B5");
        assertThat(seatMap.categories()).hasSize(2);
        assertThat(seatMap.categories().get(0).totalSeats()).isEqualTo(10);
    }

    @Test
    void adminStatsCountsSeededTypes() {
        var stats = catalog.adminStats();
        assertThat(stats.movies()).isGreaterThanOrEqualTo(3);
        assertThat(stats.concerts()).isGreaterThanOrEqualTo(2);
        assertThat(stats.totalShows()).isGreaterThanOrEqualTo(10);
    }
}
