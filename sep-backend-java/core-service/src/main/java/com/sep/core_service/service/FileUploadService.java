package com.sep.core_service.service;

import java.net.URI;
import java.util.Map;
import java.util.Set;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;
import com.sep.core_service.exception.BadRequestException;

@Service
public class FileUploadService {

    private static final long MAX_DOCUMENT_BYTES = 10L * 1024 * 1024; // 10MB
    private static final long MAX_IMAGE_BYTES = 3L * 1024 * 1024;     // 3MB

    private static final Set<String> DOCUMENT_EXTENSIONS = Set.of("pdf", "doc", "docx", "zip", "png", "jpg", "jpeg");
    private static final Set<String> IMAGE_EXTENSIONS = Set.of("png", "jpg", "jpeg", "webp");

    @Autowired private Cloudinary cloudinary;

    public String uploadDocument(MultipartFile file, String folder) {
        validateFile(file, DOCUMENT_EXTENSIONS, MAX_DOCUMENT_BYTES, "Chỉ chấp nhận tệp PDF, DOC, DOCX, ZIP, PNG, JPG (tối đa 10MB)!");
        return uploadToCloudinary(file, folder, "auto");
    }

    public String uploadImage(MultipartFile file, String folder) {
        validateFile(file, IMAGE_EXTENSIONS, MAX_IMAGE_BYTES, "Chỉ chấp nhận ảnh PNG, JPG, JPEG, WEBP (tối đa 3MB)!");
        return uploadToCloudinary(file, folder, "image");
    }

    public String validateSafeHttpUrl(String rawUrl) {
        if (rawUrl == null || rawUrl.isBlank()) {
            throw new BadRequestException("Đường dẫn tệp/bài làm không được để trống!");
        }
        String trimmed = rawUrl.trim();
        if (trimmed.length() > 2000) {
            throw new BadRequestException("Đường dẫn quá dài!");
        }
        try {
            URI uri = URI.create(trimmed);
            String scheme = uri.getScheme();
            if (scheme == null || (!scheme.equalsIgnoreCase("http") && !scheme.equalsIgnoreCase("https"))) {
                throw new BadRequestException("Đường dẫn phải bắt đầu bằng http:// hoặc https:// để đảm bảo an toàn!");
            }
            if (uri.getHost() == null || uri.getHost().isBlank()) {
                throw new BadRequestException("Đường dẫn URL không hợp lệ!");
            }
            return trimmed;
        } catch (IllegalArgumentException e) {
            throw new BadRequestException("Đường dẫn URL không hợp lệ!");
        }
    }

    private void validateFile(MultipartFile file, Set<String> allowedExts, long maxBytes, String errMsg) {
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("Vui lòng chọn tệp để tải lên!");
        }
        if (file.getSize() > maxBytes) {
            throw new BadRequestException(errMsg);
        }
        String originalName = file.getOriginalFilename();
        if (originalName == null || !originalName.contains(".")) {
            throw new BadRequestException("Tên tệp không hợp lệ!");
        }
        String ext = originalName.substring(originalName.lastIndexOf('.') + 1).toLowerCase();
        if (!allowedExts.contains(ext)) {
            throw new BadRequestException(errMsg);
        }
        String contentType = file.getContentType();
        if (contentType != null && (contentType.contains("html") || contentType.contains("javascript") || contentType.contains("svg"))) {
            throw new BadRequestException("Loại nội dung tệp không được phép tải lên!");
        }
    }

    @SuppressWarnings("rawtypes")
    private String uploadToCloudinary(MultipartFile file, String folder, String resourceType) {
        try {
            Map uploadResult = cloudinary.uploader().upload(file.getBytes(), ObjectUtils.asMap(
                    "resource_type", resourceType,
                    "folder", folder
            ));
            Object secureUrl = uploadResult.get("secure_url");
            if (secureUrl == null) {
                throw new BadRequestException("Không nhận được đường dẫn sau khi tải tệp lên đám mây!");
            }
            return secureUrl.toString();
        } catch (BadRequestException e) {
            throw e;
        } catch (Exception e) {
            throw new BadRequestException("Lỗi tải tệp lên Cloudinary: " + e.getMessage());
        }
    }
}
