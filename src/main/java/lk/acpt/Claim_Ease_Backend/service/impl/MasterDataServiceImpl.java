package lk.acpt.Claim_Ease_Backend.service.impl;

import lk.acpt.Claim_Ease_Backend.dto.request.MasterTypeRequest;
import lk.acpt.Claim_Ease_Backend.dto.response.MasterTypeResponse;
import lk.acpt.Claim_Ease_Backend.entity.CoverTypeConfig;
import lk.acpt.Claim_Ease_Backend.entity.User;
import lk.acpt.Claim_Ease_Backend.entity.VehicleTypeConfig;
import lk.acpt.Claim_Ease_Backend.exception.DuplicateResourceException;
import lk.acpt.Claim_Ease_Backend.exception.ResourceNotFoundException;
import lk.acpt.Claim_Ease_Backend.repository.CoverTypeConfigRepository;
import lk.acpt.Claim_Ease_Backend.repository.UserRepository;
import lk.acpt.Claim_Ease_Backend.repository.VehicleTypeConfigRepository;
import lk.acpt.Claim_Ease_Backend.service.AuditLogService;
import lk.acpt.Claim_Ease_Backend.service.MasterDataService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class MasterDataServiceImpl implements MasterDataService {

    private final VehicleTypeConfigRepository vehicleTypeRepo;
    private final CoverTypeConfigRepository coverTypeRepo;
    private final UserRepository userRepository;
    private final AuditLogService auditLogService;

    @Override
    @Transactional(readOnly = true)
    public List<MasterTypeResponse> getVehicleTypes(boolean activeOnly) {
        List<VehicleTypeConfig> list = activeOnly
                ? vehicleTypeRepo.findByIsActiveTrueOrderByNameAsc()
                : vehicleTypeRepo.findAllByOrderByNameAsc();
        return list.stream().map(this::toVehicleResp).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public MasterTypeResponse getVehicleTypeById(Long id) {
        return toVehicleResp(vehicleTypeRepo.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Vehicle type not found")));
    }

    @Override
    @Transactional
    public MasterTypeResponse createVehicleType(MasterTypeRequest request, Long actorId) {
        String code = normalizeCode(request.getCode());
        if (vehicleTypeRepo.existsByCodeIgnoreCase(code)) {
            throw new DuplicateResourceException("Vehicle type code already exists: " + code);
        }
        User actor = userRepository.findById(actorId)
                .orElseThrow(() -> new ResourceNotFoundException("Actor not found"));

        VehicleTypeConfig saved = vehicleTypeRepo.save(VehicleTypeConfig.builder()
                .code(code)
                .name(request.getName().trim())
                .description(request.getDescription())
                .isActive(request.getIsActive() != null ? request.getIsActive() : true)
                .build());
        auditLogService.log("VEHICLE_TYPE", saved.getId(), "VEHICLE_TYPE_CREATED", actor, null, saved.getCode(), saved.getName());
        return toVehicleResp(saved);
    }

    @Override
    @Transactional
    public MasterTypeResponse updateVehicleType(Long id, MasterTypeRequest request, Long actorId) {
        VehicleTypeConfig entity = vehicleTypeRepo.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Vehicle type not found"));
        User actor = userRepository.findById(actorId)
                .orElseThrow(() -> new ResourceNotFoundException("Actor not found"));

        entity.setName(request.getName().trim());
        entity.setDescription(request.getDescription());
        if (request.getIsActive() != null) entity.setIsActive(request.getIsActive());

        VehicleTypeConfig saved = vehicleTypeRepo.save(entity);
        auditLogService.log("VEHICLE_TYPE", saved.getId(), "VEHICLE_TYPE_UPDATED", actor, saved.getCode(),
                saved.getName() + " (active=" + saved.getIsActive() + ")", "Updated by Admin");
        return toVehicleResp(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public List<MasterTypeResponse> getCoverTypes(boolean activeOnly) {
        List<CoverTypeConfig> list = activeOnly
                ? coverTypeRepo.findByIsActiveTrueOrderByNameAsc()
                : coverTypeRepo.findAllByOrderByNameAsc();
        return list.stream().map(this::toCoverResp).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public MasterTypeResponse getCoverTypeById(Long id) {
        return toCoverResp(coverTypeRepo.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Cover type not found")));
    }

    @Override
    @Transactional
    public MasterTypeResponse createCoverType(MasterTypeRequest request, Long actorId) {
        String code = normalizeCode(request.getCode());
        if (coverTypeRepo.existsByCodeIgnoreCase(code)) {
            throw new DuplicateResourceException("Cover type code already exists: " + code);
        }
        User actor = userRepository.findById(actorId)
                .orElseThrow(() -> new ResourceNotFoundException("Actor not found"));

        CoverTypeConfig saved = coverTypeRepo.save(CoverTypeConfig.builder()
                .code(code)
                .name(request.getName().trim())
                .description(request.getDescription())
                .isActive(request.getIsActive() != null ? request.getIsActive() : true)
                .build());
        auditLogService.log("COVER_TYPE", saved.getId(), "COVER_TYPE_CREATED", actor, null, saved.getCode(), saved.getName());
        return toCoverResp(saved);
    }

    @Override
    @Transactional
    public MasterTypeResponse updateCoverType(Long id, MasterTypeRequest request, Long actorId) {
        CoverTypeConfig entity = coverTypeRepo.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Cover type not found"));
        User actor = userRepository.findById(actorId)
                .orElseThrow(() -> new ResourceNotFoundException("Actor not found"));

        entity.setName(request.getName().trim());
        entity.setDescription(request.getDescription());
        if (request.getIsActive() != null) entity.setIsActive(request.getIsActive());

        CoverTypeConfig saved = coverTypeRepo.save(entity);
        auditLogService.log("COVER_TYPE", saved.getId(), "COVER_TYPE_UPDATED", actor, saved.getCode(),
                saved.getName() + " (active=" + saved.getIsActive() + ")", "Updated by Admin");
        return toCoverResp(saved);
    }

    private String normalizeCode(String raw) {
        return raw.trim().toUpperCase().replaceAll("\\s+", "_");
    }

    private MasterTypeResponse toVehicleResp(VehicleTypeConfig v) {
        return MasterTypeResponse.builder()
                .id(v.getId()).code(v.getCode()).name(v.getName())
                .description(v.getDescription()).isActive(v.getIsActive()).createdAt(v.getCreatedAt())
                .build();
    }

    private MasterTypeResponse toCoverResp(CoverTypeConfig c) {
        return MasterTypeResponse.builder()
                .id(c.getId()).code(c.getCode()).name(c.getName())
                .description(c.getDescription()).isActive(c.getIsActive()).createdAt(c.getCreatedAt())
                .build();
    }
}
