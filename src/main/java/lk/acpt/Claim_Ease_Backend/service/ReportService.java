package lk.acpt.Claim_Ease_Backend.service;

import lk.acpt.Claim_Ease_Backend.dto.response.ReportSummaryResponse;

import java.time.LocalDate;

public interface ReportService {
    ReportSummaryResponse getSummary(LocalDate fromDate, LocalDate toDate, String district, String vehicleType);
    String exportCsv(LocalDate fromDate, LocalDate toDate, String district, String vehicleType);
}
