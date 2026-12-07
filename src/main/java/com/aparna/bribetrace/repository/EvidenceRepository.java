package com.aparna.bribetrace.repository;

import com.aparna.bribetrace.entity.Evidence;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface EvidenceRepository extends JpaRepository<Evidence, Long> {
    List<Evidence> findByReportIdOrderByUploadedAtAsc(Long reportId);
}
