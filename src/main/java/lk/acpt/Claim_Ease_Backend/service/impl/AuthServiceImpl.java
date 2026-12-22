package lk.acpt.Claim_Ease_Backend.service.impl;

import lk.acpt.Claim_Ease_Backend.dto.request.LoginRequest;
import lk.acpt.Claim_Ease_Backend.dto.request.RegisterRequest;
import lk.acpt.Claim_Ease_Backend.dto.response.AuthResponse;
import lk.acpt.Claim_Ease_Backend.dto.response.UserResponse;
import lk.acpt.Claim_Ease_Backend.entity.Policy;
import lk.acpt.Claim_Ease_Backend.entity.User;
import lk.acpt.Claim_Ease_Backend.entity.enums.Role;
import lk.acpt.Claim_Ease_Backend.exception.DuplicateResourceException;
import lk.acpt.Claim_Ease_Backend.exception.ResourceNotFoundException;
import lk.acpt.Claim_Ease_Backend.mapper.UserMapper;
import lk.acpt.Claim_Ease_Backend.repository.PolicyRepository;
import lk.acpt.Claim_Ease_Backend.repository.UserRepository;
import lk.acpt.Claim_Ease_Backend.security.CustomUserDetails;
import lk.acpt.Claim_Ease_Backend.security.JwtUtil;
import lk.acpt.Claim_Ease_Backend.service.AuditLogService;
import lk.acpt.Claim_Ease_Backend.service.AuthService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private final UserRepository userRepository;
    private final PolicyRepository policyRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtUtil jwtUtil;
    private final UserMapper userMapper;
    private final AuditLogService auditLogService;

    @Override
    @Transactional
    public AuthResponse register(RegisterRequest request) {
        if (userRepository.existsByEmailIgnoreCase(request.getEmail().trim())) {
            throw new DuplicateResourceException("An account with this email already exists");
        }
        if (userRepository.existsByNicNumberIgnoreCase(request.getNicNumber().trim())) {
            throw new DuplicateResourceException("An account with this NIC number already exists");
        }

        User user = User.builder()
                .fullName(request.getFullName().trim())
                .email(request.getEmail().trim().toLowerCase())
                .passwordHash(passwordEncoder.encode(request.getPassword()))
                .phone(request.getPhone().trim())
                .nicNumber(request.getNicNumber().trim().toUpperCase())
                .role(Role.POLICYHOLDER)
                .isActive(true)
                .build();

        User saved = userRepository.save(user);

        // Automatically link any pre-existing policies matching the policyholder's NIC
        List<Policy> matchingPolicies = policyRepository.findByHolderNicIgnoreCase(saved.getNicNumber());
        for (Policy p : matchingPolicies) {
            if (p.getPolicyholder() == null) {
                p.setPolicyholder(saved);
                policyRepository.save(p);
            }
        }

        auditLogService.log("USER", saved.getId(), "POLICYHOLDER_REGISTERED", saved, null, saved.getEmail(), "Self registration");

        CustomUserDetails details = new CustomUserDetails(saved);
        String token = jwtUtil.generateToken(details);
        return AuthResponse.builder()
                .token(token)
                .user(userMapper.toResponse(saved))
                .build();
    }

    @Override
    public AuthResponse login(LoginRequest request) {
        Authentication auth = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.getEmail().trim().toLowerCase(), request.getPassword())
        );
        CustomUserDetails details = (CustomUserDetails) auth.getPrincipal();
        String token = jwtUtil.generateToken(details);
        User user = userRepository.findById(details.getId())
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        return AuthResponse.builder()
                .token(token)
                .user(userMapper.toResponse(user))
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public UserResponse getCurrentUser(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        return userMapper.toResponse(user);
    }
}
