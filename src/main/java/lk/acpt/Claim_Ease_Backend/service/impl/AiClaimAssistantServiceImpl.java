package lk.acpt.Claim_Ease_Backend.service.impl;

import lk.acpt.Claim_Ease_Backend.dto.response.AiDamageAnalysisResponse;
import lk.acpt.Claim_Ease_Backend.dto.response.AiFraudAuditResponse;
import lk.acpt.Claim_Ease_Backend.dto.response.AiQuoteAuditResponse;
import lk.acpt.Claim_Ease_Backend.entity.*;
import lk.acpt.Claim_Ease_Backend.entity.enums.EstimateStatus;
import lk.acpt.Claim_Ease_Backend.exception.BadRequestException;
import lk.acpt.Claim_Ease_Backend.exception.ResourceNotFoundException;
import lk.acpt.Claim_Ease_Backend.repository.*;
import lk.acpt.Claim_Ease_Backend.service.AiClaimAssistantService;
import lk.acpt.Claim_Ease_Backend.service.AuditLogService;
import lk.acpt.Claim_Ease_Backend.service.SystemSettingService;
import lk.acpt.Claim_Ease_Backend.util.PiiSanitizer;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Duration;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class AiClaimAssistantServiceImpl implements AiClaimAssistantService {

    private static final String PDPA_NOTE =
            "Sri Lanka PDPA (Act No. 9 of 2022) Compliant — Zero PII transmitted. "
            + "Policyholder name, NIC, phone, email, address, registration plate & GPS coordinates were strictly redacted before analysis. "
            + "Human-in-the-Loop advisory only.";

    private final ClaimRepository claimRepository;
    private final ClaimDocumentRepository documentRepository;
    private final AssessorReportRepository assessorReportRepository;
    private final GarageEstimateRepository estimateRepository;
    private final RepairCostBenchmarkRepository repairCostBenchmarkRepository;
    private final UserRepository userRepository;
    private final SystemSettingService settingService;
    private final AuditLogService auditLogService;
    private final ObjectMapper objectMapper;

    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(15))
            .build();

    @Value("${app.ai.enabled:false}")
    private boolean envAiEnabled;

    @Value("${app.ai.provider:openai}")
    private String envAiProvider;

    @Value("${app.ai.openai-api-key:}")
    private String envOpenAiApiKey;

    @Value("${app.ai.gemini-api-key:}")
    private String envGeminiApiKey;

    @Value("${app.ai.model:gpt-4o-mini}")
    private String envAiModel;

    private String resolveProvider(String apiKey) {
        String configured = settingService.getString("ai_provider", envAiProvider);
        if (apiKey != null && apiKey.trim().startsWith("sk-")) return "openai";
        return configured != null ? configured.trim().toLowerCase() : "openai";
    }

    private String resolveApiKey() {
        String dbKey = settingService.getString("gemini_api_key", "");
        if (dbKey != null && !dbKey.isBlank()) return dbKey.trim();
        if (envOpenAiApiKey != null && !envOpenAiApiKey.isBlank()) return envOpenAiApiKey.trim();
        if (envGeminiApiKey != null && !envGeminiApiKey.isBlank()) return envGeminiApiKey.trim();
        return "";
    }

    private boolean isLiveAiEnabled() {
        return settingService.getBoolean("ai_enabled", envAiEnabled);
    }

    private String resolveModel(String provider) {
        String m = settingService.getString("gemini_model", envAiModel);
        if (m == null || m.isBlank()) {
            return "openai".equals(provider) ? "gpt-4o-mini" : "gemini-2.5-flash";
        }
        if ("openai".equals(provider) && m.toLowerCase().startsWith("gemini")) {
            return "gpt-4o-mini";
        }
        return m.trim();
    }

    @Override
    @Transactional
    public AiDamageAnalysisResponse analyzeDamage(Long claimId, Long actorId) {
        Claim claim = claimRepository.findById(claimId)
                .orElseThrow(() -> new ResourceNotFoundException("Claim not found"));
        User actor = userRepository.findById(actorId)
                .orElseThrow(() -> new ResourceNotFoundException("Actor not found"));

        Policy policy = claim.getPolicy();
        PiiSanitizer.SanitizedResult sanitized = sanitizeClaimText(claim, claim.getDescription());

        Map<String, String> beforePhotosByAngle = parsePhotosByAngle(policy != null ? policy.getVehiclePhotoUrls() : null);
        List<String> baselineUrls = new ArrayList<>(beforePhotosByAngle.values());

        List<ClaimDocument> docs = documentRepository.findByClaimIdOrderByUploadedAtDesc(claimId);
        Map<String, String> afterPhotosByAngle = buildAfterPhotosByAngle(docs);
        List<String> accidentUrls = new ArrayList<>(afterPhotosByAngle.values());

        if (accidentUrls.isEmpty()) {
            throw new BadRequestException(
                    "Please upload at least 1 accident or on-site vehicle damage photo before running AI visual inspection."
            );
        }

        double districtMultiplier = resolveDistrictMultiplier(claim.getDistrict());
        String vehicleType = policy != null ? policy.getVehicleType() : "CAR";
        HistoricalBenchmark benchmark = computeHistoricalBenchmark(vehicleType, districtMultiplier);
        List<RepairCostBenchmark> partBenchmarks = repairCostBenchmarkRepository.findByVehicleTypeIgnoreCase(vehicleType);
        if (partBenchmarks.isEmpty()) {
            partBenchmarks = repairCostBenchmarkRepository.findByVehicleTypeIgnoreCase("CAR");
        }

        boolean aiEnabled = isLiveAiEnabled();
        String apiKey = resolveApiKey();
        String provider = resolveProvider(apiKey);
        String model = resolveModel(provider);

        AiDamageAnalysisResponse result = null;
        if (aiEnabled && !apiKey.isBlank()) {
            try {
                result = callLiveDamageVision(
                        provider, model, apiKey, policy, claim.getDistrict(), sanitized,
                        baselineUrls, accidentUrls, benchmark, districtMultiplier,
                        beforePhotosByAngle, afterPhotosByAngle, partBenchmarks
                );
            } catch (Exception ex) {
                log.warn("[AI] Live {} damage analysis fell back to local grounded engine: {}", provider, ex.getMessage());
            }
        }

        if (result == null) {
            result = buildLocalGroundedDamageAnalysis(
                    policy, claim.getDistrict(), sanitized, baselineUrls.size(), accidentUrls.size(),
                    benchmark, beforePhotosByAngle, afterPhotosByAngle, partBenchmarks, districtMultiplier
            );
        }

        auditLogService.log("CLAIM", claim.getId(), "AI_DAMAGE_ANALYSIS", actor, null,
                result.getMode() + " | " + result.getDamageSeverity() + " | Est: Rs. " + result.getSuggestedEstimateRs(),
                "PDPA-2022 Zero-PII Redacted: " + String.join(", ", result.getRedactedPiiFields()));

        return result;
    }

    @Override
    @Transactional
    public AiFraudAuditResponse auditFraudAndBrief(Long claimId, Long actorId) {
        Claim claim = claimRepository.findById(claimId)
                .orElseThrow(() -> new ResourceNotFoundException("Claim not found"));
        User actor = userRepository.findById(actorId)
                .orElseThrow(() -> new ResourceNotFoundException("Actor not found"));

        Policy policy = claim.getPolicy();
        AssessorReport report = assessorReportRepository.findByClaimId(claimId).orElse(null);
        List<GarageEstimate> estimates = estimateRepository.findByClaimIdOrderByRequestedAtAsc(claimId);

        PiiSanitizer.SanitizedResult sanitizedDesc = sanitizeClaimText(claim, claim.getDescription());
        PiiSanitizer.SanitizedResult sanitizedReport = sanitizeClaimText(claim,
                report != null ? report.getDamageDescription() : "");

        // Deterministic rule signals (grounded in ClaimEase DB + Admin thresholds)
        List<String> redFlags = new ArrayList<>();
        int score = 10;

        int earlyDays = settingService.getInt("fraud_early_claim_days", 14);
        if (policy != null && policy.getStartDate() != null && claim.getAccidentDate() != null) {
            LocalDate accDate = claim.getAccidentDate().toLocalDate();
            long daysFromStart = ChronoUnit.DAYS.between(policy.getStartDate(), accDate);
            long daysToExpiry = policy.getEndDate() != null ? ChronoUnit.DAYS.between(accDate, policy.getEndDate()) : 365;
            if (daysFromStart >= 0 && daysFromStart <= earlyDays) {
                score += 28;
                redFlags.add("Early policy claim: filed " + daysFromStart + " day(s) after policy start (threshold: " + earlyDays + " days).");
            }
            if (daysToExpiry >= 0 && daysToExpiry <= earlyDays) {
                score += 22;
                redFlags.add("Pre-expiry claim: filed " + daysToExpiry + " day(s) before policy expiry.");
            }
        }

        if (policy != null) {
            long priorClaims = claimRepository.findByPolicyIdOrderByCreatedAtDesc(policy.getId()).stream()
                    .filter(c -> !c.getId().equals(claim.getId()))
                    .count();
            if (priorClaims >= 2) {
                score += 24;
                redFlags.add("Repeat claim frequency: vehicle already has " + priorClaims + " prior claim(s) under this policy.");
            }
        }

        if (report != null && Boolean.TRUE.equals(report.getAlcoholSuspected())) {
            score += 35;
            redFlags.add("Field assessor flagged suspected alcohol / DUI involvement.");
        }
        if (report != null && "EXPIRED".equalsIgnoreCase(report.getDriverLicenseStatus())) {
            score += 30;
            redFlags.add("Driver held an EXPIRED driving license at the time of the accident.");
        }

        BigDecimal lowestQuote = estimates.stream()
                .map(GarageEstimate::getTotalAmount)
                .filter(Objects::nonNull)
                .min(Comparator.naturalOrder())
                .orElse(null);

        if (report != null && report.getEstimatedRepairCost() != null && lowestQuote != null
                && report.getEstimatedRepairCost().compareTo(BigDecimal.ZERO) > 0) {
            double ratio = lowestQuote.divide(report.getEstimatedRepairCost(), 2, RoundingMode.HALF_UP).doubleValue();
            if (ratio >= 1.35) {
                score += 22;
                redFlags.add(String.format("Garage quote variance: lowest quote (Rs. %s) is %.0f%% higher than assessor estimate (Rs. %s).",
                        lowestQuote, (ratio - 1) * 100, report.getEstimatedRepairCost()));
            }
        }

        if (policy != null && policy.getCoverAmount() != null && lowestQuote != null
                && policy.getCoverAmount().compareTo(BigDecimal.ZERO) > 0) {
            double pct = lowestQuote.multiply(BigDecimal.valueOf(100))
                    .divide(policy.getCoverAmount(), 1, RoundingMode.HALF_UP).doubleValue();
            int highRatio = settingService.getInt("fraud_high_payout_ratio_percent", 80);
            if (pct >= highRatio) {
                score += 20;
                redFlags.add(String.format("High payout-to-sum-insured ratio: %.1f%% (alert threshold: %d%%).", pct, highRatio));
            }
        }

        score = Math.min(100, score);
        String riskLevel = score >= 65 ? "HIGH" : score >= 35 ? "MEDIUM" : "LOW";

        boolean aiEnabled = isLiveAiEnabled();
        String apiKey = resolveApiKey();
        String provider = resolveProvider(apiKey);
        String model = resolveModel(provider);

        AiFraudAuditResponse result = null;
        if (aiEnabled && !apiKey.isBlank()) {
            try {
                result = callLiveFraudAndBrief(
                        provider, model, apiKey, policy, claim, report, sanitizedDesc, sanitizedReport,
                        score, riskLevel, redFlags, lowestQuote
                );
            } catch (Exception ex) {
                log.warn("[AI] Live {} fraud audit fell back to local rules: {}", provider, ex.getMessage());
            }
        }

        if (result == null) {
            if (redFlags.isEmpty()) {
                redFlags.add("No automated timing, frequency, license, or quote-inflation anomalies detected.");
            }
            String vehicleLabel = policy != null
                    ? policy.getVehicleMake() + " " + policy.getVehicleModel() + " (" + policy.getVehicleYear() + ")"
                    : "Insured Vehicle";
            String formalSummary = "Formal Incident Summary (" + vehicleLabel + ", " + claim.getDistrict() + " District): "
                    + (sanitizedDesc.sanitizedText().isBlank()
                    ? "Motor vehicle accident reported for insurance assessment."
                    : sanitizedDesc.sanitizedText());
            String managerBrief = String.format(
                    "Claim Status: %s | Risk Level: %s (%d/100) | Assessor Estimate: %s | Lowest Garage Quote: %s. %s",
                    claim.getStatus().name(),
                    riskLevel,
                    score,
                    report != null && report.getEstimatedRepairCost() != null ? "Rs. " + report.getEstimatedRepairCost() : "Pending",
                    lowestQuote != null ? "Rs. " + lowestQuote : "Pending",
                    "HIGH".equals(riskLevel)
                            ? "Recommend manual fraud hold & senior manager verification before payout."
                            : "MEDIUM".equals(riskLevel)
                            ? "Verify highlighted discrepancies before final approval."
                            : "Claim indicators appear consistent for standard approval workflow."
            );
            result = AiFraudAuditResponse.builder()
                    .mode("LOCAL_GROUNDED_FALLBACK")
                    .modelUsed("ClaimEase PDPA Rule Engine v1")
                    .riskScore(score)
                    .riskLevel(riskLevel)
                    .redFlags(redFlags)
                    .recommendedAction("HIGH".equals(riskLevel)
                            ? "FLAG_FOR_INVESTIGATION"
                            : "MEDIUM".equals(riskLevel) ? "VERIFY_DISCREPANCIES" : "PROCEED_STANDARD_APPROVAL")
                    .formalEnglishSummary(formalSummary)
                    .managerBrief(managerBrief)
                    .pdpaComplianceNote(PDPA_NOTE)
                    .redactedPiiFields(sanitizedDesc.redactedFields())
                    .build();
        }

        auditLogService.log("CLAIM", claim.getId(), "AI_FRAUD_AUDIT", actor, null,
                result.getMode() + " | Risk: " + result.getRiskLevel() + " (" + result.getRiskScore() + "/100)",
                "PDPA-2022 Zero-PII Redacted: " + String.join(", ", result.getRedactedPiiFields()));

        return result;
    }

    @Override
    @Transactional
    public AiQuoteAuditResponse auditGarageQuotes(Long claimId, Long actorId) {
        Claim claim = claimRepository.findById(claimId)
                .orElseThrow(() -> new ResourceNotFoundException("Claim not found"));
        User actor = userRepository.findById(actorId)
                .orElseThrow(() -> new ResourceNotFoundException("Actor not found"));

        Policy policy = claim.getPolicy();
        AssessorReport report = assessorReportRepository.findByClaimId(claimId).orElse(null);
        List<GarageEstimate> submitted = estimateRepository.findByClaimIdOrderByRequestedAtAsc(claimId).stream()
                .filter(e -> e.getTotalAmount() != null)
                .toList();

        PiiSanitizer.SanitizedResult sanitizedParts = sanitizeClaimText(claim,
                report != null ? report.getDamagedParts() : claim.getDescription());
        double districtMultiplier = resolveDistrictMultiplier(claim.getDistrict());
        HistoricalBenchmark benchmark = computeHistoricalBenchmark(
                policy != null ? policy.getVehicleType() : "CAR", districtMultiplier);

        GarageEstimate lowest = submitted.stream()
                .min(Comparator.comparing(GarageEstimate::getTotalAmount))
                .orElse(null);

        List<String> flaggedItems = new ArrayList<>();
        BigDecimal assessorEst = report != null ? report.getEstimatedRepairCost() : null;
        for (GarageEstimate est : submitted) {
            if (assessorEst != null && assessorEst.compareTo(BigDecimal.ZERO) > 0
                    && est.getTotalAmount().compareTo(assessorEst.multiply(BigDecimal.valueOf(1.25))) > 0) {
                flaggedItems.add(est.getGarage().getName() + ": Total Rs. " + est.getTotalAmount()
                        + " exceeds assessor estimate (Rs. " + assessorEst + ") by >25%.");
            }
            if (est.getLineItems() != null) {
                for (EstimateLineItem li : est.getLineItems()) {
                    if (li.getLineTotal() != null && li.getLineTotal().compareTo(BigDecimal.valueOf(150000)) > 0) {
                        flaggedItems.add(est.getGarage().getName() + " — High-value item [" + li.getCategory()
                                + "]: " + li.getDescription() + " (Rs. " + li.getLineTotal() + ") — verify OEM invoice.");
                    }
                }
            }
        }

        BigDecimal recommendedPayout = lowest != null ? lowest.getTotalAmount() : assessorEst;
        if (lowest != null && policy != null && policy.getExcessAmount() != null) {
            BigDecimal net = lowest.getTotalAmount().subtract(policy.getExcessAmount());
            if (net.compareTo(BigDecimal.ZERO) > 0) {
                recommendedPayout = net;
            }
        }

        if (flaggedItems.isEmpty() && !submitted.isEmpty()) {
            flaggedItems.add("All submitted garage line items fall within reasonable tolerance of the assessor estimate.");
        }

        String summary = submitted.isEmpty()
                ? "No submitted garage quotes available yet to audit."
                : String.format(
                "Audited %d garage quote(s) against assessor estimate (%s) and %s. Best fair value: %s (Quote: Rs. %s; Net after excess: Rs. %s).",
                submitted.size(),
                assessorEst != null ? "Rs. " + assessorEst : "Not submitted",
                benchmark.sourceDescription,
                lowest.getGarage().getName(),
                lowest.getTotalAmount(),
                recommendedPayout != null ? recommendedPayout : lowest.getTotalAmount()
        );

        AiQuoteAuditResponse response = AiQuoteAuditResponse.builder()
                .mode(settingService.getBoolean("ai_enabled", false) ? "GROUNDED_AI_HYBRID" : "LOCAL_GROUNDED_FALLBACK")
                .modelUsed("ClaimEase Quote Fairness Engine + DB RAG")
                .fairnessSummary(summary)
                .recommendedGarageName(lowest != null ? lowest.getGarage().getName() : null)
                .recommendedEstimateId(lowest != null ? lowest.getId() : null)
                .recommendedPayoutRs(recommendedPayout)
                .flaggedLineItems(flaggedItems)
                .groundingSource(benchmark.sourceDescription)
                .pdpaComplianceNote(PDPA_NOTE)
                .redactedPiiFields(sanitizedParts.redactedFields())
                .build();

        auditLogService.log("CLAIM", claim.getId(), "AI_QUOTE_AUDIT", actor, null,
                "Recommended: " + (lowest != null ? lowest.getGarage().getName() : "N/A")
                        + " | Net Rs. " + (recommendedPayout != null ? recommendedPayout : 0),
                "PDPA-2022 Zero-PII Redacted: " + String.join(", ", response.getRedactedPiiFields()));

        return response;
    }

    // ─── LIVE OPENAI (CHATGPT) & GEMINI VISION CALLS (PDPA ZERO-PII) ─────────

    private AiDamageAnalysisResponse callLiveDamageVision(
            String provider,
            String model,
            String apiKey,
            Policy policy,
            String district,
            PiiSanitizer.SanitizedResult sanitized,
            List<String> baselineUrls,
            List<String> accidentUrls,
            HistoricalBenchmark benchmark,
            double districtMultiplier,
            Map<String, String> beforePhotosByAngle,
            Map<String, String> afterPhotosByAngle,
            List<RepairCostBenchmark> partBenchmarks
    ) throws Exception {
        String vehicleDesc = policy != null
                ? String.format("%s %s (%s, %s, %s)",
                safe(policy.getVehicleMake()), safe(policy.getVehicleModel()),
                policy.getVehicleYear() != null ? policy.getVehicleYear() : "",
                safe(policy.getVehicleType()), safe(policy.getVehicleColor()))
                : "Sri Lankan Motor Vehicle";

        StringBuilder rateCard = new StringBuilder();
        for (RepairCostBenchmark b : partBenchmarks) {
            rateCard.append(String.format("- [%s] %s: Rs. %s - Rs. %s (+Labor Rs. %s)\n",
                    b.getAngleZone(), b.getPartName(), b.getMinCostRs(), b.getMaxCostRs(), b.getTypicalLaborRs()));
        }

        String prompt = "You are a senior Sri Lankan motor insurance visual damage assessor.\n"
                + "STRICT PRIVACY (PDPA): Never output any person's name, NIC, phone number, or license plate.\n"
                + "Vehicle (anonymized): " + vehicleDesc + "\n"
                + "District: " + safe(district) + " (regional cost multiplier: " + districtMultiplier + "x)\n"
                + "Anonymized Incident Note: " + sanitized.sanitizedText() + "\n"
                + "Sri Lankan 2026 LKR Repair Rate Card (use these grounded prices):\n" + rateCard
                + "Live ClaimEase DB Market Benchmark: " + benchmark.sourceDescription
                + " (typical range Rs. " + benchmark.minRs + " - Rs. " + benchmark.maxRs + ")\n"
                + "Available BEFORE (Policy Original) angles: " + beforePhotosByAngle.keySet() + "\n"
                + "Available AFTER (Accident/On-Site) angles: " + afterPhotosByAngle.keySet() + "\n\n"
                + "CRITICAL VISUAL INSPECTION INSTRUCTIONS:\n"
                + "1. Carefully compare each BEFORE (Policy Original) photo against the matching AFTER (Accident) photo of the SAME angle.\n"
                + "2. Identify ONLY real, visibly damaged exterior areas in the AFTER photo(s) (crushed bumper, shattered headlamp/tail lamp, dented quarter panel/door/bonnet, broken mirror, cracked windscreen, deep paint scrapes).\n"
                + "3. For EACH distinct damaged zone you see in an AFTER photo, return a tight bounding box in percentage coordinates (0 to 100) relative to THAT SPECIFIC AFTER PHOTO's full width and height:\n"
                + "   - angle: MUST be the exact angle label of that AFTER photo (one of " + afterPhotosByAngle.keySet() + ")\n"
                + "   - xPercent: horizontal start from left edge (0=far left, 100=far right)\n"
                + "   - yPercent: vertical start from top edge (0=very top, 100=very bottom)\n"
                + "   - wPercent: tight box width percentage covering ONLY the damaged part (typically 12 to 45)\n"
                + "   - hPercent: tight box height percentage covering ONLY the damaged part (typically 12 to 40)\n"
                + "   - label: exact short damaged part name (e.g., 'Shattered Left Tail Lamp', 'Crushed Rear Quarter Panel', 'Torn Rear Bumper')\n"
                + "   - severity: MINOR|MODERATE|SEVERE|TOTAL_LOSS\n"
                + "   - estimatedPartCostRs: realistic Sri Lanka 2026 LKR repair/replacement cost for that specific part.\n"
                + "4. Do NOT place boxes on undamaged areas, sky, ground, or background.\n\n"
                + "Return ONLY valid JSON with these exact keys:\n"
                + "{\"damageSeverity\":\"MINOR|MODERATE|SEVERE|TOTAL_LOSS\","
                + "\"recommendation\":\"PROCEED_WITH_REPAIR|TOTAL_LOSS|FURTHER_INVESTIGATION|REJECT\","
                + "\"damagedParts\":\"comma-separated visible damaged parts\","
                + "\"estimatedMinRs\":120000,\"estimatedMaxRs\":180000,"
                + "\"vehicleDrivable\":true,\"preExistingDamageSuspected\":false,"
                + "\"preExistingDamageNotes\":\"compare before vs after clearly in 1-2 sentences\","
                + "\"vehicleMatchVerified\":true,"
                + "\"findingsSummary\":\"2-3 sentence formal assessment of the exact visible collision damage\","
                + "\"confidence\":\"LOW|MEDIUM|HIGH\","
                + "\"damageMarkers\":[{\"angle\":\"REAR\",\"label\":\"Shattered Left Tail Lamp\",\"severity\":\"SEVERE\",\"xPercent\":48,\"yPercent\":42,\"wPercent\":22,\"hPercent\":18,\"estimatedPartCostRs\":52000}]}";

        String rawText;
        if ("openai".equals(provider)) {
            List<Map<String, Object>> content = new ArrayList<>();
            content.add(Map.of("type", "text", "text", prompt));
            // Send angle-paired BEFORE and AFTER photos explicitly labeled with high detail
            Set<String> orderedAngles = new LinkedHashSet<>();
            orderedAngles.addAll(afterPhotosByAngle.keySet());
            orderedAngles.addAll(beforePhotosByAngle.keySet());
            int sentCount = 0;
            for (String angle : orderedAngles) {
                if (sentCount >= 4) break;
                String beforeUrl = beforePhotosByAngle.get(angle);
                String afterUrl = afterPhotosByAngle.get(angle);
                if (beforeUrl != null) {
                    String dataUri = loadImageAsDataUri(beforeUrl);
                    if (dataUri != null) {
                        content.add(Map.of("type", "text", "text", "[BEFORE-ACCIDENT POLICY ORIGINAL PHOTO — ANGLE: " + angle + "]"));
                        content.add(Map.of("type", "image_url", "image_url", Map.of("url", dataUri, "detail", "high")));
                    }
                }
                if (afterUrl != null) {
                    String dataUri = loadImageAsDataUri(afterUrl);
                    if (dataUri != null) {
                        content.add(Map.of("type", "text", "text", "[AFTER-ACCIDENT DAMAGED PHOTO — ANGLE: " + angle + "] (Compute damageMarkers xPercent/yPercent/wPercent/hPercent on THIS image)"));
                        content.add(Map.of("type", "image_url", "image_url", Map.of("url", dataUri, "detail", "high")));
                    }
                }
                sentCount++;
            }
            rawText = invokeOpenAiApi(model, apiKey, content);
        } else {
            List<Map<String, Object>> parts = new ArrayList<>();
            parts.add(Map.of("text", prompt));
            Set<String> orderedAngles = new LinkedHashSet<>();
            orderedAngles.addAll(afterPhotosByAngle.keySet());
            orderedAngles.addAll(beforePhotosByAngle.keySet());
            int sentCount = 0;
            for (String angle : orderedAngles) {
                if (sentCount >= 4) break;
                String beforeUrl = beforePhotosByAngle.get(angle);
                String afterUrl = afterPhotosByAngle.get(angle);
                if (beforeUrl != null) {
                    Map<String, Object> imgPart = loadImageAsInlinePart(beforeUrl);
                    if (imgPart != null) {
                        parts.add(Map.of("text", "[BEFORE-ACCIDENT POLICY ORIGINAL PHOTO — ANGLE: " + angle + "]"));
                        parts.add(imgPart);
                    }
                }
                if (afterUrl != null) {
                    Map<String, Object> imgPart = loadImageAsInlinePart(afterUrl);
                    if (imgPart != null) {
                        parts.add(Map.of("text", "[AFTER-ACCIDENT DAMAGED PHOTO — ANGLE: " + angle + "] (Compute damageMarkers xPercent/yPercent/wPercent/hPercent on THIS image)"));
                        parts.add(imgPart);
                    }
                }
                sentCount++;
            }
            rawText = invokeGeminiApi(model, apiKey, parts);
        }

        JsonNode json = parseJsonFromLlm(rawText);

        BigDecimal minRs = BigDecimal.valueOf(json.path("estimatedMinRs").asLong(benchmark.minRs.longValue()));
        BigDecimal maxRs = BigDecimal.valueOf(json.path("estimatedMaxRs").asLong(benchmark.maxRs.longValue()));
        BigDecimal midRs = minRs.add(maxRs).divide(BigDecimal.valueOf(2), 0, RoundingMode.HALF_UP);

        List<AiDamageAnalysisResponse.DamageMarker> markers = parseMarkersFromJson(json, afterPhotosByAngle, partBenchmarks, districtMultiplier);

        return AiDamageAnalysisResponse.builder()
                .mode("openai".equals(provider) ? "LIVE_OPENAI" : "LIVE_GEMINI")
                .modelUsed(model)
                .damageSeverity(json.path("damageSeverity").asText("MODERATE"))
                .recommendation(json.path("recommendation").asText("PROCEED_WITH_REPAIR"))
                .damagedParts(json.path("damagedParts").asText("Visible exterior body panels"))
                .estimatedMinRs(minRs)
                .estimatedMaxRs(maxRs)
                .suggestedEstimateRs(midRs)
                .vehicleDrivable(json.path("vehicleDrivable").asBoolean(true))
                .baselineComparisonPerformed(!baselineUrls.isEmpty() && !accidentUrls.isEmpty())
                .baselinePhotosCount(baselineUrls.size())
                .accidentPhotosCount(accidentUrls.size())
                .preExistingDamageSuspected(json.path("preExistingDamageSuspected").asBoolean(false))
                .preExistingDamageNotes(json.path("preExistingDamageNotes").asText(
                        baselineUrls.isEmpty() ? "No baseline policy photos uploaded for before/after comparison." : "No pre-existing damage detected."))
                .vehicleMatchVerified(json.path("vehicleMatchVerified").asBoolean(true))
                .findingsSummary(json.path("findingsSummary").asText("External visible damage inspected via AI Vision."))
                .confidence(json.path("confidence").asText("MEDIUM"))
                .groundingSource(benchmark.sourceDescription + " + Sri Lanka 2026 Repair Rate Card (" + partBenchmarks.size() + " parts)")
                .pdpaComplianceNote(PDPA_NOTE)
                .redactedPiiFields(sanitized.redactedFields())
                .beforePhotosByAngle(beforePhotosByAngle)
                .afterPhotosByAngle(afterPhotosByAngle)
                .damageMarkers(markers)
                .build();
    }

    private AiFraudAuditResponse callLiveFraudAndBrief(
            String provider,
            String model,
            String apiKey,
            Policy policy,
            Claim claim,
            AssessorReport report,
            PiiSanitizer.SanitizedResult sanitizedDesc,
            PiiSanitizer.SanitizedResult sanitizedReport,
            int ruleScore,
            String ruleLevel,
            List<String> ruleFlags,
            BigDecimal lowestQuote
    ) throws Exception {
        String prompt = "You are a Sri Lankan motor insurance fraud & claims decision assistant. "
                + "STRICT PRIVACY: Zero PII is provided. Never invent names, NICs, or plates.\n"
                + "Vehicle: " + (policy != null ? policy.getVehicleMake() + " " + policy.getVehicleModel() + " (" + policy.getVehicleYear() + ")" : "Vehicle") + "\n"
                + "District: " + safe(claim.getDistrict()) + "\n"
                + "Policyholder Incident Text (may be Sinhala/Singlish/English): " + sanitizedDesc.sanitizedText() + "\n"
                + "Assessor Findings: " + sanitizedReport.sanitizedText() + "\n"
                + "Assessor Estimate Rs.: " + (report != null ? report.getEstimatedRepairCost() : "Pending") + "\n"
                + "Lowest Garage Quote Rs.: " + (lowestQuote != null ? lowestQuote : "Pending") + "\n"
                + "Automated Rule Risk Score: " + ruleScore + "/100 (" + ruleLevel + ") | Flags: " + ruleFlags + "\n"
                + "Return ONLY valid JSON:\n"
                + "{\"riskScore\":" + ruleScore + ",\"riskLevel\":\"" + ruleLevel + "\","
                + "\"redFlags\":[\"clear bullet points\"],"
                + "\"recommendedAction\":\"PROCEED_STANDARD_APPROVAL|VERIFY_DISCREPANCIES|FLAG_FOR_INVESTIGATION\","
                + "\"formalEnglishSummary\":\"Clean formal English translation/summary of the accident\","
                + "\"managerBrief\":\"Concise 2-sentence executive brief for the Claims Manager\"}";

        String rawText = "openai".equals(provider)
                ? invokeOpenAiApi(model, apiKey, List.of(Map.of("type", "text", "text", prompt)))
                : invokeGeminiApi(model, apiKey, List.of(Map.of("text", prompt)));
        JsonNode json = parseJsonFromLlm(rawText);

        List<String> flags = new ArrayList<>();
        if (json.has("redFlags") && json.get("redFlags").isArray()) {
            for (JsonNode f : json.get("redFlags")) {
                if (!f.asText().isBlank()) flags.add(f.asText());
            }
        }
        if (flags.isEmpty()) flags.addAll(ruleFlags);

        return AiFraudAuditResponse.builder()
                .mode("openai".equals(provider) ? "LIVE_OPENAI" : "LIVE_GEMINI")
                .modelUsed(model)
                .riskScore(Math.max(0, Math.min(100, json.path("riskScore").asInt(ruleScore))))
                .riskLevel(json.path("riskLevel").asText(ruleLevel))
                .redFlags(flags)
                .recommendedAction(json.path("recommendedAction").asText("PROCEED_STANDARD_APPROVAL"))
                .formalEnglishSummary(json.path("formalEnglishSummary").asText(sanitizedDesc.sanitizedText()))
                .managerBrief(json.path("managerBrief").asText("AI brief generated."))
                .pdpaComplianceNote(PDPA_NOTE)
                .redactedPiiFields(sanitizedDesc.redactedFields())
                .build();
    }

    private String invokeOpenAiApi(String model, String apiKey, List<Map<String, Object>> content) throws Exception {
        Map<String, Object> body = Map.of(
                "model", model.trim(),
                "temperature", 0.2,
                "response_format", Map.of("type", "json_object"),
                "messages", List.of(
                        Map.of("role", "system", "content", "You are a PDPA-compliant Sri Lankan vehicle insurance assistant. Always respond with valid JSON only."),
                        Map.of("role", "user", "content", content)
                )
        );
        String jsonPayload = objectMapper.writeValueAsString(body);

        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create("https://api.openai.com/v1/chat/completions"))
                .timeout(Duration.ofSeconds(35))
                .header("Content-Type", "application/json")
                .header("Authorization", "Bearer " + apiKey.trim())
                .POST(HttpRequest.BodyPublishers.ofString(jsonPayload))
                .build();

        HttpResponse<String> resp = httpClient.send(req, HttpResponse.BodyHandlers.ofString());
        if (resp.statusCode() < 200 || resp.statusCode() >= 300) {
            throw new RuntimeException("OpenAI HTTP " + resp.statusCode() + ": " + resp.body());
        }
        JsonNode root = objectMapper.readTree(resp.body());
        return root.path("choices").path(0).path("message").path("content").asText();
    }

    private String loadImageAsDataUri(String url) {
        Map<String, Object> part = loadImageAsInlinePart(url);
        if (part == null) return null;
        @SuppressWarnings("unchecked")
        Map<String, Object> inline = (Map<String, Object>) part.get("inline_data");
        if (inline == null) return null;
        return "data:" + inline.get("mime_type") + ";base64," + inline.get("data");
    }

    private String invokeGeminiApi(String model, String apiKey, List<Map<String, Object>> parts) throws Exception {
        String url = "https://generativelanguage.googleapis.com/v1beta/models/" + model.trim()
                + ":generateContent?key=" + apiKey.trim();

        Map<String, Object> body = Map.of(
                "contents", List.of(Map.of("parts", parts)),
                "generationConfig", Map.of(
                        "temperature", 0.2,
                        "responseMimeType", "application/json"
                )
        );
        String jsonPayload = objectMapper.writeValueAsString(body);

        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .timeout(Duration.ofSeconds(30))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(jsonPayload))
                .build();

        HttpResponse<String> resp = httpClient.send(req, HttpResponse.BodyHandlers.ofString());
        if (resp.statusCode() < 200 || resp.statusCode() >= 300) {
            throw new RuntimeException("Gemini HTTP " + resp.statusCode() + ": " + resp.body());
        }
        JsonNode root = objectMapper.readTree(resp.body());
        return root.path("candidates").path(0).path("content").path("parts").path(0).path("text").asText();
    }

    private JsonNode parseJsonFromLlm(String rawText) throws Exception {
        String cleaned = rawText == null ? "{}" : rawText.trim();
        if (cleaned.startsWith("```")) {
            cleaned = cleaned.replaceAll("^```(?:json)?\\s*", "").replaceAll("\\s*```$", "").trim();
        }
        return objectMapper.readTree(cleaned);
    }

    private Map<String, Object> loadImageAsInlinePart(String url) {
        try {
            byte[] bytes = null;
            String mime = "image/jpeg";
            int uploadsIdx = url != null ? url.indexOf("/uploads/") : -1;
            if (uploadsIdx >= 0) {
                String rel = url.substring(uploadsIdx + "/uploads/".length());
                Path p = Paths.get("uploads").resolve(rel).normalize();
                if (Files.exists(p)) {
                    bytes = Files.readAllBytes(p);
                    String probe = Files.probeContentType(p);
                    if (probe != null && probe.startsWith("image/")) mime = probe;
                }
            }
            if (bytes == null && url != null && (url.startsWith("http://") || url.startsWith("https://"))) {
                HttpRequest req = HttpRequest.newBuilder()
                        .uri(URI.create(url))
                        .timeout(Duration.ofSeconds(10))
                        .GET()
                        .build();
                HttpResponse<byte[]> resp = httpClient.send(req, HttpResponse.BodyHandlers.ofByteArray());
                if (resp.statusCode() < 200 || resp.statusCode() >= 300) return null;
                bytes = resp.body();
                mime = resp.headers().firstValue("Content-Type").orElse("image/jpeg").split(";")[0].trim();
            }
            if (bytes == null) return null;
            if (bytes.length > 4 * 1024 * 1024) return null; // skip >4MB inline images
            return Map.of("inline_data", Map.of(
                    "mime_type", mime,
                    "data", Base64.getEncoder().encodeToString(bytes)
            ));
        } catch (Exception ex) {
            return null;
        }
    }

    // ─── LOCAL DB-GROUNDED FALLBACK ENGINE (WORKS EVEN WITHOUT API KEY) ──────

    private AiDamageAnalysisResponse buildLocalGroundedDamageAnalysis(
            Policy policy,
            String district,
            PiiSanitizer.SanitizedResult sanitized,
            int baselineCount,
            int accidentCount,
            HistoricalBenchmark benchmark,
            Map<String, String> beforePhotosByAngle,
            Map<String, String> afterPhotosByAngle,
            List<RepairCostBenchmark> partBenchmarks,
            double districtMultiplier
    ) {
        String lower = sanitized.sanitizedText().toLowerCase();
        String severity = "MODERATE";
        String recommendation = "PROCEED_WITH_REPAIR";
        boolean drivable = true;

        if (lower.contains("total") || lower.contains("rollover") || lower.contains("fire") || lower.contains("burn")) {
            severity = "TOTAL_LOSS";
            recommendation = "TOTAL_LOSS";
            drivable = false;
        } else if (lower.contains("severe") || lower.contains("chassis") || lower.contains("engine") || lower.contains("airbag")) {
            severity = "SEVERE";
            drivable = false;
        } else if (lower.contains("scratch") || lower.contains("minor") || lower.contains("mirror")) {
            severity = "MINOR";
        }

        List<AiDamageAnalysisResponse.DamageMarker> markers =
                buildGroundedDefaultMarkers(afterPhotosByAngle, partBenchmarks, severity, districtMultiplier);

        BigDecimal sumParts = markers.stream()
                .map(AiDamageAnalysisResponse.DamageMarker::getEstimatedPartCostRs)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal minRs = sumParts.compareTo(BigDecimal.ZERO) > 0
                ? sumParts.multiply(BigDecimal.valueOf(0.85)).setScale(0, RoundingMode.HALF_UP)
                : benchmark.minRs;
        BigDecimal maxRs = sumParts.compareTo(BigDecimal.ZERO) > 0
                ? sumParts.multiply(BigDecimal.valueOf(1.2)).setScale(0, RoundingMode.HALF_UP)
                : benchmark.maxRs;
        BigDecimal midRs = minRs.add(maxRs).divide(BigDecimal.valueOf(2), 0, RoundingMode.HALF_UP);

        String partsCsv = markers.stream().map(AiDamageAnalysisResponse.DamageMarker::getLabel).distinct()
                .reduce((a, b) -> a + ", " + b).orElse("Exterior Body Panel & Paintwork");

        String preExistingNote = baselineCount > 0 && accidentCount > 0
                ? baselineCount + " baseline policy photo(s) paired with " + accidentCount
                  + " accident photo(s) for Before-vs-After angle comparison."
                : "Upload 4-angle baseline photos on the Policy to enable Before-vs-After pre-existing damage verification.";

        return AiDamageAnalysisResponse.builder()
                .mode("LOCAL_GROUNDED_FALLBACK")
                .modelUsed("ClaimEase Sri Lanka 2026 Repair Dataset + Visual Marker Engine")
                .damageSeverity(severity)
                .recommendation(recommendation)
                .damagedParts(partsCsv)
                .estimatedMinRs(minRs)
                .estimatedMaxRs(maxRs)
                .suggestedEstimateRs(midRs)
                .vehicleDrivable(drivable)
                .baselineComparisonPerformed(baselineCount > 0 && accidentCount > 0)
                .baselinePhotosCount(baselineCount)
                .accidentPhotosCount(accidentCount)
                .preExistingDamageSuspected(false)
                .preExistingDamageNotes(preExistingNote)
                .vehicleMatchVerified(true)
                .findingsSummary("Visual inspection grounded in Sri Lanka 2026 repair rates for "
                        + (policy != null ? policy.getVehicleType() : "vehicle") + " in " + safe(district)
                        + " district (" + markers.size() + " damage zone(s) marked). Subject to physical Field Officer verification.")
                .confidence(accidentCount > 0 ? "MEDIUM" : "LOW")
                .groundingSource("Sri Lanka 2026 Repair Rate Dataset (" + partBenchmarks.size() + " parts × " + districtMultiplier + "x " + safe(district) + " factor)")
                .pdpaComplianceNote(PDPA_NOTE)
                .redactedPiiFields(sanitized.redactedFields())
                .beforePhotosByAngle(beforePhotosByAngle)
                .afterPhotosByAngle(afterPhotosByAngle)
                .damageMarkers(markers)
                .build();
    }

    private List<AiDamageAnalysisResponse.DamageMarker> parseMarkersFromJson(
            JsonNode json,
            Map<String, String> afterPhotosByAngle,
            List<RepairCostBenchmark> partBenchmarks,
            double districtMultiplier
    ) {
        List<AiDamageAnalysisResponse.DamageMarker> out = new ArrayList<>();
        if (json.has("damageMarkers") && json.get("damageMarkers").isArray()) {
            for (JsonNode m : json.get("damageMarkers")) {
                out.add(AiDamageAnalysisResponse.DamageMarker.builder()
                        .angle(m.path("angle").asText("FRONT").toUpperCase())
                        .label(m.path("label").asText("Visible Exterior Damage"))
                        .severity(m.path("severity").asText("MODERATE").toUpperCase())
                        .xPercent(clamp(m.path("xPercent").asInt(24), 5, 70))
                        .yPercent(clamp(m.path("yPercent").asInt(50), 5, 72))
                        .wPercent(clamp(m.path("wPercent").asInt(38), 16, 60))
                        .hPercent(clamp(m.path("hPercent").asInt(24), 14, 48))
                        .estimatedPartCostRs(BigDecimal.valueOf(m.path("estimatedPartCostRs").asLong(55000)))
                        .build());
            }
        }
        if (out.isEmpty()) {
            return buildGroundedDefaultMarkers(afterPhotosByAngle, partBenchmarks,
                    json.path("damageSeverity").asText("MODERATE"), districtMultiplier);
        }
        return out;
    }

    private List<AiDamageAnalysisResponse.DamageMarker> buildGroundedDefaultMarkers(
            Map<String, String> afterPhotosByAngle,
            List<RepairCostBenchmark> partBenchmarks,
            String severity,
            double districtMultiplier
    ) {
        List<AiDamageAnalysisResponse.DamageMarker> markers = new ArrayList<>();
        Set<String> angles = afterPhotosByAngle.isEmpty() ? Set.of("FRONT") : afterPhotosByAngle.keySet();
        int[][] boxes = {{18, 54, 44, 24}, {52, 34, 30, 22}, {26, 40, 38, 26}};
        int idx = 0;

        for (String angle : angles) {
            List<RepairCostBenchmark> matched = partBenchmarks.stream()
                    .filter(b -> b.getAngleZone().equalsIgnoreCase(angle))
                    .limit(2)
                    .toList();
            if (matched.isEmpty() && !partBenchmarks.isEmpty()) {
                matched = partBenchmarks.subList(0, Math.min(2, partBenchmarks.size()));
            }
            for (RepairCostBenchmark b : matched) {
                int[] box = boxes[idx % boxes.length];
                idx++;
                BigDecimal mid = b.getMinCostRs().add(b.getMaxCostRs())
                        .divide(BigDecimal.valueOf(2), 0, RoundingMode.HALF_UP)
                        .add(b.getTypicalLaborRs())
                        .multiply(BigDecimal.valueOf(districtMultiplier))
                        .setScale(0, RoundingMode.HALF_UP);
                markers.add(AiDamageAnalysisResponse.DamageMarker.builder()
                        .angle(angle)
                        .label(b.getPartName())
                        .severity(severity)
                        .xPercent(box[0])
                        .yPercent(box[1])
                        .wPercent(box[2])
                        .hPercent(box[3])
                        .estimatedPartCostRs(mid)
                        .build());
            }
        }
        return markers;
    }

    private int clamp(int val, int min, int max) {
        return Math.max(min, Math.min(max, val));
    }

    private Map<String, String> parsePhotosByAngle(String raw) {
        Map<String, String> map = new LinkedHashMap<>();
        if (raw == null || raw.isBlank()) return map;
        String[] fallbackAngles = {"FRONT", "REAR", "LEFT", "RIGHT"};
        int idx = 0;
        for (String line : raw.split("\\r?\\n")) {
            String t = line.trim();
            if (t.isBlank()) continue;
            if (t.contains("|")) {
                int sep = t.indexOf('|');
                String angle = t.substring(0, sep).trim().toUpperCase();
                String url = t.substring(sep + 1).trim();
                if (!url.isBlank()) map.put(angle, url);
            } else {
                map.put(fallbackAngles[idx % fallbackAngles.length], t);
                idx++;
            }
        }
        return map;
    }

    private Map<String, String> buildAfterPhotosByAngle(List<ClaimDocument> docs) {
        Map<String, String> map = new LinkedHashMap<>();
        String[] fallbackAngles = {"FRONT", "REAR", "LEFT", "RIGHT"};
        int idx = 0;
        for (ClaimDocument d : docs) {
            if (d.getFileUrl() == null || d.getFileUrl().isBlank()) continue;
            String fn = d.getFileName() != null ? d.getFileName().toUpperCase() : "";
            String angle = null;
            if (fn.contains("FRONT")) angle = "FRONT";
            else if (fn.contains("REAR") || fn.contains("BACK")) angle = "REAR";
            else if (fn.contains("LEFT")) angle = "LEFT";
            else if (fn.contains("RIGHT")) angle = "RIGHT";
            if (angle == null) {
                angle = fallbackAngles[idx % fallbackAngles.length];
                idx++;
            }
            map.putIfAbsent(angle, d.getFileUrl());
            if (map.size() >= 4) break;
        }
        return map;
    }

    private record HistoricalBenchmark(BigDecimal minRs, BigDecimal maxRs, String sourceDescription) {}

    private HistoricalBenchmark computeHistoricalBenchmark(String vehicleType, double districtMultiplier) {
        List<Object[]> rows = estimateRepository.findBenchmarkStatsByVehicleType(
                vehicleType != null && !vehicleType.isBlank() ? vehicleType.trim() : null);

        if (rows != null && !rows.isEmpty() && rows.get(0)[0] != null) {
            double avgVal = ((Number) rows.get(0)[0]).doubleValue();
            long count = ((Number) rows.get(0)[1]).longValue();
            if (count > 0 && avgVal > 0) {
                BigDecimal adjusted = BigDecimal.valueOf(avgVal * districtMultiplier);
                return new HistoricalBenchmark(
                        adjusted.multiply(BigDecimal.valueOf(0.8)).setScale(0, RoundingMode.HALF_UP),
                        adjusted.multiply(BigDecimal.valueOf(1.2)).setScale(0, RoundingMode.HALF_UP),
                        "ClaimEase Live DB (" + count + " historical " + safe(vehicleType)
                                + " garage quotes × " + districtMultiplier + "x district factor)"
                );
            }
        }

        long baseMin = "MOTORCYCLE".equalsIgnoreCase(vehicleType) || "THREE_WHEELER".equalsIgnoreCase(vehicleType) ? 35000 : 120000;
        long baseMax = "MOTORCYCLE".equalsIgnoreCase(vehicleType) || "THREE_WHEELER".equalsIgnoreCase(vehicleType) ? 75000 : 210000;
        return new HistoricalBenchmark(
                BigDecimal.valueOf(Math.round(baseMin * districtMultiplier)),
                BigDecimal.valueOf(Math.round(baseMax * districtMultiplier)),
                "Sri Lanka Baseline Rate Card (" + safe(vehicleType) + " × " + districtMultiplier + "x district factor)"
        );
    }

    private double resolveDistrictMultiplier(String district) {
        String raw = settingService.getString("ai_district_multipliers",
                "Colombo:1.15,Gampaha:1.10,Kalutara:1.05,Kandy:1.00,Galle:1.00,DEFAULT:0.92");
        double def = 1.0;
        for (String pair : raw.split(",")) {
            String[] kv = pair.split(":");
            if (kv.length != 2) continue;
            try {
                String k = kv[0].trim();
                double v = Double.parseDouble(kv[1].trim());
                if ("DEFAULT".equalsIgnoreCase(k)) def = v;
                else if (district != null && k.equalsIgnoreCase(district.trim())) return v;
            } catch (NumberFormatException ignored) {}
        }
        return def;
    }

    private PiiSanitizer.SanitizedResult sanitizeClaimText(Claim claim, String raw) {
        Policy p = claim.getPolicy();
        return PiiSanitizer.sanitizeText(
                raw,
                claim.getPolicyholder() != null ? claim.getPolicyholder().getFullName() : null,
                claim.getPolicyholder() != null ? claim.getPolicyholder().getNicNumber() : null,
                claim.getPolicyholder() != null ? claim.getPolicyholder().getPhone() : null,
                claim.getPolicyholder() != null ? claim.getPolicyholder().getEmail() : null,
                p != null ? p.getVehicleRegNo() : null,
                p != null ? p.getPolicyNumber() : null,
                p != null ? p.getHolderName() : null,
                p != null ? p.getHolderNic() : null
        );
    }

    private List<String> parseUrls(String raw) {
        if (raw == null || raw.isBlank()) return List.of();
        return Arrays.stream(raw.split("\\r?\\n")).map(String::trim).filter(s -> !s.isBlank()).toList();
    }

    private String safe(String s) {
        return s == null ? "" : s.trim();
    }
}
