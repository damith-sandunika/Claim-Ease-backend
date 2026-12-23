package lk.acpt.Claim_Ease_Backend.service.impl;

import lk.acpt.Claim_Ease_Backend.dto.request.CreateGarageRequest;
import lk.acpt.Claim_Ease_Backend.dto.request.UpdateGarageRequest;
import lk.acpt.Claim_Ease_Backend.dto.response.FinalBillResponse;
import lk.acpt.Claim_Ease_Backend.dto.response.GarageDetailResponse;
import lk.acpt.Claim_Ease_Backend.dto.response.GarageEstimateResponse;
import lk.acpt.Claim_Ease_Backend.dto.response.GarageResponse;
import lk.acpt.Claim_Ease_Backend.entity.FinalBill;
import lk.acpt.Claim_Ease_Backend.entity.Garage;
import lk.acpt.Claim_Ease_Backend.entity.GarageEstimate;
import lk.acpt.Claim_Ease_Backend.entity.User;
import lk.acpt.Claim_Ease_Backend.entity.enums.EstimateStatus;
import lk.acpt.Claim_Ease_Backend.entity.enums.Role;
import lk.acpt.Claim_Ease_Backend.exception.BadRequestException;
import lk.acpt.Claim_Ease_Backend.exception.DuplicateResourceException;
import lk.acpt.Claim_Ease_Backend.exception.ResourceNotFoundException;
import lk.acpt.Claim_Ease_Backend.mapper.EstimateMapper;
import lk.acpt.Claim_Ease_Backend.mapper.GarageMapper;
import lk.acpt.Claim_Ease_Backend.repository.FinalBillRepository;
import lk.acpt.Claim_Ease_Backend.repository.GarageEstimateRepository;
import lk.acpt.Claim_Ease_Backend.repository.GarageRepository;
import lk.acpt.Claim_Ease_Backend.repository.UserRepository;
import lk.acpt.Claim_Ease_Backend.service.AuditLogService;
import lk.acpt.Claim_Ease_Backend.service.GarageService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
@RequiredArgsConstructor
public class GarageServiceImpl implements GarageService {

    private final GarageRepository garageRepository;
    private final UserRepository userRepository;
    private final GarageEstimateRepository estimateRepository;
    private final FinalBillRepository finalBillRepository;
    private final PasswordEncoder passwordEncoder;
    private final GarageMapper garageMapper;
    private final EstimateMapper estimateMapper;
    private final AuditLogService auditLogService;

    @Override
    @Transactional(readOnly = true)
    public List<GarageResponse> getAllGarages(String district, Boolean approvedOnly) {
        return garageRepository.findAllWithUser().stream()
                .filter(g -> district == null || district.isBlank() || district.equalsIgnoreCase(g.getDistrict()))
                .filter(g -> !Boolean.TRUE.equals(approvedOnly) || Boolean.TRUE.equals(g.getIsApproved()))
                .map(garageMapper::toResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public GarageDetailResponse getGarageDetail(Long garageId) {
        Garage g = garageRepository.findById(garageId)
                .orElseThrow(() -> new ResourceNotFoundException("Garage not found"));
        User u = g.getUser();

        List<GarageEstimate> estEntities = estimateRepository.findByGarageIdOrderByRequestedAtDesc(g.getId());
        List<GarageEstimateResponse> estimates = estEntities.stream().map(estimateMapper::toResponse).toList();

        List<FinalBill> billEntities = finalBillRepository.findByGarageIdOrderBySubmittedAtDesc(g.getId());
        List<FinalBillResponse> bills = billEntities.stream().map(estimateMapper::toFinalBillResponse).toList();

        int awarded = (int) estEntities.stream().filter(e -> e.getStatus() == EstimateStatus.SELECTED).count();
        BigDecimal totalBilled = billEntities.stream()
                .map(FinalBill::getFinalAmount)
                .filter(a -> a != null)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return GarageDetailResponse.builder()
                .id(g.getId())
                .userId(u != null ? u.getId() : null)
                .name(g.getName())
                .registrationNo(g.getRegistrationNo())
                .district(g.getDistrict())
                .address(g.getAddress())
                .latitude(g.getLatitude())
                .longitude(g.getLongitude())
                .contactPhone(g.getContactPhone())
                .email(u != null ? u.getEmail() : null)
                .isApproved(g.getIsApproved())
                .accountActive(u != null ? u.getIsActive() : true)
                .createdAt(u != null ? u.getCreatedAt() : null)
                .totalEstimateRequests(estimates.size())
                .awardedJobsCount(awarded)
                .completedBillsCount(bills.size())
                .totalBilledAmount(totalBilled)
                .estimates(estimates)
                .finalBills(bills)
                .build();
    }

    @Override
    @Transactional
    public GarageResponse updateGarage(Long garageId, UpdateGarageRequest request, Long actorId) {
        Garage garage = garageRepository.findById(garageId)
                .orElseThrow(() -> new ResourceNotFoundException("Garage not found"));
        User actor = userRepository.findById(actorId)
                .orElseThrow(() -> new ResourceNotFoundException("Actor not found"));

        String newReg = request.getRegistrationNo().trim().toUpperCase();
        if (!newReg.equalsIgnoreCase(garage.getRegistrationNo())
                && garageRepository.existsByRegistrationNoIgnoreCase(newReg)) {
            throw new DuplicateResourceException("Garage registration number already exists");
        }

        garage.setName(request.getName().trim());
        garage.setRegistrationNo(newReg);
        garage.setDistrict(request.getDistrict().trim());
        garage.setAddress(request.getAddress().trim());
        garage.setContactPhone(request.getContactPhone().trim());
        garage.setLatitude(request.getLatitude());
        garage.setLongitude(request.getLongitude());
        if (request.getIsApproved() != null) {
            garage.setIsApproved(request.getIsApproved());
        }

        User garageUser = garage.getUser();
        if (garageUser != null) {
            garageUser.setFullName(request.getName().trim());
            garageUser.setPhone(request.getContactPhone().trim());
            if (request.getEmail() != null && !request.getEmail().isBlank()) {
                String newEmail = request.getEmail().trim().toLowerCase();
                if (!newEmail.equalsIgnoreCase(garageUser.getEmail())
                        && userRepository.existsByEmailIgnoreCase(newEmail)) {
                    throw new DuplicateResourceException("Email already registered");
                }
                garageUser.setEmail(newEmail);
            }
            if (request.getAccountActive() != null) {
                garageUser.setIsActive(request.getAccountActive());
            }
            if (request.getNewPassword() != null && !request.getNewPassword().isBlank()) {
                if (request.getNewPassword().length() < 6) {
                    throw new BadRequestException("New password must be at least 6 characters");
                }
                garageUser.setPasswordHash(passwordEncoder.encode(request.getNewPassword()));
            }
            userRepository.save(garageUser);
        }

        Garage saved = garageRepository.save(garage);
        auditLogService.log("GARAGE", saved.getId(), "GARAGE_UPDATED", actor, null,
                saved.getName() + " (" + saved.getDistrict() + ")", "Updated by Admin");

        return garageMapper.toResponse(saved);
    }

    @Override
    @Transactional
    public GarageResponse createGarage(CreateGarageRequest request, Long actorId) {
        if (userRepository.existsByEmailIgnoreCase(request.getEmail().trim())) {
            throw new DuplicateResourceException("Email already registered");
        }
        if (garageRepository.existsByRegistrationNoIgnoreCase(request.getRegistrationNo().trim())) {
            throw new DuplicateResourceException("Garage registration number already exists");
        }
        User actor = userRepository.findById(actorId)
                .orElseThrow(() -> new ResourceNotFoundException("Actor not found"));

        User garageUser = User.builder()
                .fullName(request.getName().trim())
                .email(request.getEmail().trim().toLowerCase())
                .passwordHash(passwordEncoder.encode(request.getPassword()))
                .phone(request.getContactPhone().trim())
                .role(Role.GARAGE)
                .isActive(true)
                .build();
        User savedUser = userRepository.save(garageUser);

        Garage garage = Garage.builder()
                .user(savedUser)
                .name(request.getName().trim())
                .registrationNo(request.getRegistrationNo().trim().toUpperCase())
                .district(request.getDistrict().trim())
                .address(request.getAddress().trim())
                .latitude(request.getLatitude())
                .longitude(request.getLongitude())
                .contactPhone(request.getContactPhone().trim())
                .isApproved(true)
                .build();
        Garage savedGarage = garageRepository.save(garage);

        auditLogService.log("GARAGE", savedGarage.getId(), "GARAGE_CREATED", actor, null,
                savedGarage.getName() + " (" + savedGarage.getDistrict() + ")", "Registered by Admin");

        return garageMapper.toResponse(savedGarage);
    }

    @Override
    @Transactional
    public GarageResponse updateApproval(Long garageId, boolean approved, Long actorId) {
        Garage garage = garageRepository.findById(garageId)
                .orElseThrow(() -> new ResourceNotFoundException("Garage not found"));
        User actor = userRepository.findById(actorId)
                .orElseThrow(() -> new ResourceNotFoundException("Actor not found"));

        String oldVal = String.valueOf(garage.getIsApproved());
        garage.setIsApproved(approved);
        Garage saved = garageRepository.save(garage);

        auditLogService.log("GARAGE", saved.getId(), "GARAGE_APPROVAL_UPDATED", actor, oldVal,
                String.valueOf(approved), approved ? "Garage approved" : "Garage suspended");

        return garageMapper.toResponse(saved);
    }
}
