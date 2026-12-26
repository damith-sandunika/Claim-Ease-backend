package lk.acpt.Claim_Ease_Backend.mapper;

import lk.acpt.Claim_Ease_Backend.dto.response.AssessorReportResponse;
import lk.acpt.Claim_Ease_Backend.dto.response.ClaimDocumentResponse;
import lk.acpt.Claim_Ease_Backend.dto.response.ClaimSummaryResponse;
import lk.acpt.Claim_Ease_Backend.entity.AssessorReport;
import lk.acpt.Claim_Ease_Backend.entity.Claim;
import lk.acpt.Claim_Ease_Backend.entity.ClaimDocument;
import org.springframework.stereotype.Component;

@Component
public class ClaimMapper {

    public ClaimSummaryResponse toSummary(Claim c) {
        if (c == null) return null;
        return ClaimSummaryResponse.builder()
                .id(c.getId())
                .claimNumber(c.getClaimNumber())
                .policyId(c.getPolicy().getId())
                .policyNumber(c.getPolicy().getPolicyNumber())
                .vehicleRegNo(c.getPolicy().getVehicleRegNo())
                .vehicleType(c.getPolicy().getVehicleType())
                .vehicleImageUrl(extractFirstPhoto(c.getPolicy().getVehiclePhotoUrls()))
                .coverType(c.getPolicy().getCoverType())
                .coverAmount(c.getPolicy().getCoverAmount())
                .policyholderId(c.getPolicyholder().getId())
                .policyholderName(c.getPolicyholder().getFullName())
                .accidentDate(c.getAccidentDate())
                .district(c.getDistrict())
                .locationAddress(c.getLocationAddress())
                .status(c.getStatus())
                .policyCheckPassed(c.getPolicyCheckPassed())
                .assignedAssessorId(c.getAssignedAssessor() != null ? c.getAssignedAssessor().getId() : null)
                .assignedAssessorName(c.getAssignedAssessor() != null ? c.getAssignedAssessor().getUser().getFullName() : null)
                .recommendedAmount(c.getRecommendedAmount())
                .approvedAmount(c.getApprovedAmount())
                .isSuspicious(c.getIsSuspicious())
                .suspiciousStatus(c.getSuspiciousStatus())
                .createdAt(c.getCreatedAt())
                .settledAt(c.getSettledAt())
                .build();
    }

    public ClaimDocumentResponse toDocumentResponse(ClaimDocument d) {
        if (d == null) return null;
        return ClaimDocumentResponse.builder()
                .id(d.getId())
                .claimId(d.getClaim().getId())
                .uploadedById(d.getUploadedBy().getId())
                .uploadedByName(d.getUploadedBy().getFullName())
                .documentCategory(d.getDocumentCategory())
                .fileUrl(d.getFileUrl())
                .fileName(d.getFileName())
                .contentType(d.getContentType())
                .uploadedAt(d.getUploadedAt())
                .build();
    }

    public AssessorReportResponse toReportResponse(AssessorReport r) {
        if (r == null) return null;
        return AssessorReportResponse.builder()
                .id(r.getId())
                .claimId(r.getClaim().getId())
                .assessorId(r.getAssessor().getId())
                .assessorName(r.getAssessor().getUser().getFullName())
                .siteVisitTime(r.getSiteVisitTime())
                .damageSeverity(r.getDamageSeverity())
                .damageDescription(r.getDamageDescription())
                .estimatedRepairCost(r.getEstimatedRepairCost())
                .recommendation(r.getRecommendation())
                .notes(r.getNotes())
                .accidentType(r.getAccidentType())
                .weatherCondition(r.getWeatherCondition())
                .odometerKm(r.getOdometerKm())
                .vehicleDrivable(r.getVehicleDrivable())
                .driverName(r.getDriverName())
                .driverLicenseNo(r.getDriverLicenseNo())
                .driverLicenseStatus(r.getDriverLicenseStatus())
                .driverPhone(r.getDriverPhone())
                .docsVerified(r.getDocsVerified())
                .alcoholSuspected(r.getAlcoholSuspected())
                .policeStation(r.getPoliceStation())
                .policeReportNo(r.getPoliceReportNo())
                .injuriesReported(r.getInjuriesReported())
                .injuryDetails(r.getInjuryDetails())
                .thirdPartyInvolved(r.getThirdPartyInvolved())
                .thirdPartyDetails(r.getThirdPartyDetails())
                .damagedParts(r.getDamagedParts())
                .submittedAt(r.getSubmittedAt())
                .build();
    }

    private String extractFirstPhoto(String raw) {
        if (raw == null || raw.isBlank()) return null;
        for (String line : raw.split("\\r?\\n")) {
            String t = line.trim();
            if (t.isBlank()) continue;
            return t.contains("|") ? t.substring(t.indexOf('|') + 1).trim() : t;
        }
        return null;
    }
}
