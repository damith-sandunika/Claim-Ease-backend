package lk.acpt.Claim_Ease_Backend.service.impl;

import lk.acpt.Claim_Ease_Backend.dto.request.FinalBillRequest;
import lk.acpt.Claim_Ease_Backend.dto.request.RequestEstimatesRequest;
import lk.acpt.Claim_Ease_Backend.dto.request.SelectEstimateRequest;
import lk.acpt.Claim_Ease_Backend.dto.request.SubmitEstimateRequest;
import lk.acpt.Claim_Ease_Backend.dto.response.EstimateComparisonResponse;
import lk.acpt.Claim_Ease_Backend.dto.response.FinalBillResponse;
import lk.acpt.Claim_Ease_Backend.dto.response.GarageEstimateResponse;
import lk.acpt.Claim_Ease_Backend.entity.*;
import lk.acpt.Claim_Ease_Backend.entity.enums.*;
import lk.acpt.Claim_Ease_Backend.exception.BadRequestException;
import lk.acpt.Claim_Ease_Backend.exception.BusinessRuleException;
import lk.acpt.Claim_Ease_Backend.exception.ForbiddenException;
import lk.acpt.Claim_Ease_Backend.exception.ResourceNotFoundException;
import lk.acpt.Claim_Ease_Backend.mapper.EstimateMapper;
import lk.acpt.Claim_Ease_Backend.repository.*;
import lk.acpt.Claim_Ease_Backend.service.ApprovalService;
import lk.acpt.Claim_Ease_Backend.service.AuditLogService;
import lk.acpt.Claim_Ease_Backend.service.EstimateService;
import lk.acpt.Claim_Ease_Backend.service.NotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Service
@RequiredArgsConstructor
public class EstimateServiceImpl implements EstimateService {

    private final ClaimRepository claimRepository;
    private final GarageRepository garageRepository;
    private final GarageEstimateRepository estimateRepository;
    private final AssessorReportRepository assessorReportRepository;
    private final FinalBillRepository finalBillRepository;
    private final UserRepository userRepository;
    private final EstimateMapper estimateMapper;
    private final ApprovalService approvalService;
    private final AuditLogService auditLogService;
    private final NotificationService notificationService;

    @Override
    @Transactional
    public List<GarageEstimateResponse> requestEstimates(Long claimId, RequestEstimatesRequest request, Long actorId) {
        Claim claim = claimRepository.findById(claimId)
                .orElseThrow(() -> new ResourceNotFoundException("Claim not found"));
        User actor = userRepository.findById(actorId)
                .orElseThrow(() -> new ResourceNotFoundException("Actor not found"));

        List<GarageEstimate> created = new ArrayList<>();
        for (Long garageId : request.getGarageIds()) {
            Garage garage = garageRepository.findById(garageId)
                    .orElseThrow(() -> new ResourceNotFoundException("Garage not found: " + garageId));
            if (!Boolean.TRUE.equals(garage.getIsApproved())) {
                throw new BusinessRuleException("Garage '" + garage.getName() + "' is not approved");
            }
            if (!estimateRepository.existsByClaimIdAndGarageId(claimId, garageId)) {
                GarageEstimate est = GarageEstimate.builder()
                        .claim(claim)
                        .garage(garage)
                        .status(EstimateStatus.REQUESTED)
                        .build();
                created.add(estimateRepository.save(est));

                notificationService.notifyUser(
                        garage.getUser(), claim,
                        "ESTIMATE_REQUESTED",
                        "Repair Estimate Requested: " + claim.getClaimNumber(),
                        "Please submit an itemized repair estimate for vehicle " + claim.getPolicy().getVehicleRegNo() + ".",
                        NotificationType.ASSIGNMENT, true
                );
            }
        }

        if (claim.getStatus() == ClaimStatus.ASSESSMENT_SUBMITTED || claim.getStatus() == ClaimStatus.UNDER_REVIEW) {
            claim.setStatus(ClaimStatus.ESTIMATES_REQUESTED);
            claim.setAssignedOfficer(actor);
            claimRepository.save(claim);
        }

        auditLogService.log("CLAIM", claim.getId(), "ESTIMATES_REQUESTED", actor, null,
                created.size() + " garage(s) invited", "Officer requested repair estimates");

        return estimateRepository.findByClaimIdOrderByRequestedAtAsc(claimId).stream()
                .map(estimateMapper::toResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<GarageEstimateResponse> getMyGarageEstimates(Long garageUserId) {
        Garage garage = garageRepository.findByUserId(garageUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Garage profile not found"));
        return estimateRepository.findByGarageIdOrderByRequestedAtDesc(garage.getId()).stream()
                .map(estimateMapper::toResponse).toList();
    }

    @Override
    @Transactional
    public GarageEstimateResponse submitEstimate(Long claimId, SubmitEstimateRequest request, Long garageUserId) {
        Garage garage = garageRepository.findByUserId(garageUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Garage profile not found"));
        GarageEstimate estimate = estimateRepository.findByClaimIdAndGarageId(claimId, garage.getId())
                .orElseThrow(() -> new ForbiddenException("Your garage was not invited to quote on this claim"));

        if (estimate.getStatus() == EstimateStatus.SELECTED) {
            throw new BusinessRuleException("Cannot modify an estimate that has already been selected");
        }

        estimate.getLineItems().clear();
        BigDecimal total = BigDecimal.ZERO;
        for (SubmitEstimateRequest.LineItemInput input : request.getLineItems()) {
            BigDecimal lineTotal = input.getUnitPrice().multiply(BigDecimal.valueOf(input.getQuantity()));
            total = total.add(lineTotal);
            EstimateLineItem item = EstimateLineItem.builder()
                    .estimate(estimate)
                    .category(input.getCategory())
                    .description(input.getDescription().trim())
                    .quantity(input.getQuantity())
                    .unitPrice(input.getUnitPrice())
                    .lineTotal(lineTotal)
                    .build();
            estimate.getLineItems().add(item);
        }

        estimate.setTotalAmount(total);
        estimate.setEstimatedDays(request.getEstimatedDays());
        estimate.setNotes(request.getNotes());
        estimate.setAttachmentUrl(request.getAttachmentUrl());
        estimate.setStatus(EstimateStatus.SUBMITTED);
        estimate.setSubmittedAt(Instant.now());

        GarageEstimate saved = estimateRepository.save(estimate);

        Claim claim = estimate.getClaim();
        if (claim.getStatus() == ClaimStatus.ESTIMATES_REQUESTED) {
            claim.setStatus(ClaimStatus.ESTIMATES_SUBMITTED);
            claimRepository.save(claim);
        }

        auditLogService.log("CLAIM", claim.getId(), "ESTIMATE_SUBMITTED", garage.getUser(), null,
                garage.getName() + ": Rs. " + total, "Estimated days: " + request.getEstimatedDays());

        if (claim.getAssignedOfficer() != null) {
            notificationService.notifyUser(
                    claim.getAssignedOfficer(), claim,
                    "ESTIMATE_SUBMITTED",
                    "Garage Estimate Received: " + claim.getClaimNumber(),
                    garage.getName() + " submitted an estimate of Rs. " + total + ".",
                    NotificationType.STATUS_UPDATE, true
            );
        }

        return estimateMapper.toResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public EstimateComparisonResponse compareEstimates(Long claimId) {
        Claim claim = claimRepository.findById(claimId)
                .orElseThrow(() -> new ResourceNotFoundException("Claim not found"));
        List<GarageEstimate> all = estimateRepository.findByClaimIdOrderByRequestedAtAsc(claimId);
        List<GarageEstimate> submitted = all.stream()
                .filter(e -> e.getTotalAmount() != null)
                .toList();

        GarageEstimate lowest = submitted.stream()
                .min(Comparator.comparing(GarageEstimate::getTotalAmount)).orElse(null);
        GarageEstimate highest = submitted.stream()
                .max(Comparator.comparing(GarageEstimate::getTotalAmount)).orElse(null);

        BigDecimal assessorEst = assessorReportRepository.findByClaimId(claimId)
                .map(AssessorReport::getEstimatedRepairCost).orElse(null);

        return EstimateComparisonResponse.builder()
                .claimId(claim.getId())
                .claimNumber(claim.getClaimNumber())
                .policyCoverAmount(claim.getPolicy().getCoverAmount())
                .policyExcessAmount(claim.getPolicy().getExcessAmount())
                .assessorEstimate(assessorEst)
                .lowestQuote(lowest != null ? lowest.getTotalAmount() : null)
                .highestQuote(highest != null ? highest.getTotalAmount() : null)
                .lowestEstimateId(lowest != null ? lowest.getId() : null)
                .estimates(all.stream().map(estimateMapper::toResponse).toList())
                .build();
    }

    @Override
    @Transactional
    public GarageEstimateResponse selectEstimateAndRouteForApproval(
            Long claimId, Long estimateId, SelectEstimateRequest request, Long actorId
    ) {
        Claim claim = claimRepository.findById(claimId)
                .orElseThrow(() -> new ResourceNotFoundException("Claim not found"));
        User actor = userRepository.findById(actorId)
                .orElseThrow(() -> new ResourceNotFoundException("Actor not found"));

        List<GarageEstimate> estimates = estimateRepository.findByClaimIdOrderByRequestedAtAsc(claimId);
        GarageEstimate selected = estimates.stream()
                .filter(e -> e.getId().equals(estimateId))
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Estimate not found for this claim"));

        if (selected.getStatus() == EstimateStatus.REQUESTED || selected.getTotalAmount() == null) {
            throw new BadRequestException("Cannot select an estimate that has not been submitted yet");
        }

        for (GarageEstimate est : estimates) {
            if (est.getId().equals(estimateId)) {
                est.setStatus(EstimateStatus.SELECTED);
            } else if (est.getStatus() == EstimateStatus.SUBMITTED || est.getStatus() == EstimateStatus.SELECTED) {
                est.setStatus(EstimateStatus.NOT_SELECTED);
            }
        }
        estimateRepository.saveAll(estimates);

        claim.setSelectedEstimateId(selected.getId());
        claim.setRecommendedAmount(request.getRecommendedAmount());
        claim.setAssignedOfficer(actor);
        claimRepository.save(claim);

        auditLogService.log("CLAIM", claim.getId(), "ESTIMATE_SELECTED", actor, null,
                selected.getGarage().getName() + " | Recommended: Rs. " + request.getRecommendedAmount(),
                request.getNotes());

        // Route claim through configured multi-level approval rules
        approvalService.createApprovalStepsForClaim(claim, request.getRecommendedAmount(), actor);

        return estimateMapper.toResponse(selected);
    }

    @Override
    @Transactional
    public FinalBillResponse submitFinalBill(Long claimId, FinalBillRequest request, Long garageUserId) {
        Claim claim = claimRepository.findById(claimId)
                .orElseThrow(() -> new ResourceNotFoundException("Claim not found"));
        Garage garage = garageRepository.findByUserId(garageUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Garage profile not found"));

        if (claim.getStatus() != ClaimStatus.APPROVED) {
            throw new BusinessRuleException("Final bill can only be submitted once the claim is APPROVED");
        }
        if (finalBillRepository.existsByClaimId(claimId)) {
            throw new BusinessRuleException("A final bill has already been submitted for this claim");
        }

        GarageEstimate selectedEstimate = estimateRepository.findByClaimIdAndGarageId(claimId, garage.getId())
                .filter(e -> e.getId().equals(claim.getSelectedEstimateId()))
                .orElseThrow(() -> new ForbiddenException("Only the selected garage can submit the final bill"));

        if (claim.getApprovedAmount() != null
                && request.getFinalAmount().compareTo(claim.getApprovedAmount()) > 0
                && (request.getVarianceNotes() == null || request.getVarianceNotes().isBlank())) {
            throw new BadRequestException("Variance notes are required when final bill exceeds approved amount");
        }

        FinalBill bill = FinalBill.builder()
                .claim(claim)
                .garage(garage)
                .estimate(selectedEstimate)
                .finalAmount(request.getFinalAmount())
                .invoiceUrl(request.getInvoiceUrl().trim())
                .varianceNotes(request.getVarianceNotes())
                .status(FinalBillStatus.SUBMITTED)
                .build();

        FinalBill savedBill = finalBillRepository.save(bill);

        String oldStatus = claim.getStatus().name();
        claim.setStatus(ClaimStatus.FINAL_BILL_SUBMITTED);
        claimRepository.save(claim);

        auditLogService.log("CLAIM", claim.getId(), "FINAL_BILL_SUBMITTED", garage.getUser(), oldStatus,
                "FINAL_BILL_SUBMITTED | Rs. " + request.getFinalAmount(), request.getVarianceNotes());

        notificationService.notifyUser(
                claim.getPolicyholder(), claim,
                "FINAL_BILL_SUBMITTED",
                "Repairs Completed & Final Bill Submitted: " + claim.getClaimNumber(),
                garage.getName() + " has submitted the final repair bill of Rs. " + request.getFinalAmount() + " for settlement.",
                NotificationType.STATUS_UPDATE, true
        );

        return estimateMapper.toFinalBillResponse(savedBill);
    }
}
