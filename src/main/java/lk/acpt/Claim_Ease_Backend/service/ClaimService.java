package lk.acpt.Claim_Ease_Backend.service;

import lk.acpt.Claim_Ease_Backend.dto.request.AssessorReportRequest;
import lk.acpt.Claim_Ease_Backend.dto.request.AssignAssessorRequest;
import lk.acpt.Claim_Ease_Backend.dto.request.CreateClaimRequest;
import lk.acpt.Claim_Ease_Backend.dto.request.UpdateClaimStatusRequest;
import lk.acpt.Claim_Ease_Backend.dto.response.AssessorReportResponse;
import lk.acpt.Claim_Ease_Backend.dto.response.ClaimDetailResponse;
import lk.acpt.Claim_Ease_Backend.dto.response.ClaimDocumentResponse;
import lk.acpt.Claim_Ease_Backend.dto.response.ClaimSummaryResponse;
import lk.acpt.Claim_Ease_Backend.entity.enums.ClaimStatus;
import lk.acpt.Claim_Ease_Backend.entity.enums.DocumentCategory;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

public interface ClaimService {
    ClaimDetailResponse createClaim(CreateClaimRequest request, Long policyholderId);
    List<ClaimSummaryResponse> listClaimsForUser(Long userId, ClaimStatus status, String district, Boolean suspiciousOnly);
    ClaimDetailResponse getClaimDetail(Long claimId, Long requesterId);
    ClaimDocumentResponse uploadDocument(Long claimId, MultipartFile file, DocumentCategory category, Long uploaderId);
    ClaimDetailResponse assignAssessor(Long claimId, AssignAssessorRequest request, Long actorId);
    AssessorReportResponse submitAssessorReport(Long claimId, AssessorReportRequest request, Long assessorUserId);
    ClaimDetailResponse updateClaimStatus(Long claimId, UpdateClaimStatusRequest request, Long actorId);
}
