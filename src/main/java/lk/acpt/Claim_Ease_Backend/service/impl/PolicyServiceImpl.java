package lk.acpt.Claim_Ease_Backend.service.impl;

import lk.acpt.Claim_Ease_Backend.dto.request.LinkPolicyRequest;
import lk.acpt.Claim_Ease_Backend.dto.request.PolicyRequest;
import lk.acpt.Claim_Ease_Backend.dto.response.PolicyResponse;
import lk.acpt.Claim_Ease_Backend.entity.Policy;
import lk.acpt.Claim_Ease_Backend.entity.User;
import lk.acpt.Claim_Ease_Backend.entity.enums.PolicyStatus;
import lk.acpt.Claim_Ease_Backend.entity.enums.Role;
import lk.acpt.Claim_Ease_Backend.exception.BadRequestException;
import lk.acpt.Claim_Ease_Backend.exception.DuplicateResourceException;
import lk.acpt.Claim_Ease_Backend.exception.ForbiddenException;
import lk.acpt.Claim_Ease_Backend.exception.ResourceNotFoundException;
import lk.acpt.Claim_Ease_Backend.mapper.PolicyMapper;
import lk.acpt.Claim_Ease_Backend.repository.PolicyRepository;
import lk.acpt.Claim_Ease_Backend.repository.UserRepository;
import lk.acpt.Claim_Ease_Backend.service.AuditLogService;
import lk.acpt.Claim_Ease_Backend.service.CloudinaryService;
import lk.acpt.Claim_Ease_Backend.service.PolicyService;
import lk.acpt.Claim_Ease_Backend.service.SequenceGeneratorService;
import lk.acpt.Claim_Ease_Backend.util.ClaimNumberGenerator;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
@RequiredArgsConstructor
public class PolicyServiceImpl implements PolicyService {

    private final PolicyRepository policyRepository;
    private final UserRepository userRepository;
    private final PolicyMapper policyMapper;
    private final AuditLogService auditLogService;
    private final CloudinaryService cloudinaryService;
    private final SequenceGeneratorService sequenceGeneratorService;

    @Override
    @Transactional
    public PolicyResponse createPolicy(PolicyRequest request, Long actorId) {
        String policyNumber = (request.getPolicyNumber() != null && !request.getPolicyNumber().isBlank())
                ? request.getPolicyNumber().trim().toUpperCase()
                : sequenceGeneratorService.nextCode("POL-", () -> policyRepository.count());

        if (policyRepository.existsByPolicyNumberIgnoreCase(policyNumber)) {
            throw new DuplicateResourceException("Policy number already exists");
        }
        if (request.getEndDate().isBefore(request.getStartDate())) {
            throw new BadRequestException("Policy end date cannot be before start date");
        }

        User actor = userRepository.findById(actorId)
                .orElseThrow(() -> new ResourceNotFoundException("Actor not found"));

        User policyholder = null;
        if (request.getPolicyholderId() != null) {
            policyholder = userRepository.findById(request.getPolicyholderId())
                    .orElseThrow(() -> new ResourceNotFoundException("Policyholder user not found"));
        }

        String hName = policyholder != null ? policyholder.getFullName() : request.getHolderName();
        String hNic = policyholder != null ? policyholder.getNicNumber() : request.getHolderNic();
        String hPhone = policyholder != null ? policyholder.getPhone() : request.getHolderPhone();
        String hEmail = policyholder != null ? policyholder.getEmail() : request.getHolderEmail();
        String hAddress = policyholder != null ? policyholder.getAddress() : request.getHolderAddress();

        if (hName == null || hName.isBlank() || hNic == null || hNic.isBlank()) {
            throw new BadRequestException("Select a valid policyholder with name and NIC");
        }

        Policy policy = Policy.builder()
                .policyNumber(policyNumber)
                .policyholder(policyholder)
                .holderName(hName.trim())
                .holderNic(hNic.trim().toUpperCase())
                .holderPhone(hPhone)
                .holderEmail(hEmail)
                .holderAddress(hAddress)
                .vehicleRegNo(request.getVehicleRegNo().trim().toUpperCase())
                .vehicleType(request.getVehicleType())
                .vehicleMake(request.getVehicleMake().trim())
                .vehicleModel(request.getVehicleModel().trim())
                .vehicleYear(request.getVehicleYear())
                .chassisNumber(request.getChassisNumber())
                .engineNumber(request.getEngineNumber())
                .vehicleColor(request.getVehicleColor())
                .fuelType(request.getFuelType())
                .engineCapacityCc(request.getEngineCapacityCc())
                .coverType(request.getCoverType())
                .coverAmount(request.getCoverAmount())
                .excessAmount(request.getExcessAmount() != null ? request.getExcessAmount() : BigDecimal.ZERO)
                .annualPremium(request.getAnnualPremium())
                .noClaimBonusPercent(request.getNoClaimBonusPercent())
                .specialConditions(request.getSpecialConditions())
                .startDate(request.getStartDate())
                .endDate(request.getEndDate())
                .status(request.getStatus() != null ? request.getStatus() : PolicyStatus.ACTIVE)
                .build();

        Policy saved = policyRepository.save(policy);
        auditLogService.log("POLICY", saved.getId(), "POLICY_CREATED", actor, null,
                saved.getPolicyNumber() + " (" + saved.getVehicleRegNo() + ")", "Created by Admin");

        return policyMapper.toResponse(saved);
    }

    @Override
    @Transactional
    public PolicyResponse updatePolicy(Long policyId, PolicyRequest request, Long actorId) {
        Policy policy = policyRepository.findById(policyId)
                .orElseThrow(() -> new ResourceNotFoundException("Policy not found"));
        if (request.getEndDate().isBefore(request.getStartDate())) {
            throw new BadRequestException("Policy end date cannot be before start date");
        }
        User actor = userRepository.findById(actorId)
                .orElseThrow(() -> new ResourceNotFoundException("Actor not found"));

        String oldSummary = policy.getStatus() + " | Rs. " + policy.getCoverAmount();
        if (request.getPolicyholderId() != null) {
            User holder = userRepository.findById(request.getPolicyholderId())
                    .orElseThrow(() -> new ResourceNotFoundException("Policyholder not found"));
            policy.setPolicyholder(holder);
            policy.setHolderName(holder.getFullName());
            policy.setHolderNic(holder.getNicNumber());
            policy.setHolderPhone(holder.getPhone());
            policy.setHolderEmail(holder.getEmail());
            policy.setHolderAddress(holder.getAddress());
        } else if (request.getHolderName() != null && !request.getHolderName().isBlank()) {
            policy.setHolderName(request.getHolderName().trim());
            policy.setHolderNic(request.getHolderNic() != null ? request.getHolderNic().trim().toUpperCase() : policy.getHolderNic());
            policy.setHolderPhone(request.getHolderPhone());
            policy.setHolderEmail(request.getHolderEmail());
            policy.setHolderAddress(request.getHolderAddress());
        }
        policy.setVehicleRegNo(request.getVehicleRegNo().trim().toUpperCase());
        policy.setVehicleType(request.getVehicleType());
        policy.setVehicleMake(request.getVehicleMake().trim());
        policy.setVehicleModel(request.getVehicleModel().trim());
        policy.setVehicleYear(request.getVehicleYear());
        policy.setChassisNumber(request.getChassisNumber());
        policy.setEngineNumber(request.getEngineNumber());
        policy.setVehicleColor(request.getVehicleColor());
        policy.setFuelType(request.getFuelType());
        policy.setEngineCapacityCc(request.getEngineCapacityCc());
        policy.setCoverType(request.getCoverType());
        policy.setCoverAmount(request.getCoverAmount());
        policy.setExcessAmount(request.getExcessAmount() != null ? request.getExcessAmount() : BigDecimal.ZERO);
        policy.setAnnualPremium(request.getAnnualPremium());
        policy.setNoClaimBonusPercent(request.getNoClaimBonusPercent());
        policy.setSpecialConditions(request.getSpecialConditions());
        policy.setStartDate(request.getStartDate());
        policy.setEndDate(request.getEndDate());
        if (request.getStatus() != null) {
            policy.setStatus(request.getStatus());
        }
        if (request.getPolicyholderId() != null) {
            User holder = userRepository.findById(request.getPolicyholderId())
                    .orElseThrow(() -> new ResourceNotFoundException("Policyholder not found"));
            policy.setPolicyholder(holder);
        }

        Policy saved = policyRepository.save(policy);
        auditLogService.log("POLICY", saved.getId(), "POLICY_UPDATED", actor, oldSummary,
                saved.getStatus() + " | Rs. " + saved.getCoverAmount(), "Updated by Admin");

        return policyMapper.toResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public List<PolicyResponse> getAllPolicies() {
        return policyRepository.findAllByOrderByCreatedAtDesc().stream()
                .map(policyMapper::toResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<PolicyResponse> getMyPolicies(Long policyholderId) {
        return policyRepository.findByPolicyholderIdOrderByCreatedAtDesc(policyholderId).stream()
                .map(policyMapper::toResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<PolicyResponse> getExpiringPolicies(Long requesterId, int withinDays) {
        User requester = userRepository.findById(requesterId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        java.time.LocalDate today = java.time.LocalDate.now();
        java.time.LocalDate cutoff = today.plusDays(withinDays);
        List<Policy> source = (requester.getRole() == Role.POLICYHOLDER)
                ? policyRepository.findByPolicyholderIdOrderByCreatedAtDesc(requesterId)
                : policyRepository.findAllByOrderByCreatedAtDesc();

        return source.stream()
                .filter(p -> p.getStatus() == PolicyStatus.ACTIVE)
                .filter(p -> p.getEndDate() != null && !p.getEndDate().isBefore(today) && !p.getEndDate().isAfter(cutoff))
                .map(policyMapper::toResponse)
                .toList();
    }

    @Override
    @Transactional
    public PolicyResponse linkPolicy(LinkPolicyRequest request, Long policyholderId) {
        User policyholder = userRepository.findById(policyholderId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        Policy policy = policyRepository.findByPolicyNumberIgnoreCase(request.getPolicyNumber().trim())
                .orElseThrow(() -> new ResourceNotFoundException("No policy found with that policy number"));

        if (!policy.getVehicleRegNo().equalsIgnoreCase(request.getVehicleRegNo().trim())
                || !policy.getHolderNic().equalsIgnoreCase(request.getNicNumber().trim())) {
            throw new BadRequestException("Vehicle registration number or NIC does not match policy records");
        }

        if (policy.getPolicyholder() != null && !policy.getPolicyholder().getId().equals(policyholderId)) {
            throw new ForbiddenException("This policy is already linked to another account");
        }

        policy.setPolicyholder(policyholder);
        Policy saved = policyRepository.save(policy);
        auditLogService.log("POLICY", saved.getId(), "POLICY_LINKED", policyholder, null,
                policyholder.getEmail(), "Policy linked by policyholder");

        return policyMapper.toResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public PolicyResponse getPolicyById(Long policyId, Long requesterId) {
        Policy policy = policyRepository.findById(policyId)
                .orElseThrow(() -> new ResourceNotFoundException("Policy not found"));
        User requester = userRepository.findById(requesterId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        if (requester.getRole() == Role.POLICYHOLDER
                && (policy.getPolicyholder() == null || !policy.getPolicyholder().getId().equals(requesterId))) {
            throw new ForbiddenException("You do not have access to this policy");
        }
        return policyMapper.toResponse(policy);
    }

    @Override
    @Transactional
    public PolicyResponse uploadVehiclePhoto(Long policyId, org.springframework.web.multipart.MultipartFile file, String angle, Long actorId) {
        Policy policy = policyRepository.findById(policyId)
                .orElseThrow(() -> new ResourceNotFoundException("Policy not found"));
        User actor = userRepository.findById(actorId)
                .orElseThrow(() -> new ResourceNotFoundException("Actor not found"));

        String normalizedAngle = (angle != null && !angle.isBlank()) ? angle.trim().toUpperCase() : null;
        var uploaded = cloudinaryService.uploadFile(file, "policies/" + policy.getPolicyNumber());
        String uploadedUrl = uploaded.getOrDefault("secureUrl", uploaded.get("url"));

        java.util.List<String> lines = new java.util.ArrayList<>();
        if (policy.getVehiclePhotoUrls() != null && !policy.getVehiclePhotoUrls().isBlank()) {
            for (String line : policy.getVehiclePhotoUrls().split("\\r?\\n")) {
                String trimmed = line.trim();
                if (trimmed.isBlank()) continue;
                // Replace existing photo for the same angle if specified
                if (normalizedAngle != null && trimmed.toUpperCase().startsWith(normalizedAngle + "|")) {
                    continue;
                }
                lines.add(trimmed);
            }
        }
        lines.add(normalizedAngle != null ? normalizedAngle + "|" + uploadedUrl : uploadedUrl);
        policy.setVehiclePhotoUrls(String.join("\n", lines));
        Policy saved = policyRepository.save(policy);

        auditLogService.log("POLICY", saved.getId(), "BASELINE_PHOTO_UPLOADED", actor, null,
                (normalizedAngle != null ? normalizedAngle + " — " : "") + lines.size() + " baseline photo(s)",
                "Uploaded pre-inspection baseline vehicle photo");
        return policyMapper.toResponse(saved);
    }

    @Override
    @Transactional
    public PolicyResponse removeVehiclePhoto(Long policyId, String photoUrl, Long actorId) {
        Policy policy = policyRepository.findById(policyId)
                .orElseThrow(() -> new ResourceNotFoundException("Policy not found"));
        User actor = userRepository.findById(actorId)
                .orElseThrow(() -> new ResourceNotFoundException("Actor not found"));

        String targetUrl = photoUrl != null ? photoUrl.trim() : "";
        java.util.List<String> lines = new java.util.ArrayList<>();
        if (policy.getVehiclePhotoUrls() != null && !policy.getVehiclePhotoUrls().isBlank()) {
            for (String line : policy.getVehiclePhotoUrls().split("\\r?\\n")) {
                String trimmed = line.trim();
                if (trimmed.isBlank()) continue;
                String rawUrl = trimmed.contains("|") ? trimmed.substring(trimmed.indexOf('|') + 1).trim() : trimmed;
                if (!rawUrl.equals(targetUrl) && !trimmed.equals(targetUrl)) {
                    lines.add(trimmed);
                }
            }
        }
        policy.setVehiclePhotoUrls(lines.isEmpty() ? null : String.join("\n", lines));
        Policy saved = policyRepository.save(policy);
        auditLogService.log("POLICY", saved.getId(), "BASELINE_PHOTO_REMOVED", actor, photoUrl, null,
                "Removed baseline vehicle photo");
        return policyMapper.toResponse(saved);
    }
}
