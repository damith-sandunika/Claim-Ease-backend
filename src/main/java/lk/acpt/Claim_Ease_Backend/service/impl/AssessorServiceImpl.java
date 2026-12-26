package lk.acpt.Claim_Ease_Backend.service.impl;

import lk.acpt.Claim_Ease_Backend.dto.request.UpdateAssessorStatusRequest;
import lk.acpt.Claim_Ease_Backend.dto.response.AssessorResponse;
import lk.acpt.Claim_Ease_Backend.entity.Assessor;
import lk.acpt.Claim_Ease_Backend.entity.enums.AvailabilityStatus;
import lk.acpt.Claim_Ease_Backend.entity.enums.ClaimStatus;
import lk.acpt.Claim_Ease_Backend.exception.ResourceNotFoundException;
import lk.acpt.Claim_Ease_Backend.mapper.AssessorMapper;
import lk.acpt.Claim_Ease_Backend.repository.AssessorRepository;
import lk.acpt.Claim_Ease_Backend.repository.ClaimRepository;
import lk.acpt.Claim_Ease_Backend.service.AssessorService;
import lk.acpt.Claim_Ease_Backend.service.SystemSettingService;
import lk.acpt.Claim_Ease_Backend.util.HaversineUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class AssessorServiceImpl implements AssessorService {

    private static final List<ClaimStatus> ACTIVE_ASSESSOR_STATUSES = List.of(ClaimStatus.ASSESSOR_ASSIGNED);
    private static final double MAX_GPS_RADIUS_KM = 100.0;

    private final AssessorRepository assessorRepository;
    private final ClaimRepository claimRepository;
    private final AssessorMapper assessorMapper;
    private final SystemSettingService settingService;

    @Override
    @Transactional(readOnly = true)
    public List<AssessorResponse> getAllAssessors() {
        return assessorRepository.findAllWithUser().stream()
                .map(a -> assessorMapper.toResponse(
                        a,
                        claimRepository.countByAssignedAssessorIdAndStatusIn(a.getId(), ACTIVE_ASSESSOR_STATUSES)
                ))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public AssessorResponse getMyAssessorProfile(Long userId) {
        Assessor assessor = assessorRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Assessor profile not found"));
        long active = claimRepository.countByAssignedAssessorIdAndStatusIn(assessor.getId(), ACTIVE_ASSESSOR_STATUSES);
        return assessorMapper.toResponse(assessor, active);
    }

    @Override
    @Transactional
    public AssessorResponse updateMyStatus(Long userId, UpdateAssessorStatusRequest request) {
        Assessor assessor = assessorRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Assessor profile not found"));

        assessor.setAvailabilityStatus(request.getAvailabilityStatus());
        if (request.getDistrict() != null && !request.getDistrict().isBlank()) {
            assessor.setDistrict(request.getDistrict().trim());
        }
        if (request.getCurrentLat() != null) {
            assessor.setCurrentLat(request.getCurrentLat());
        }
        if (request.getCurrentLng() != null) {
            assessor.setCurrentLng(request.getCurrentLng());
        }

        Assessor saved = assessorRepository.save(assessor);
        long active = claimRepository.countByAssignedAssessorIdAndStatusIn(saved.getId(), ACTIVE_ASSESSOR_STATUSES);
        return assessorMapper.toResponse(saved, active);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Assessor> findNearestAvailableAssessor(Double accidentLat, Double accidentLng, String district) {
        List<Assessor> available = assessorRepository.findAvailableActiveAssessors(AvailabilityStatus.AVAILABLE);
        if (available.isEmpty()) {
            return Optional.empty();
        }

        // Primary: GPS Haversine nearest assessor within configured radius
        double maxRadiusKm = settingService.getDouble("assessor_max_gps_radius_km", MAX_GPS_RADIUS_KM);
        if (accidentLat != null && accidentLng != null) {
            Optional<Assessor> nearestByGps = available.stream()
                    .filter(a -> a.getCurrentLat() != null && a.getCurrentLng() != null)
                    .filter(a -> HaversineUtil.distanceKm(accidentLat, accidentLng, a.getCurrentLat(), a.getCurrentLng()) <= maxRadiusKm)
                    .min(Comparator
                            .comparingDouble((Assessor a) -> HaversineUtil.distanceKm(accidentLat, accidentLng, a.getCurrentLat(), a.getCurrentLng()))
                            .thenComparingLong(a -> claimRepository.countByAssignedAssessorIdAndStatusIn(a.getId(), ACTIVE_ASSESSOR_STATUSES)));
            if (nearestByGps.isPresent()) {
                return nearestByGps;
            }
        }

        // Fallback: Sri Lankan District matching (fewest active cases first)
        if (district != null && !district.isBlank()) {
            Optional<Assessor> byDistrict = available.stream()
                    .filter(a -> district.equalsIgnoreCase(a.getDistrict()))
                    .min(Comparator.comparingLong(a -> claimRepository.countByAssignedAssessorIdAndStatusIn(a.getId(), ACTIVE_ASSESSOR_STATUSES)));
            if (byDistrict.isPresent()) {
                return byDistrict;
            }
        }

        // Last resort: any available assessor with fewest active cases
        return available.stream()
                .min(Comparator.comparingLong(a -> claimRepository.countByAssignedAssessorIdAndStatusIn(a.getId(), ACTIVE_ASSESSOR_STATUSES)));
    }
}
