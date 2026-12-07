package com.aparna.bribetrace.controller;

import com.aparna.bribetrace.entity.Report;
import com.aparna.bribetrace.repository.ReportRepository;
import org.springframework.web.bind.annotation.*;
import java.util.*;

@RestController
@RequestMapping("/api/reports")
public class ReportController {
    private final ReportRepository reportRepository;

    public ReportController(ReportRepository reportRepository) {
        this.reportRepository = reportRepository;
    }

    @PostMapping
    public Report createReport(@RequestBody Report report) {
        return reportRepository.save(report);
    }

    @GetMapping("/stats")
    public Map<String, Long> getStats() {
        return Map.of("totalReports", reportRepository.count());
    }

    @GetMapping("/by-sector")
    public List<Map<String, Object>> getReportsBySector() {
        return convertToAnalysisList(reportRepository.countBySector());
    }

    @GetMapping("/by-location")
    public List<Map<String, Object>> getReportsByLocation() {
        return convertToAnalysisList(reportRepository.countByLocation());
    }

    @GetMapping("/by-type")
    public List<Map<String, Object>> getReportsByType() {
        return convertToAnalysisList(reportRepository.countByBribeType());
    }

    @GetMapping("/by-month")
    public List<Map<String, Object>> getReportsByMonth() {
        return convertToAnalysisList(reportRepository.countByMonth());
    }

    @GetMapping("/amount-summary")
    public Map<String, Object> getAmountSummary() {
        List<Report> reports = reportRepository.findAll();
        long noAmount = reports.stream().filter(r -> r.getAmount() == null).count();
        long zeroOrLess = reports.stream().filter(r -> r.getAmount() != null && r.getAmount().signum() == 0).count();
        long underFiveThousand = reports.stream().filter(r -> r.getAmount() != null && r.getAmount().signum() > 0 && r.getAmount().doubleValue() <= 5000).count();
        long fiveToTwentyFiveThousand = reports.stream().filter(r -> r.getAmount() != null && r.getAmount().doubleValue() > 5000 && r.getAmount().doubleValue() <= 25000).count();
        long aboveTwentyFiveThousand = reports.stream().filter(r -> r.getAmount() != null && r.getAmount().doubleValue() > 25000).count();

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("noAmount", noAmount);
        result.put("zeroOrLess", zeroOrLess);
        result.put("upTo5000", underFiveThousand);
        result.put("5001To25000", fiveToTwentyFiveThousand);
        result.put("above25000", aboveTwentyFiveThousand);
        return result;
    }

    private List<Map<String, Object>> convertToAnalysisList(List<Object[]> rows) {
        List<Map<String, Object>> result = new ArrayList<>();
        for (Object[] row : rows) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("label", row[0]);
            item.put("count", row[1]);
            result.add(item);
        }
        return result;
    }
}
