package com.aparna.bribetrace.controller;

import com.aparna.bribetrace.entity.Evidence;
import com.aparna.bribetrace.entity.Report;
import com.aparna.bribetrace.repository.EvidenceRepository;
import com.aparna.bribetrace.repository.ReportRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.nio.file.*;
import java.time.LocalDateTime;
import java.util.*;

@RestController
@RequestMapping("/api")
public class EvidenceController {

    private final EvidenceRepository evidenceRepository;
    private final ReportRepository reportRepository;
    private final Path evidenceFolder;

    private static final long MAX_FILE_SIZE = 20L * 1024L * 1024L;
    private static final Set<String> ALLOWED_EXTENSIONS =
            Set.of("jpg", "jpeg", "png", "webp", "mp3", "wav", "m4a", "mp4", "webm", "mov");

    public EvidenceController(EvidenceRepository evidenceRepository,
                              ReportRepository reportRepository,
                              @Value("${bribetrace.evidence-dir:uploads/evidence}") String evidenceDir) throws IOException {
        this.evidenceRepository = evidenceRepository;
        this.reportRepository = reportRepository;
        this.evidenceFolder = Paths.get(evidenceDir).toAbsolutePath().normalize();
        Files.createDirectories(this.evidenceFolder);
    }

    @PostMapping(value = "/reports/{reportId}/evidence", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public List<Map<String, Object>> uploadEvidence(@PathVariable Long reportId,
                                                    @RequestParam("files") List<MultipartFile> files) throws IOException {
        Report report = reportRepository.findById(reportId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Report not found"));

        if (files == null || files.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Select at least one file");
        }

        List<Map<String, Object>> uploaded = new ArrayList<>();
        for (MultipartFile file : files) {
            if (file.isEmpty()) continue;
            if (file.getSize() > MAX_FILE_SIZE) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Each file must be 20 MB or smaller");
            }

            String original = Optional.ofNullable(file.getOriginalFilename()).orElse("evidence");
            String cleanName = Paths.get(original).getFileName().toString();
            String extension = getExtension(cleanName);
            if (!ALLOWED_EXTENSIONS.contains(extension)) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unsupported evidence file type: " + cleanName);
            }

            String detectedType = detectType(extension);
            String storedName = UUID.randomUUID() + "." + extension;
            Path destination = evidenceFolder.resolve(storedName).normalize();
            if (!destination.startsWith(evidenceFolder)) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid file name");
            }
            file.transferTo(destination);

            Evidence evidence = new Evidence();
            evidence.setReport(report);
            evidence.setOriginalFileName(cleanName);
            evidence.setStoredFileName(storedName);
            evidence.setContentType(detectedType);
            evidence.setFileSize(file.getSize());
            evidence.setUploadedAt(LocalDateTime.now());
            evidenceRepository.save(evidence);

            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", evidence.getId());
            item.put("fileName", evidence.getOriginalFileName());
            item.put("contentType", evidence.getContentType());
            item.put("size", evidence.getFileSize());
            uploaded.add(item);
        }
        return uploaded;
    }

    @GetMapping("/reports/{reportId}/evidence")
    public List<Map<String, Object>> listEvidence(@PathVariable Long reportId) {
        if (!reportRepository.existsById(reportId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Report not found");
        }
        List<Map<String, Object>> result = new ArrayList<>();
        for (Evidence e : evidenceRepository.findByReportIdOrderByUploadedAtAsc(reportId)) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", e.getId());
            item.put("fileName", e.getOriginalFileName());
            item.put("contentType", e.getContentType());
            item.put("size", e.getFileSize());
            item.put("uploadedAt", e.getUploadedAt());
            item.put("downloadUrl", "/api/evidence/" + e.getId());
            result.add(item);
        }
        return result;
    }

    @GetMapping("/evidence/{evidenceId}")
    public ResponseEntity<byte[]> downloadEvidence(@PathVariable Long evidenceId) throws IOException {
        Evidence evidence = evidenceRepository.findById(evidenceId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Evidence not found"));
        Path file = evidenceFolder.resolve(evidence.getStoredFileName()).normalize();
        if (!file.startsWith(evidenceFolder) || !Files.exists(file)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Evidence file is missing");
        }
        byte[] content = Files.readAllBytes(file);
        MediaType type;
        try { type = MediaType.parseMediaType(evidence.getContentType()); }
        catch (Exception ex) { type = MediaType.APPLICATION_OCTET_STREAM; }

        return ResponseEntity.ok()
                .contentType(type)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.inline().filename(evidence.getOriginalFileName()).build().toString())
                .header("X-Content-Type-Options", "nosniff")
                .body(content);
    }

    private String getExtension(String fileName) {
        int dot = fileName.lastIndexOf('.');
        return dot < 0 ? "" : fileName.substring(dot + 1).toLowerCase(Locale.ROOT);
    }

    private String detectType(String ext) {
        if (Set.of("jpg", "jpeg").contains(ext)) return "image/jpeg";
        if (ext.equals("png")) return "image/png";
        if (ext.equals("webp")) return "image/webp";
        if (ext.equals("mp3")) return "audio/mpeg";
        if (ext.equals("wav")) return "audio/wav";
        if (ext.equals("m4a")) return "audio/mp4";
        if (ext.equals("mp4")) return "video/mp4";
        if (ext.equals("webm")) return "video/webm";
        if (ext.equals("mov")) return "video/quicktime";
        return "application/octet-stream";
    }
}
