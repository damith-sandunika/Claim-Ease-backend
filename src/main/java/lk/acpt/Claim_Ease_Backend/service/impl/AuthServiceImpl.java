package lk.acpt.Claim_Ease_Backend.service.impl;

import lk.acpt.Claim_Ease_Backend.dto.request.ForgotPasswordRequest;
import lk.acpt.Claim_Ease_Backend.dto.request.LoginRequest;
import lk.acpt.Claim_Ease_Backend.dto.request.RegisterRequest;
import lk.acpt.Claim_Ease_Backend.dto.request.ResetPasswordRequest;
import lk.acpt.Claim_Ease_Backend.dto.response.AuthResponse;
import lk.acpt.Claim_Ease_Backend.dto.response.UserResponse;
import lk.acpt.Claim_Ease_Backend.entity.PasswordResetToken;
import lk.acpt.Claim_Ease_Backend.entity.Policy;
import lk.acpt.Claim_Ease_Backend.entity.User;
import lk.acpt.Claim_Ease_Backend.entity.enums.Role;
import lk.acpt.Claim_Ease_Backend.event.ExternalNotificationEvent;
import lk.acpt.Claim_Ease_Backend.exception.BadRequestException;
import lk.acpt.Claim_Ease_Backend.exception.DuplicateResourceException;
import lk.acpt.Claim_Ease_Backend.exception.ResourceNotFoundException;
import lk.acpt.Claim_Ease_Backend.mapper.UserMapper;
import lk.acpt.Claim_Ease_Backend.repository.PasswordResetTokenRepository;
import lk.acpt.Claim_Ease_Backend.repository.PolicyRepository;
import lk.acpt.Claim_Ease_Backend.repository.UserRepository;
import lk.acpt.Claim_Ease_Backend.security.CustomUserDetails;
import lk.acpt.Claim_Ease_Backend.security.JwtUtil;
import lk.acpt.Claim_Ease_Backend.service.AuditLogService;
import lk.acpt.Claim_Ease_Backend.service.AuthService;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private final UserRepository userRepository;
    private final PolicyRepository policyRepository;
    private final PasswordResetTokenRepository resetTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtUtil jwtUtil;
    private final UserMapper userMapper;
    private final AuditLogService auditLogService;
    private final ApplicationEventPublisher eventPublisher;

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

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

    @Override
    @Transactional
    public String requestPasswordReset(ForgotPasswordRequest request) {
        String channel = request.getChannel().trim().toUpperCase();
        if (!"EMAIL".equals(channel) && !"SMS".equals(channel)) {
            throw new BadRequestException("Channel must be EMAIL or SMS");
        }
        User user = resolveUserByChannel(channel, request.getIdentifier().trim())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "EMAIL".equals(channel)
                                ? "No ClaimEase account found with that email address"
                                : "No ClaimEase account found with that mobile number"
                ));

        if (!Boolean.TRUE.equals(user.getIsActive())) {
            throw new BadRequestException("This account is currently deactivated. Contact administrator.");
        }

        String otp = String.format("%06d", SECURE_RANDOM.nextInt(1_000_000));
        String target = "EMAIL".equals(channel) ? user.getEmail() : user.getPhone();

        PasswordResetToken token = PasswordResetToken.builder()
                .user(user)
                .otpCode(otp)
                .channel(channel)
                .target(target)
                .expiresAt(Instant.now().plus(15, ChronoUnit.MINUTES))
                .used(false)
                .build();
        resetTokenRepository.save(token);

        String smsText = "ClaimEase: Your password reset code is " + otp + ". Valid for 15 minutes. Do not share this code.";
        String emailSubject = "Password Reset Verification Code";
        String emailBody = "Dear " + user.getFullName() + ",\n\n"
                + "Your ClaimEase password reset verification code is: " + otp + "\n"
                + "This code is valid for 15 minutes. If you did not request a password reset, please ignore this message.\n\n"
                + "ClaimEase Team";

        eventPublisher.publishEvent(ExternalNotificationEvent.builder()
                .recipient(user)
                .claim(null)
                .eventCode("PASSWORD_RESET_OTP")
                .sendEmail("EMAIL".equals(channel))
                .emailSubject("EMAIL".equals(channel) ? emailSubject : null)
                .emailBody("EMAIL".equals(channel) ? emailBody : null)
                .sendSms("SMS".equals(channel))
                .smsBody("SMS".equals(channel) ? smsText : null)
                .build());

        auditLogService.log("USER", user.getId(), "PASSWORD_RESET_REQUESTED", user, null, channel,
                "OTP sent via " + channel);

        return "EMAIL".equals(channel)
                ? "A 6-digit verification code has been sent to your email address."
                : "A 6-digit verification code has been sent via SMS to your mobile number.";
    }

    @Override
    @Transactional
    public void resetPassword(ResetPasswordRequest request) {
        String channel = request.getChannel().trim().toUpperCase();
        User user = resolveUserByChannel(channel, request.getIdentifier().trim())
                .orElseThrow(() -> new ResourceNotFoundException("Account not found"));

        PasswordResetToken token = resetTokenRepository
                .findTopByUserIdAndUsedFalseOrderByCreatedAtDesc(user.getId())
                .orElseThrow(() -> new BadRequestException("No active reset code found. Please request a new code."));

        if (token.getExpiresAt().isBefore(Instant.now())) {
            throw new BadRequestException("Verification code has expired. Please request a new code.");
        }
        if (!token.getOtpCode().equals(request.getOtp().trim())) {
            throw new BadRequestException("Invalid verification code. Please check and try again.");
        }

        token.setUsed(true);
        resetTokenRepository.save(token);

        user.setPasswordHash(passwordEncoder.encode(request.getNewPassword()));
        userRepository.save(user);

        auditLogService.log("USER", user.getId(), "PASSWORD_RESET_COMPLETED", user, null, channel,
                "Password reset verified via " + channel + " OTP");
    }

    private Optional<User> resolveUserByChannel(String channel, String identifier) {
        if ("EMAIL".equals(channel)) {
            return userRepository.findByEmailIgnoreCase(identifier);
        }
        // Match Sri Lankan mobile numbers regardless of +94, 94, or 0 prefix
        Optional<User> direct = userRepository.findByPhone(identifier);
        if (direct.isPresent()) return direct;

        String digits = identifier.replaceAll("[^0-9]", "");
        String normalized94 = digits.startsWith("0") && digits.length() == 10
                ? "94" + digits.substring(1)
                : digits;
        String local0 = normalized94.startsWith("94") && normalized94.length() == 11
                ? "0" + normalized94.substring(2)
                : digits;

        return userRepository.findByPhone("+" + normalized94)
                .or(() -> userRepository.findByPhone(normalized94))
                .or(() -> userRepository.findByPhone(local0));
    }
}
