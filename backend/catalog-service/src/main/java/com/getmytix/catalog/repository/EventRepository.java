package com.getmytix.catalog.repository;

import com.getmytix.catalog.entity.Event;
import com.getmytix.catalog.entity.EventType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface EventRepository extends JpaRepository<Event, Long> {

    /**
     * One flexible search query instead of 8 finder methods for every filter
     * combination. Each filter is optional: null means "don't filter on this".
     * LOWER(...) makes city/title matching case-insensitive for users.
     */
    @Query("""
            SELECT e FROM Event e
            WHERE (:type IS NULL OR e.type = :type)
              AND (:city IS NULL OR LOWER(e.city) = LOWER(:city))
              AND (:search IS NULL OR LOWER(e.title) LIKE LOWER(CONCAT('%', :search, '%'))
                                   OR LOWER(e.genre) LIKE LOWER(CONCAT('%', :search, '%')))
            ORDER BY e.rating DESC NULLS LAST, e.title ASC
            """)
    Page<Event> search(@Param("type") EventType type, @Param("city") String city,
                       @Param("search") String search, Pageable pageable);

    long countByType(EventType type);
    long countByOrganizerId(Long organizerId);
    List<Event> findByOrganizerId(Long organizerId);
}
