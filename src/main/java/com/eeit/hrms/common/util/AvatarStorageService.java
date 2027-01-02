package com.eeit.hrms.common.util;

import com.eeit.hrms.common.exception.BusinessException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.Map;

@Service
public class AvatarStorageService {

    private static final long MAX_BYTES = 5L * 1024 * 1024;
    private static final List<String> SUPPORTED_EXTS = List.of("png", "jpg", "webp", "gif");
    private static final Map<String, String> CONTENT_TYPE_TO_EXT = Map.of(
            "image/png", "png",
            "image/jpeg", "jpg",
            "image/jpg", "jpg",
            "image/webp", "webp",
            "image/gif", "gif"
    );

    private final Path avatarDir;

    public AvatarStorageService(@Value("${app.upload.dir:./uploads}") String uploadDir) {
        this.avatarDir = Paths.get(uploadDir, "avatars").toAbsolutePath().normalize();
        try {
            Files.createDirectories(this.avatarDir);
        } catch (IOException ex) {
            throw new IllegalStateException("無法建立頭像儲存目錄: " + this.avatarDir, ex);
        }
    }

    public String saveEmployeeAvatar(Long employeeId, MultipartFile file) {
        if (employeeId == null) {
            throw new BusinessException("缺少員工識別資訊");
        }
        return saveWithPrefix("emp-" + employeeId, file);
    }

    public String saveAccountAvatar(Long userId, Long employeeId, MultipartFile file) {
        if (employeeId != null) {
            return saveEmployeeAvatar(employeeId, file);
        }
        if (userId == null) {
            throw new BusinessException("缺少帳號識別資訊");
        }
        return saveWithPrefix("user-" + userId, file);
    }

    public void deleteEmployeeAvatar(Long employeeId) {
        if (employeeId != null) {
            deleteByPrefix("emp-" + employeeId);
        }
    }

    public void deleteAccountAvatar(Long userId, Long employeeId) {
        if (employeeId != null) {
            deleteEmployeeAvatar(employeeId);
        } else if (userId != null) {
            deleteByPrefix("user-" + userId);
        }
    }

    public String resolveEmployeeAvatarUrl(Long employeeId) {
        if (employeeId == null) {
            return null;
        }
        return resolveByPrefix("emp-" + employeeId);
    }

    public String resolveAccountAvatarUrl(Long userId, Long employeeId) {
        if (employeeId != null) {
            String empUrl = resolveEmployeeAvatarUrl(employeeId);
            if (empUrl != null) {
                return empUrl;
            }
        }
        if (userId == null) {
            return null;
        }
        return resolveByPrefix("user-" + userId);
    }

    private String saveWithPrefix(String prefix, MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException("請選擇要上傳的頭像圖片");
        }
        if (file.getSize() > MAX_BYTES) {
            throw new BusinessException("頭像圖片大小請勿超過 5MB");
        }
        String contentType = file.getContentType() != null ? file.getContentType().toLowerCase() : "";
        String ext = CONTENT_TYPE_TO_EXT.get(contentType);
        if (ext == null) {
            throw new BusinessException("頭像僅支援 PNG、JPG、WebP 或 GIF 圖片格式");
        }

        try {
            Files.createDirectories(avatarDir);
            deleteByPrefix(prefix);
            Path target = avatarDir.resolve(prefix + "." + ext);
            Files.copy(file.getInputStream(), target, StandardCopyOption.REPLACE_EXISTING);
            long ver = Files.getLastModifiedTime(target).toMillis();
            return "/uploads/avatars/" + target.getFileName() + "?v=" + ver;
        } catch (IOException ex) {
            throw new BusinessException("儲存頭像檔案時發生錯誤，請稍後再試");
        }
    }

    private void deleteByPrefix(String prefix) {
        for (String ext : SUPPORTED_EXTS) {
            Path p = avatarDir.resolve(prefix + "." + ext);
            try {
                Files.deleteIfExists(p);
            } catch (IOException ignored) {
            }
        }
    }

    private String resolveByPrefix(String prefix) {
        for (String ext : SUPPORTED_EXTS) {
            Path p = avatarDir.resolve(prefix + "." + ext);
            if (Files.exists(p)) {
                try {
                    long ver = Files.getLastModifiedTime(p).toMillis();
                    return "/uploads/avatars/" + p.getFileName() + "?v=" + ver;
                } catch (IOException ex) {
                    return "/uploads/avatars/" + p.getFileName();
                }
            }
        }
        return null;
    }
}
