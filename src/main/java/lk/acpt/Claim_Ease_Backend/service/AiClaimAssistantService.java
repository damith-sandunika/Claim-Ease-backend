package lk.acpt.Claim_Ease_Backend.service;

import lk.acpt.Claim_Ease_Backend.dto.response.AiDamageAnalysisResponse;
import lk.acpt.Claim_Ease_Backend.dto.response.AiFraudAuditResponse;
import lk.acpt.Claim_Ease_Backend.dto.response.AiQuoteAuditResponse;

public interface AiClaimAssistantService {
    AiDamageAnalysisResponse analyzeDamage(Long claimId, Long actorId);
    AiFraudAuditResponse auditFraudAndBrief(Long claimId, Long actorId);
    AiQuoteAuditResponse auditGarageQuotes(Long claimId, Long actorId);
}
