package lk.acpt.Claim_Ease_Backend.service.impl;

import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;
import lk.acpt.Claim_Ease_Backend.exception.FileUploadException;
import lk.acpt.Claim_Ease_Backend.service.CloudinaryService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class CloudinaryServiceImpl implements CloudinaryService {

    private static final Set<String> ALLOWED_CONTENT_TYPES = Set.of(
            "image/jpeg", "image/jpg", "image/png", "image/webp", "application/pdf"
    );
    private static final long MAX_SIZE_BYTES = 10L * 1024L * 1024L;

    private final Cloudinary cloudinary;

    @Value("${cloudinary.cloud-name:}")
    private String cloudName;

    @Value("${app.upload.dir:uploads}")
    private String uploadDir;

    @Value("${app.base-url:http://localhost:8080}")
    private String appBaseUrl;

    @Override
    @SuppressWarnings("unchecked")
    public Map<String, String> uploadFile(MultipartFile file, String folder) {
        if (file == null || file.isEmpty()) {
            throw new FileUploadException("Uploaded file cannot be empty");
        }
        if (file.getSize() > MAX_SIZE_BYTES) {
            throw new FileUploadException("File size exceeds 10 MB limit");
        }
        String contentType = file.getContentType();
        if (contentType == null || !ALLOWED_CONTENT_TYPES.contains(contentType.toLowerCase())) {
            throw new FileUploadException("Unsupported file type. Allowed: JPG, JPEG, PNG, WEBP, PDF");
        }

        // Local disk storage fallback when Cloudinary credentials are not configured yet
        if (cloudName == null || cloudName.isBlank()) {
            return saveLocally(file, folder);
        }

        try {
            Map<String, Object> result = cloudinary.uploader().upload(
                    file.getBytes(),
                    ObjectUtils.asMap(
                            "folder", "claimease/" + folder,
                            "resource_type", "auto"
                    )
            );
            String secureUrl = String.valueOf(result.get("secure_url"));
            return Map.of(
                    "publicId", String.valueOf(result.get("public_id")),
                    "secureUrl", secureUrl,
                    "url", secureUrl
            );
        } catch (IOException ex) {
            throw new FileUploadException("Failed to upload file to Cloudinary", ex);
        }
    }

    private Map<String, String> saveLocally(MultipartFile file, String folder) {
        try {
            String safeFolder = (folder == null || folder.isBlank())
                    ? "general"
                    : folder.replaceAll("[^a-zA-Z0-9/_-]", "_");
            String originalName = file.getOriginalFilename() != null ? file.getOriginalFilename() : "file";
            String safeName = originalName.replaceAll("[^a-zA-Z0-9._-]", "_");
            String uniqueName = UUID.randomUUID().toString().substring(0, 8) + "_" + safeName;

            Path targetDir = Paths.get(uploadDir, safeFolder).toAbsolutePath().normalize();
            Files.createDirectories(targetDir);

            Path targetFile = targetDir.resolve(uniqueName);
            Files.copy(file.getInputStream(), targetFile, StandardCopyOption.REPLACE_EXISTING);

            String relativePath = safeFolder + "/" + uniqueName;
            String baseUrl = resolveBackendOrigin();
            String publicUrl = baseUrl + "/uploads/" + relativePath;

            log.info("Saved uploaded file locally: {} -> {}", targetFile, publicUrl);
            return Map.of(
                    "publicId", "local/" + relativePath,
                    "secureUrl", publicUrl,
                    "url", publicUrl
            );
        } catch (IOException ex) {
            throw new FileUploadException("Failed to save uploaded file locally", ex);
        }
    }

    private String resolveBackendOrigin() {
        try {
            String origin = ServletUriComponentsBuilder.fromCurrentContextPath().build().toUriString();
            if (origin != null && !origin.isBlank()) {
                // Azure App Service terminates TLS at the gateway and forwards http internally
                if (origin.startsWith("http://") && origin.contains("azurewebsites.net")) {
                    origin = "https://" + origin.substring("http://".length());
                }
                return origin.endsWith("/") ? origin.substring(0, origin.length() - 1) : origin;
            }
        } catch (Exception ignored) {
            // fallback outside request context
        }
        return appBaseUrl.endsWith("/") ? appBaseUrl.substring(0, appBaseUrl.length() - 1) : appBaseUrl;
    }
}
