package com.aparna.bribetrace.repository;

import com.aparna.bribetrace.entity.Report;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import java.util.List;

public interface ReportRepository extends JpaRepository<Report, Long> {
    @Query("SELECT r.sector, COUNT(r) FROM Report r GROUP BY r.sector ORDER BY COUNT(r) DESC")
    List<Object[]> countBySector();

    @Query("SELECT r.location, COUNT(r) FROM Report r GROUP BY r.location ORDER BY COUNT(r) DESC")
    List<Object[]> countByLocation();

    @Query("SELECT r.bribeType, COUNT(r) FROM Report r GROUP BY r.bribeType ORDER BY COUNT(r) DESC")
    List<Object[]> countByBribeType();

    @Query(value = "SELECT DATE_FORMAT(incident_date, '%Y-%m') AS month_label, COUNT(*) AS report_count FROM reports WHERE incident_date IS NOT NULL GROUP BY DATE_FORMAT(incident_date, '%Y-%m') ORDER BY month_label", nativeQuery = true)
    List<Object[]> countByMonth();
}
