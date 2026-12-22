package lk.acpt.Claim_Ease_Backend.service.impl;

import lk.acpt.Claim_Ease_Backend.dto.request.CreateStaffUserRequest;
import lk.acpt.Claim_Ease_Backend.dto.response.UserResponse;
import lk.acpt.Claim_Ease_Backend.entity.Assessor;
import lk.acpt.Claim_Ease_Backend.entity.User;
import lk.acpt.Claim_Ease_Backend.entity.enums.AvailabilityStatus;
import lk.acpt.Claim_Ease_Backend.entity.enums.Role;
import lk.acpt.Claim_Ease_Backend.exception.BadRequestException;
import lk.acpt.Claim_Ease_Backend.exception.DuplicateResourceException;
import lk.acpt.Claim_Ease_Backend.exception.ResourceNotFoundException;
import lk.acpt.Claim_Ease_Backend.mapper.UserMapper;
import lk.acpt.Claim_Ease_Backend.repository.AssessorRepository;
import lk.acpt.Claim_Ease_Backend.repository.UserRepository;
import lk.acpt.Claim_Ease_Backend.service.AuditLogService;
import lk.acpt.Claim_Ease_Backend.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final AssessorRepository assessorRepository;
    private final PasswordEncoder passwordEncoder;
    private final UserMapper userMapper;
    private final AuditLogService auditLogService;

    @Override
    @Transactional(readOnly = true)
    public List<UserResponse> getAllUsers(Role role) {
        List<User> users = (role != null) ? userRepository.findByRole(role) : userRepository.findAll();
        return users.stream().map(userMapper::toResponse).toList();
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

        User user = User.builder()
                .fullName(request.getFullName().trim())
                .email(request.getEmail().trim().toLowerCase())
                .passwordHash(passwordEncoder.encode(request.getPassword()))
                .phone(request.getPhone().trim())
                .nicNumber(request.getNicNumber() != null && !request.getNicNumber().isBlank()
                        ? request.getNicNumber().trim().toUpperCase() : null)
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
