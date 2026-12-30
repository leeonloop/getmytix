package com.getmytix.catalog.repository;
import com.getmytix.catalog.entity.SeatCategory;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface SeatCategoryRepository extends JpaRepository<SeatCategory, Long> {
    List<SeatCategory> findByShowId(Long showId);
}
