package com.getmytix.catalog.repository;
import com.getmytix.catalog.entity.Show;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface ShowRepository extends JpaRepository<Show, Long> {
    List<Show> findByEventIdOrderByStartTimeAsc(Long eventId);
    long countByEventOrganizerId(Long organizerId);
}
