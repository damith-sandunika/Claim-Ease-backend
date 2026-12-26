package lk.acpt.Claim_Ease_Backend.controller;

import lk.acpt.Claim_Ease_Backend.dto.common.ApiResponse;
import lk.acpt.Claim_Ease_Backend.dto.response.UserResponse;
import lk.acpt.Claim_Ease_Backend.entity.User;
import lk.acpt.Claim_Ease_Backend.exception.ResourceNotFoundException;
import lk.acpt.Claim_Ease_Backend.mapper.UserMapper;
import lk.acpt.Claim_Ease_Backend.repository.UserRepository;
import lk.acpt.Claim_Ease_Backend.security.CustomUserDetails;
import lk.acpt.Claim_Ease_Backend.service.AuditLogService;
import lk.acpt.Claim_Ease_Backend.service.CloudinaryService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class UserAvatarController {

    private final UserRepository userRepository;
    private final CloudinaryService cloudinaryService;
    private final UserMapper userMapper;
    private final AuditLogService auditLogService;

    @PostMapping("/users/me/avatar")
    @Transactional
    public ResponseEntity<ApiResponse<UserResponse>> uploadMyAvatar(
            @RequestParam("file") MultipartFile file,
            @AuthenticationPrincipal CustomUserDetails principal
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                "Profile photo updated",
                saveAvatar(principal.getId(), file, principal.getId())
        ));
    }

    @PostMapping("/admin/users/{id}/avatar")
    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public ResponseEntity<ApiResponse<UserResponse>> uploadUserAvatar(
            @PathVariable Long id,
            @RequestParam("file") MultipartFile file,
            @AuthenticationPrincipal CustomUserDetails actor
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                "User profile photo updated",
                saveAvatar(id, file, actor.getId())
        ));
    }

    private UserResponse saveAvatar(Long targetUserId, MultipartFile file, Long actorId) {
        User target = userRepository.findById(targetUserId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        User actor = userRepository.findById(actorId).orElse(target);

        var uploaded = cloudinaryService.uploadFile(file, "avatars/user-" + target.getId());
        String url = uploaded.getOrDefault("secureUrl", uploaded.get("url"));
        target.setProfileImageUrl(url);
        User saved = userRepository.save(target);

        auditLogService.log("USER", saved.getId(), "AVATAR_UPDATED", actor, null, url, "Profile image uploaded");
        return userMapper.toResponse(saved);
    }
}
