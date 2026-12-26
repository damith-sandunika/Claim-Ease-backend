package lk.acpt.Claim_Ease_Backend.service.impl;

import lk.acpt.Claim_Ease_Backend.dto.request.CreateStaffUserRequest;
import lk.acpt.Claim_Ease_Backend.dto.request.UpdateStaffUserRequest;
import lk.acpt.Claim_Ease_Backend.dto.response.*;
import lk.acpt.Claim_Ease_Backend.entity.Assessor;
import lk.acpt.Claim_Ease_Backend.entity.Claim;
import lk.acpt.Claim_Ease_Backend.entity.User;
import lk.acpt.Claim_Ease_Backend.entity.enums.AvailabilityStatus;
import lk.acpt.Claim_Ease_Backend.entity.enums.ClaimStatus;
import lk.acpt.Claim_Ease_Backend.entity.enums.Role;
import lk.acpt.Claim_Ease_Backend.exception.BadRequestException;
import lk.acpt.Claim_Ease_Backend.exception.DuplicateResourceException;
import lk.acpt.Claim_Ease_Backend.exception.ResourceNotFoundException;
import lk.acpt.Claim_Ease_Backend.mapper.AssessorMapper;
import lk.acpt.Claim_Ease_Backend.mapper.ClaimMapper;
import lk.acpt.Claim_Ease_Backend.mapper.PolicyMapper;
import lk.acpt.Claim_Ease_Backend.mapper.UserMapper;
import lk.acpt.Claim_Ease_Backend.repository.*;
import lk.acpt.Claim_Ease_Backend.service.AuditLogService;
import lk.acpt.Claim_Ease_Backend.service.SequenceGeneratorService;
import lk.acpt.Claim_Ease_Backend.service.UserService;
import lk.acpt.Claim_Ease_Backend.util.ClaimNumberGenerator;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private static final Set<Role> STAFF_ROLES = Set.of(
            Role.ADMIN, Role.CLAIMS_MANAGER, Role.CLAIMS_OFFICER, Role.ASSESSOR
    );

    private final UserRepository userRepository;
    private final AssessorRepository assessorRepository;
    private final PolicyRepository policyRepository;
    private final ClaimRepository claimRepository;
    private final AuditLogRepository auditLogRepository;
    private final PasswordEncoder passwordEncoder;
    private final UserMapper userMapper;
    private final AssessorMapper assessorMapper;
    private final PolicyMapper policyMapper;
    private final ClaimMapper claimMapper;
    private final AuditLogService auditLogService;
    private final SequenceGeneratorService sequenceGeneratorService;

    @Override
    @Transactional(readOnly = true)
    public List<UserResponse> getAllUsers(Role role) {
        List<User> users = (role != null) ? userRepository.findByRole(role) : userRepository.findAll();
        return users.stream().map(userMapper::toResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<UserResponse> getStaffUsers(Role role) {
        List<User> users = (role != null && STAFF_ROLES.contains(role))
                ? userRepository.findByRole(role)
                : userRepository.findByRoleIn(STAFF_ROLES);
        return users.stream().map(userMapper::toResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public StaffDetailResponse getStaffDetail(Long userId) {
        User u = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        AssessorResponse assessorResp = null;
        List<Claim> jobs;
        if (u.getRole() == Role.ASSESSOR) {
            Assessor a = assessorRepository.findByUserId(u.getId()).orElse(null);
            if (a != null) {
                long active = claimRepository.countByAssignedAssessorIdAndStatusIn(a.getId(), List.of(ClaimStatus.ASSESSOR_ASSIGNED));
                assessorResp = assessorMapper.toResponse(a, active);
                jobs = claimRepository.findByAssignedAssessorIdOrderByCreatedAtDesc(a.getId());
            } else {
                jobs = List.of();
            }
        } else {
            jobs = claimRepository.findByAssignedOfficerIdOrderByCreatedAtDesc(u.getId());
        }

        List<AuditLogResponse> activity = auditLogRepository.findTop50ByPerformedByIdOrderByCreatedAtDesc(u.getId())
                .stream()
                .map(log -> AuditLogResponse.builder()
                        .id(log.getId())
                        .entityType(log.getEntityType())
                        .entityId(log.getEntityId())
                        .action(log.getAction())
                        .performedById(u.getId())
                        .performedByName(log.getPerformedByName())
                        .performedRole(log.getPerformedRole())
                        .oldValue(log.getOldValue())
                        .newValue(log.getNewValue())
                        .reason(log.getReason())
                        .createdAt(log.getCreatedAt())
                        .build())
                .toList();

        return StaffDetailResponse.builder()
                .id(u.getId())
                .employeeCode(u.getEmployeeCode())
                .fullName(u.getFullName())
                .email(u.getEmail())
                .phone(u.getPhone())
                .nicNumber(u.getNicNumber())
                .address(u.getAddress())
                .profileImageUrl(u.getProfileImageUrl())
                .department(u.getDepartment())
                .designation(u.getDesignation())
                .branch(u.getBranch())
                .joinedDate(u.getJoinedDate())
                .dateOfBirth(u.getDateOfBirth())
                .emergencyContactName(u.getEmergencyContactName())
                .emergencyContactPhone(u.getEmergencyContactPhone())
                .staffNotes(u.getStaffNotes())
                .role(u.getRole())
                .isActive(u.getIsActive())
                .createdAt(u.getCreatedAt())
                .assessorProfile(assessorResp)
                .assignedJobs(jobs.stream().map(claimMapper::toSummary).toList())
                .recentActivity(activity)
                .build();
    }

    @Override
    @Transactional
    public UserResponse updateStaffUser(Long userId, UpdateStaffUserRequest request, Long actorId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        User actor = userRepository.findById(actorId)
                .orElseThrow(() -> new ResourceNotFoundException("Actor not found"));

        String oldRole = user.getRole().name();
        user.setFullName(request.getFullName().trim());
        if (request.getEmail() != null && !request.getEmail().isBlank()) {
            String newEmail = request.getEmail().trim().toLowerCase();
            if (!newEmail.equalsIgnoreCase(user.getEmail()) && userRepository.existsByEmailIgnoreCase(newEmail)) {
                throw new DuplicateResourceException("Email already registered");
            }
            user.setEmail(newEmail);
        }
        user.setPhone(request.getPhone().trim());
        user.setNicNumber(request.getNicNumber() != null && !request.getNicNumber().isBlank()
                ? request.getNicNumber().trim().toUpperCase() : null);
        user.setAddress(request.getAddress() != null && !request.getAddress().isBlank()
                ? request.getAddress().trim() : null);
        if (request.getEmployeeCode() != null && !request.getEmployeeCode().isBlank()) {
            user.setEmployeeCode(request.getEmployeeCode().trim().toUpperCase());
        } else if (user.getEmployeeCode() == null && STAFF_ROLES.contains(request.getRole())) {
            user.setEmployeeCode(sequenceGeneratorService.nextCode("EMP-", () -> userRepository.count()));
        }
        user.setDepartment(request.getDepartment() != null && !request.getDepartment().isBlank()
                ? request.getDepartment().trim() : null);
        user.setDesignation(request.getDesignation() != null && !request.getDesignation().isBlank()
                ? request.getDesignation().trim() : null);
        user.setBranch(request.getBranch() != null && !request.getBranch().isBlank()
                ? request.getBranch().trim() : null);
        user.setJoinedDate(request.getJoinedDate());
        user.setDateOfBirth(request.getDateOfBirth());
        user.setEmergencyContactName(request.getEmergencyContactName() != null && !request.getEmergencyContactName().isBlank()
                ? request.getEmergencyContactName().trim() : null);
        user.setEmergencyContactPhone(request.getEmergencyContactPhone() != null && !request.getEmergencyContactPhone().isBlank()
                ? request.getEmergencyContactPhone().trim() : null);
        user.setStaffNotes(request.getStaffNotes() != null && !request.getStaffNotes().isBlank()
                ? request.getStaffNotes().trim() : null);
        user.setRole(request.getRole());
        if (request.getIsActive() != null) {
            user.setIsActive(request.getIsActive());
        }
        if (request.getNewPassword() != null && !request.getNewPassword().isBlank()) {
            if (request.getNewPassword().length() < 6) {
                throw new BadRequestException("New password must be at least 6 characters");
            }
            user.setPasswordHash(passwordEncoder.encode(request.getNewPassword()));
        }

        User saved = userRepository.save(user);

        if (saved.getRole() == Role.ASSESSOR) {
            Assessor assessor = assessorRepository.findByUserId(saved.getId())
                    .orElseGet(() -> Assessor.builder()
                            .user(saved)
                            .district("Colombo")
                            .availabilityStatus(AvailabilityStatus.AVAILABLE)
                            .build());
            if (request.getDistrict() != null && !request.getDistrict().isBlank()) {
                assessor.setDistrict(request.getDistrict().trim());
            }
            if (request.getCurrentLat() != null) {
                assessor.setCurrentLat(request.getCurrentLat());
            }
            if (request.getCurrentLng() != null) {
                assessor.setCurrentLng(request.getCurrentLng());
            }
            if (request.getAvailabilityStatus() != null) {
                assessor.setAvailabilityStatus(request.getAvailabilityStatus());
            }
            assessorRepository.save(assessor);
        }

        auditLogService.log("USER", saved.getId(), "USER_UPDATED", actor, oldRole,
                saved.getFullName() + " (" + saved.getRole() + ")", "Updated by Admin");

        return userMapper.toResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public List<PolicyholderSummaryResponse> getPolicyholders() {
        return userRepository.findByRole(Role.POLICYHOLDER).stream()
                .map(u -> PolicyholderSummaryResponse.builder()
                        .id(u.getId())
                        .fullName(u.getFullName())
                        .email(u.getEmail())
                        .phone(u.getPhone())
                        .nicNumber(u.getNicNumber())
                        .address(u.getAddress())
                        .profileImageUrl(u.getProfileImageUrl())
                        .isActive(u.getIsActive())
                        .policyCount(policyRepository.findByPolicyholderIdOrderByCreatedAtDesc(u.getId()).size())
                        .claimCount(claimRepository.findByPolicyholderIdOrderByCreatedAtDesc(u.getId()).size())
                        .createdAt(u.getCreatedAt())
                        .build())
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public PolicyholderDetailResponse getPolicyholderDetail(Long policyholderId) {
        User u = userRepository.findById(policyholderId)
                .filter(user -> user.getRole() == Role.POLICYHOLDER)
                .orElseThrow(() -> new ResourceNotFoundException("Policyholder not found"));
        return PolicyholderDetailResponse.builder()
                .id(u.getId())
                .fullName(u.getFullName())
                .email(u.getEmail())
                .phone(u.getPhone())
                .nicNumber(u.getNicNumber())
                .address(u.getAddress())
                .profileImageUrl(u.getProfileImageUrl())
                .isActive(u.getIsActive())
                .createdAt(u.getCreatedAt())
                .policies(policyRepository.findByPolicyholderIdOrderByCreatedAtDesc(u.getId()).stream()
                        .map(policyMapper::toResponse).toList())
                .claims(claimRepository.findByPolicyholderIdOrderByCreatedAtDesc(u.getId()).stream()
                        .map(claimMapper::toSummary).toList())
                .build();
    }

    @Override
    @Transactional
    public UserResponse createStaffUser(CreateStaffUserRequest request, Long actorId) {
        if (request.getRole() == Role.GARAGE) {
            throw new BadRequestException("Use the Garage Management endpoint to create garage accounts");
        }
        if (userRepository.existsByEmailIgnoreCase(request.getEmail().trim())) {
            throw new DuplicateResourceException("Email already registered");
        }
        if (request.getNicNumber() != null && !request.getNicNumber().isBlank()
                && userRepository.existsByNicNumberIgnoreCase(request.getNicNumber().trim())) {
            throw new DuplicateResourceException("NIC number already registered");
        }

        User actor = userRepository.findById(actorId)
                .orElseThrow(() -> new ResourceNotFoundException("Actor user not found"));

        String empCode = null;
        if (STAFF_ROLES.contains(request.getRole())) {
            empCode = (request.getEmployeeCode() != null && !request.getEmployeeCode().isBlank())
                    ? request.getEmployeeCode().trim().toUpperCase()
                    : sequenceGeneratorService.nextCode("EMP-", () -> userRepository.count());
        }

        User user = User.builder()
                .employeeCode(empCode)
                .fullName(request.getFullName().trim())
                .email(request.getEmail().trim().toLowerCase())
                .passwordHash(passwordEncoder.encode(request.getPassword()))
                .phone(request.getPhone().trim())
                .nicNumber(request.getNicNumber() != null && !request.getNicNumber().isBlank()
                        ? request.getNicNumber().trim().toUpperCase() : null)
                .address(request.getAddress() != null && !request.getAddress().isBlank()
                        ? request.getAddress().trim() : null)
                .department(request.getDepartment() != null && !request.getDepartment().isBlank()
                        ? request.getDepartment().trim() : null)
                .designation(request.getDesignation() != null && !request.getDesignation().isBlank()
                        ? request.getDesignation().trim() : null)
                .branch(request.getBranch() != null && !request.getBranch().isBlank()
                        ? request.getBranch().trim() : null)
                .joinedDate(request.getJoinedDate())
                .dateOfBirth(request.getDateOfBirth())
                .emergencyContactName(request.getEmergencyContactName() != null && !request.getEmergencyContactName().isBlank()
                        ? request.getEmergencyContactName().trim() : null)
                .emergencyContactPhone(request.getEmergencyContactPhone() != null && !request.getEmergencyContactPhone().isBlank()
                        ? request.getEmergencyContactPhone().trim() : null)
                .staffNotes(request.getStaffNotes() != null && !request.getStaffNotes().isBlank()
                        ? request.getStaffNotes().trim() : null)
                .role(request.getRole())
                .isActive(true)
                .build();

        User saved = userRepository.save(user);

        if (request.getRole() == Role.ASSESSOR) {
            String district = (request.getDistrict() != null && !request.getDistrict().isBlank())
                    ? request.getDistrict().trim() : "Colombo";
            Assessor assessor = Assessor.builder()
                    .user(saved)
                    .district(district)
                    .currentLat(request.getCurrentLat())
                    .currentLng(request.getCurrentLng())
                    .availabilityStatus(AvailabilityStatus.AVAILABLE)
                    .build();
            assessorRepository.save(assessor);
        }

        auditLogService.log("USER", saved.getId(), "USER_CREATED", actor, null,
                saved.getEmail() + " (" + saved.getRole() + ")", "Created by Admin");

        return userMapper.toResponse(saved);
    }

    @Override
    @Transactional
    public UserResponse updateUserStatus(Long userId, boolean active, Long actorId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        User actor = userRepository.findById(actorId)
                .orElseThrow(() -> new ResourceNotFoundException("Actor not found"));

        String oldVal = String.valueOf(user.getIsActive());
        user.setIsActive(active);
        User saved = userRepository.save(user);

        auditLogService.log("USER", saved.getId(), "USER_STATUS_CHANGED", actor, oldVal,
                String.valueOf(active), active ? "Account activated" : "Account deactivated");

        return userMapper.toResponse(saved);
    }
}
