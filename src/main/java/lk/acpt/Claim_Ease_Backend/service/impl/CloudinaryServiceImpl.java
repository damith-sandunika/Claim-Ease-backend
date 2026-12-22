package lk.acpt.Claim_Ease_Backend.service.impl;

import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;
import lk.acpt.Claim_Ease_Backend.exception.FileUploadException;
import lk.acpt.Claim_Ease_Backend.service.CloudinaryService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Map;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class CloudinaryServiceImpl implements CloudinaryService {

    private static final Set<String> ALLOWED_CONTENT_TYPES = Set.of(
            "image/jpeg", "image/png", "image/webp", "application/pdf"
    );
    private static final long MAX_SIZE_BYTES = 10L * 1024L * 1024L;

    private final Cloudinary cloudinary;

    @Value("${cloudinary.cloud-name:}")
    private String cloudName;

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
        if (contentType == null || !ALLOWED_CONTENT_TYPES.contains(contentType)) {
            throw new FileUploadException("Unsupported file type. Allowed: JPEG, PNG, WEBP, PDF");
        }
        if (cloudName == null || cloudName.isBlank()) {
            throw new FileUploadException("Cloudinary credentials are not configured on the server");
        }
        try {
            Map<String, Object> result = cloudinary.uploader().upload(
                    file.getBytes(),
                    ObjectUtils.asMap(
                            "folder", "claimease/" + folder,
                            "resource_type", "auto"
                    )
            );
            return Map.of(
                    "publicId", String.valueOf(result.get("public_id")),
                    "secureUrl", String.valueOf(result.get("secure_url"))
            );
        } catch (IOException ex) {
            throw new FileUploadException("Failed to upload file to Cloudinary", ex);
        }
    }
}
