package lk.acpt.Claim_Ease_Backend.service.impl;

import lk.acpt.Claim_Ease_Backend.dto.request.AssessorReportRequest;
import lk.acpt.Claim_Ease_Backend.dto.request.AssignAssessorRequest;
import lk.acpt.Claim_Ease_Backend.dto.request.CreateClaimRequest;
import lk.acpt.Claim_Ease_Backend.dto.request.UpdateClaimStatusRequest;
import lk.acpt.Claim_Ease_Backend.dto.response.AssessorReportResponse;
import lk.acpt.Claim_Ease_Backend.dto.response.AssessorResponse;
import lk.acpt.Claim_Ease_Backend.dto.response.ClaimDetailResponse;
import lk.acpt.Claim_Ease_Backend.dto.response.ClaimDocumentResponse;
import lk.acpt.Claim_Ease_Backend.dto.response.ClaimSummaryResponse;
import lk.acpt.Claim_Ease_Backend.entity.*;
import lk.acpt.Claim_Ease_Backend.entity.enums.*;
import lk.acpt.Claim_Ease_Backend.exception.BadRequestException;
import lk.acpt.Claim_Ease_Backend.exception.BusinessRuleException;
import lk.acpt.Claim_Ease_Backend.exception.ForbiddenException;
import lk.acpt.Claim_Ease_Backend.exception.ResourceNotFoundException;
import lk.acpt.Claim_Ease_Backend.mapper.*;
import lk.acpt.Claim_Ease_Backend.repository.*;
import lk.acpt.Claim_Ease_Backend.service.*;
import lk.acpt.Claim_Ease_Backend.util.ClaimStateMachine;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class ClaimServiceImpl implements ClaimService {

    private final ClaimRepository claimRepository;
    private final PolicyRepository policyRepository;
    private final UserRepository userRepository;
    private final AssessorRepository assessorRepository;
    private final GarageRepository garageRepository;
    private final ClaimDocumentRepository documentRepository;
    private final AssessorReportRepository assessorReportRepository;
    private final GarageEstimateRepository estimateRepository;
    private final FinalBillRepository finalBillRepository;
    private final ClaimApprovalRepository approvalRepository;
    private final PaymentRepository paymentRepository;

    private final AssessorService assessorService;
    private final CloudinaryService cloudinaryService;
    private final AuditLogService auditLogService;
    private final NotificationService notificationService;
    private final SystemSettingService settingService;
    private final SequenceGeneratorService sequenceGeneratorService;

    private final ClaimMapper claimMapper;
    private final PolicyMapper policyMapper;
    private final UserMapper userMapper;
    private final AssessorMapper assessorMapper;
    private final EstimateMapper estimateMapper;
    private final ApprovalMapper approvalMapper;
    private final PaymentMapper paymentMapper;

    @Override
    @Transactional
    public ClaimDetailResponse createClaim(CreateClaimRequest request, Long policyholderId) {
        User policyholder = userRepository.findById(policyholderId)
                .orElseThrow(() -> new ResourceNotFoundException("Policyholder not found"));
        Policy policy = policyRepository.findById(request.getPolicyId())
                .orElseThrow(() -> new ResourceNotFoundException("Policy not found"));

        if (policy.getPolicyholder() == null || !policy.getPolicyholder().getId().equals(policyholderId)) {
            throw new ForbiddenException("You can only file claims for policies linked to your account");
        }

        // Automated policy validity check
        LocalDate accidentDay = request.getAccidentDate().toLocalDate();
        List<String> checkNotes = new ArrayList<>();
        boolean valid = true;

        if (policy.getStatus() != PolicyStatus.ACTIVE) {
            valid = false;
            checkNotes.add("Policy status is " + policy.getStatus() + " (must be ACTIVE).");
        }
        if (accidentDay.isBefore(policy.getStartDate()) || accidentDay.isAfter(policy.getEndDate())) {
            valid = false;
            checkNotes.add("Accident date (" + accidentDay + ") is outside policy validity ("
                    + policy.getStartDate() + " to " + policy.getEndDate() + ").");
        }
        checkNotes.add("Cover Type: " + policy.getCoverType()
                + " | Max Cover: Rs. " + policy.getCoverAmount()
                + " | Excess: Rs. " + policy.getExcessAmount());

        // Nearest available assessor assignment (GPS Haversine -> District fallback)
        Optional<Assessor> nearestAssessor = assessorService.findNearestAvailableAssessor(
                request.getAccidentLat(), request.getAccidentLng(), request.getDistrict()
        );

        String nextClaimNumber = sequenceGeneratorService.nextCode("CLM-", () -> claimRepository.count());

        Claim claim = Claim.builder()
                .claimNumber(nextClaimNumber)
                .policy(policy)
                .policyholder(policyholder)
                .accidentDate(request.getAccidentDate())
                .accidentLat(request.getAccidentLat())
                .accidentLng(request.getAccidentLng())
                .district(request.getDistrict().trim())
                .locationAddress(request.getLocationAddress().trim())
                .description(request.getDescription().trim())
                .policeReportNo(request.getPoliceReportNo())
                .policeStation(request.getPoliceStation())
                .accidentType(request.getAccidentType())
                .weatherCondition(request.getWeatherCondition())
                .driverName(request.getDriverName())
                .driverLicenseNo(request.getDriverLicenseNo())
                .driverPhone(request.getDriverPhone())
                .vehicleDrivable(request.getVehicleDrivable())
                .injuriesReported(request.getInjuriesReported())
                .injuryDetails(request.getInjuryDetails())
                .thirdPartyInvolved(request.getThirdPartyInvolved())
                .thirdPartyDetails(request.getThirdPartyDetails())
                .status(nearestAssessor.isPresent() ? ClaimStatus.ASSESSOR_ASSIGNED : ClaimStatus.REPORTED)
                .policyCheckPassed(valid)
                .policyCheckNotes(String.join(" ", checkNotes))
                .assignedAssessor(nearestAssessor.orElse(null))
                .build();

        Claim saved = claimRepository.save(claim);

        auditLogService.log("CLAIM", saved.getId(), "CLAIM_CREATED", policyholder, null,
                saved.getStatus().name(), "Accident reported for " + policy.getVehicleRegNo());

        try {
            notificationService.notifyUser(
                    policyholder, saved,
                    "CLAIM_SUBMITTED",
                    "Claim " + saved.getClaimNumber() + " Submitted",
                    "Your accident claim for " + policy.getVehicleRegNo() + " has been received. Current status: " + saved.getStatus() + ".",
                    NotificationType.STATUS_UPDATE, true
            );

            if (nearestAssessor.isPresent()) {
                Assessor assessor = nearestAssessor.get();
                auditLogService.log("CLAIM", saved.getId(), "ASSESSOR_AUTO_ASSIGNED", null, null,
                        assessor.getUser().getFullName(), "Auto-assigned nearest available assessor");

                notificationService.notifyUser(
                        assessor.getUser(), saved,
                        "ASSESSOR_ASSIGNED",
                        "New Accident Case Assigned: " + saved.getClaimNumber(),
                        "You have been assigned to inspect " + policy.getVehicleRegNo() + " at " + saved.getLocationAddress() + ", " + saved.getDistrict() + ".",
                        NotificationType.ASSIGNMENT, true
                );
            }
        } catch (Exception ex) {
            log.error("Notification dispatch failed for newly created claim {}", saved.getClaimNumber(), ex);
        }

        return buildDetailResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ClaimSummaryResponse> listClaimsForUser(Long userId, ClaimStatus status, String district, Boolean suspiciousOnly) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        List<Claim> claims;
        if (user.getRole() == Role.POLICYHOLDER) {
            claims = claimRepository.findByPolicyholderIdOrderByCreatedAtDesc(userId);
        } else if (user.getRole() == Role.ASSESSOR) {
            Assessor assessor = assessorRepository.findByUserId(userId)
                    .orElseThrow(() -> new ResourceNotFoundException("Assessor profile not found"));
            claims = claimRepository.findByAssignedAssessorIdOrderByCreatedAtDesc(assessor.getId());
        } else if (user.getRole() == Role.GARAGE) {
            Garage garage = garageRepository.findByUserId(userId)
                    .orElseThrow(() -> new ResourceNotFoundException("Garage profile not found"));
            claims = claimRepository.findClaimsByGarageId(garage.getId());
        } else {
            claims = claimRepository.findAllByOrderByCreatedAtDesc();
        }

        return claims.stream()
                .filter(c -> status == null || c.getStatus() == status)
                .filter(c -> district == null || district.isBlank() || district.equalsIgnoreCase(c.getDistrict()))
                .filter(c -> !Boolean.TRUE.equals(suspiciousOnly) || Boolean.TRUE.equals(c.getIsSuspicious()))
                .map(claimMapper::toSummary)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public ClaimDetailResponse getClaimDetail(Long claimId, Long requesterId) {
        Claim claim = claimRepository.findById(claimId)
                .orElseThrow(() -> new ResourceNotFoundException("Claim not found"));
        User requester = userRepository.findById(requesterId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        enforceClaimAccess(claim, requester);
        return buildDetailResponse(claim);
    }

    @Override
    @Transactional
    public ClaimDocumentResponse uploadDocument(Long claimId, MultipartFile file, DocumentCategory category, Long uploaderId) {
        Claim claim = claimRepository.findById(claimId)
                .orElseThrow(() -> new ResourceNotFoundException("Claim not found"));
        User uploader = userRepository.findById(uploaderId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        enforceClaimAccess(claim, uploader);

        // Strict file size (max 10 MB) and format validation
        long maxBytes = 10L * 1024 * 1024;
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("Please select a valid file to upload");
        }
        if (file.getSize() > maxBytes) {
            throw new BadRequestException("File exceeds maximum allowed size of 10 MB");
        }
        if (category == DocumentCategory.ACCIDENT_PHOTO || category == DocumentCategory.ASSESSOR_PHOTO) {
            String ct = file.getContentType() != null ? file.getContentType().toLowerCase() : "";
            String fname = file.getOriginalFilename() != null ? file.getOriginalFilename().toLowerCase() : "";
            boolean validMime = ct.equals("image/jpeg") || ct.equals("image/jpg") || ct.equals("image/png") || ct.equals("image/webp");
            boolean validExt = fname.endsWith(".jpg") || fname.endsWith(".jpeg") || fname.endsWith(".png") || fname.endsWith(".webp");
            if (!validMime || !validExt) {
                throw new BadRequestException("Only JPG, JPEG, PNG, and WEBP images are allowed");
            }
        }

        Map<String, String> uploaded = cloudinaryService.uploadFile(
                file, "claims/" + claim.getClaimNumber() + "/" + category.name().toLowerCase()
        );

        ClaimDocument doc = ClaimDocument.builder()
                .claim(claim)
                .uploadedBy(uploader)
                .documentCategory(category)
                .cloudinaryPublicId(uploaded.get("publicId"))
                .fileUrl(uploaded.get("secureUrl"))
                .fileName(file.getOriginalFilename() != null ? file.getOriginalFilename() : "document")
                .contentType(file.getContentType() != null ? file.getContentType() : "application/octet-stream")
                .build();

        ClaimDocument saved = documentRepository.save(doc);
        auditLogService.log("CLAIM", claim.getId(), "DOCUMENT_UPLOADED", uploader, null,
                category.name() + ": " + saved.getFileName(), "Uploaded via Cloudinary");

        return claimMapper.toDocumentResponse(saved);
    }

    @Override
    @Transactional
    public ClaimDetailResponse assignAssessor(Long claimId, AssignAssessorRequest request, Long actorId) {
        Claim claim = claimRepository.findById(claimId)
                .orElseThrow(() -> new ResourceNotFoundException("Claim not found"));
        Assessor assessor = assessorRepository.findById(request.getAssessorId())
                .orElseThrow(() -> new ResourceNotFoundException("Assessor not found"));
        User actor = userRepository.findById(actorId)
                .orElseThrow(() -> new ResourceNotFoundException("Actor not found"));

        String oldAssessor = claim.getAssignedAssessor() != null ? claim.getAssignedAssessor().getUser().getFullName() : "None";
        claim.setAssignedAssessor(assessor);
        if (claim.getStatus() == ClaimStatus.REPORTED) {
            claim.setStatus(ClaimStatus.ASSESSOR_ASSIGNED);
        }
        Claim saved = claimRepository.save(claim);

        auditLogService.log("CLAIM", saved.getId(), "ASSESSOR_ASSIGNED", actor, oldAssessor,
                assessor.getUser().getFullName(), request.getReason());

        notificationService.notifyUser(
                assessor.getUser(), saved,
                "ASSESSOR_ASSIGNED",
                "Case Assigned: " + saved.getClaimNumber(),
                "You have been assigned to inspect claim " + saved.getClaimNumber() + " at " + saved.getLocationAddress() + ".",
                NotificationType.ASSIGNMENT, true
        );
        notificationService.notifyUser(
                saved.getPolicyholder(), saved,
                "ASSESSOR_ASSIGNED",
                "Assessor Assigned to " + saved.getClaimNumber(),
                "Assessor " + assessor.getUser().getFullName() + " has been assigned to your claim.",
                NotificationType.STATUS_UPDATE, true
        );

        return buildDetailResponse(saved);
    }

    @Override
    @Transactional
    public AssessorReportResponse submitAssessorReport(Long claimId, AssessorReportRequest request, Long assessorUserId) {
        Claim claim = claimRepository.findById(claimId)
                .orElseThrow(() -> new ResourceNotFoundException("Claim not found"));
        Assessor assessor = assessorRepository.findByUserId(assessorUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Assessor profile not found"));

        if (claim.getAssignedAssessor() == null || !claim.getAssignedAssessor().getId().equals(assessor.getId())) {
            throw new ForbiddenException("You are not the assigned assessor for this claim");
        }
        if (assessorReportRepository.existsByClaimId(claimId)) {
            throw new BusinessRuleException("An assessment report has already been submitted for this claim");
        }

        AssessorReport report = AssessorReport.builder()
                .claim(claim)
                .assessor(assessor)
                .siteVisitTime(request.getSiteVisitTime())
                .damageSeverity(request.getDamageSeverity())
                .damageDescription(request.getDamageDescription().trim())
                .estimatedRepairCost(request.getEstimatedRepairCost())
                .recommendation(request.getRecommendation())
                .notes(request.getNotes())
                .accidentType(request.getAccidentType())
                .weatherCondition(request.getWeatherCondition())
                .odometerKm(request.getOdometerKm())
                .vehicleDrivable(request.getVehicleDrivable())
                .driverName(request.getDriverName())
                .driverLicenseNo(request.getDriverLicenseNo())
                .driverLicenseStatus(request.getDriverLicenseStatus())
                .driverPhone(request.getDriverPhone())
                .docsVerified(request.getDocsVerified())
                .alcoholSuspected(request.getAlcoholSuspected())
                .policeStation(request.getPoliceStation())
                .policeReportNo(request.getPoliceReportNo())
                .injuriesReported(request.getInjuriesReported())
                .injuryDetails(request.getInjuryDetails())
                .thirdPartyInvolved(request.getThirdPartyInvolved())
                .thirdPartyDetails(request.getThirdPartyDetails())
                .damagedParts(request.getDamagedParts())
                .build();

        if (request.getPoliceReportNo() != null && !request.getPoliceReportNo().isBlank()) {
            claim.setPoliceReportNo(request.getPoliceReportNo().trim());
        }

        AssessorReport savedReport = assessorReportRepository.save(report);

        String oldStatus = claim.getStatus().name();
        claim.setStatus(ClaimStatus.ASSESSMENT_SUBMITTED);
        claimRepository.save(claim);

        auditLogService.log("CLAIM", claim.getId(), "ASSESSMENT_SUBMITTED", assessor.getUser(), oldStatus,
                ClaimStatus.ASSESSMENT_SUBMITTED.name(),
                "Severity: " + request.getDamageSeverity() + " | Est: Rs. " + request.getEstimatedRepairCost());

        notificationService.notifyUser(
                claim.getPolicyholder(), claim,
                "ASSESSMENT_SUBMITTED",
                "Site Assessment Completed: " + claim.getClaimNumber(),
                "The assessor has submitted the inspection report for your claim. A claims officer will now review it.",
                NotificationType.STATUS_UPDATE, true
        );

        return claimMapper.toReportResponse(savedReport);
    }

    @Override
    @Transactional
    public ClaimDetailResponse updateClaimStatus(Long claimId, UpdateClaimStatusRequest request, Long actorId) {
        Claim claim = claimRepository.findById(claimId)
                .orElseThrow(() -> new ResourceNotFoundException("Claim not found"));
        User actor = userRepository.findById(actorId)
                .orElseThrow(() -> new ResourceNotFoundException("Actor not found"));

        ClaimStatus target = request.getStatus();
        ClaimStateMachine.assertTransitionAllowed(claim.getStatus(), target);
        if (target == ClaimStatus.REJECTED && (request.getReason() == null || request.getReason().isBlank())) {
            throw new BadRequestException("A clear rejection reason is required so the policyholder can view it");
        }
        if ((target == ClaimStatus.APPROVED || target == ClaimStatus.PAID)
                && claim.getSuspiciousStatus() == SuspiciousStatus.FLAGGED) {
            throw new BusinessRuleException("Cannot approve or pay a claim while a suspicious flag is unresolved");
        }

        String oldStatus = claim.getStatus().name();
        claim.setStatus(target);
        if (target == ClaimStatus.UNDER_REVIEW && actor.getRole() == Role.CLAIMS_OFFICER) {
            claim.setAssignedOfficer(actor);
        }
        if (target == ClaimStatus.REJECTED) {
            claim.setRejectionReason(request.getReason().trim());
        }

        Claim saved = claimRepository.save(claim);

        auditLogService.log("CLAIM", saved.getId(), "STATUS_CHANGED", actor, oldStatus,
                target.name(), request.getReason());

        String notifMsg = target == ClaimStatus.REJECTED
                ? "Your claim " + saved.getClaimNumber() + " was rejected. Reason: " + saved.getRejectionReason()
                : "Your claim " + saved.getClaimNumber() + " status is now " + target + ".";
        String eventCode = switch (target) {
            case REJECTED -> "CLAIM_REJECTED";
            case APPROVED -> "CLAIM_APPROVED";
            case PAID -> "PAYMENT_RECORDED";
            default -> "CLAIM_STATUS_UPDATE";
        };
        notificationService.notifyUser(
                saved.getPolicyholder(), saved,
                eventCode,
                "Claim Status Update: " + saved.getClaimNumber(),
                notifMsg, NotificationType.STATUS_UPDATE, true
        );

        return buildDetailResponse(saved);
    }

    private void enforceClaimAccess(Claim claim, User user) {
        if (user.getRole() == Role.POLICYHOLDER && !claim.getPolicyholder().getId().equals(user.getId())) {
            throw new ForbiddenException("You can only view your own claims");
        }
        if (user.getRole() == Role.ASSESSOR) {
            Assessor assessor = assessorRepository.findByUserId(user.getId())
                    .orElseThrow(() -> new ForbiddenException("Assessor profile not found"));
            if (claim.getAssignedAssessor() == null || !claim.getAssignedAssessor().getId().equals(assessor.getId())) {
                throw new ForbiddenException("You are not assigned to this claim");
            }
        }
        if (user.getRole() == Role.GARAGE) {
            Garage garage = garageRepository.findByUserId(user.getId())
                    .orElseThrow(() -> new ForbiddenException("Garage profile not found"));
            if (!estimateRepository.existsByClaimIdAndGarageId(claim.getId(), garage.getId())) {
                throw new ForbiddenException("Your garage has not been invited to this claim");
            }
        }
    }

    private ClaimDetailResponse buildDetailResponse(Claim c) {
        AssessorResponse assessorResp = null;
        if (c.getAssignedAssessor() != null) {
            long active = claimRepository.countByAssignedAssessorIdAndStatusIn(
                    c.getAssignedAssessor().getId(), List.of(ClaimStatus.ASSESSOR_ASSIGNED)
            );
            assessorResp = assessorMapper.toResponse(c.getAssignedAssessor(), active);
        }

        return ClaimDetailResponse.builder()
                .id(c.getId())
                .claimNumber(c.getClaimNumber())
                .policy(policyMapper.toResponse(c.getPolicy()))
                .policyholder(userMapper.toResponse(c.getPolicyholder()))
                .accidentDate(c.getAccidentDate())
                .accidentLat(c.getAccidentLat())
                .accidentLng(c.getAccidentLng())
                .district(c.getDistrict())
                .locationAddress(c.getLocationAddress())
                .description(c.getDescription())
                .policeReportNo(c.getPoliceReportNo())
                .status(c.getStatus())
                .policyCheckPassed(c.getPolicyCheckPassed())
                .policyCheckNotes(c.getPolicyCheckNotes())
                .assignedAssessor(assessorResp)
                .selectedEstimateId(c.getSelectedEstimateId())
                .recommendedAmount(c.getRecommendedAmount())
                .approvedAmount(c.getApprovedAmount())
                .rejectionReason(c.getRejectionReason())
                .isSuspicious(c.getIsSuspicious())
                .suspiciousStatus(c.getSuspiciousStatus())
                .suspiciousCategory(c.getSuspiciousCategory())
                .suspiciousReason(c.getSuspiciousReason())
                .suspiciousFlaggedByName(c.getSuspiciousFlaggedBy() != null ? c.getSuspiciousFlaggedBy().getFullName() : null)
                .suspiciousResolvedByName(c.getSuspiciousResolvedBy() != null ? c.getSuspiciousResolvedBy().getFullName() : null)
                .suspiciousResolutionNotes(c.getSuspiciousResolutionNotes())
                .createdAt(c.getCreatedAt())
                .updatedAt(c.getUpdatedAt())
                .settledAt(c.getSettledAt())
                .documents(documentRepository.findByClaimIdOrderByUploadedAtDesc(c.getId()).stream()
                        .map(claimMapper::toDocumentResponse).toList())
                .assessorReport(assessorReportRepository.findByClaimId(c.getId())
                        .map(claimMapper::toReportResponse).orElse(null))
                .estimates(estimateRepository.findByClaimIdOrderByRequestedAtAsc(c.getId()).stream()
                        .map(estimateMapper::toResponse).toList())
                .finalBill(finalBillRepository.findByClaimId(c.getId())
                        .map(estimateMapper::toFinalBillResponse).orElse(null))
                .approvals(approvalRepository.findByClaimIdOrderByLevelOrderAsc(c.getId()).stream()
                        .map(approvalMapper::toApprovalResponse).toList())
                .payment(paymentRepository.findByClaimId(c.getId())
                        .map(paymentMapper::toResponse).orElse(null))
                .auditTrail(auditLogService.getLogsForEntity("CLAIM", c.getId()))
                .automatedFraudAlerts(computeAutomatedFraudAlerts(c))
                .vehicleClaimHistory(claimRepository.findByPolicyIdOrderByCreatedAtDesc(c.getPolicy().getId()).stream()
                        .filter(other -> !other.getId().equals(c.getId()))
                        .map(claimMapper::toSummary)
                        .toList())
                .build();
    }

    private List<String> computeAutomatedFraudAlerts(Claim c) {
        List<String> alerts = new ArrayList<>();
        Policy p = c.getPolicy();
        LocalDate accDay = c.getAccidentDate().toLocalDate();

        int earlyDays = settingService.getInt("fraud_early_claim_days", 14);
        int freqMonths = settingService.getInt("fraud_frequency_months", 6);
        int payoutRatioPct = settingService.getInt("fraud_high_payout_ratio_percent", 80);

        if (!Boolean.TRUE.equals(c.getPolicyCheckPassed())) {
            alerts.add("Policy validation failed on the reported accident date.");
        }
        if (p.getStartDate() != null && !accDay.isBefore(p.getStartDate())
                && accDay.isBefore(p.getStartDate().plusDays(earlyDays))) {
            alerts.add("Early Claim Risk: Accident occurred within " + earlyDays + " days of policy start date (" + p.getStartDate() + ").");
        }
        if (p.getEndDate() != null && !accDay.isAfter(p.getEndDate())
                && accDay.isAfter(p.getEndDate().minusDays(earlyDays))) {
            alerts.add("Pre-Expiry Claim Risk: Accident occurred within " + earlyDays + " days before policy expiry (" + p.getEndDate() + ").");
        }

        long recentClaimsCount = claimRepository.findByPolicyIdOrderByCreatedAtDesc(p.getId()).stream()
                .filter(other -> !other.getId().equals(c.getId()))
                .filter(other -> other.getAccidentDate() != null
                        && other.getAccidentDate().isAfter(c.getAccidentDate().minusMonths(freqMonths)))
                .count();
        if (recentClaimsCount >= 1) {
            alerts.add("High Claim Frequency: " + (recentClaimsCount + 1) + " claims recorded on this vehicle within " + freqMonths + " months.");
        }

        java.math.BigDecimal checkAmt = c.getRecommendedAmount() != null ? c.getRecommendedAmount() : c.getApprovedAmount();
        if (checkAmt != null && p.getCoverAmount() != null && p.getCoverAmount().compareTo(java.math.BigDecimal.ZERO) > 0) {
            java.math.BigDecimal threshold = p.getCoverAmount()
                    .multiply(java.math.BigDecimal.valueOf(payoutRatioPct))
                    .divide(java.math.BigDecimal.valueOf(100), 2, java.math.RoundingMode.HALF_UP);
            if (checkAmt.compareTo(threshold) >= 0) {
                alerts.add("High Payout Ratio: Claim amount (Rs. " + checkAmt + ") is " + payoutRatioPct + "%+ of sum insured (Rs. " + p.getCoverAmount() + ").");
            }
        }
        return alerts;
    }
}
