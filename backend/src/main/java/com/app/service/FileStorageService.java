package com.app.service;

import com.app.config.AppProperties;
import com.app.dto.response.LotImageResponse;
import com.app.entity.LotImage;
import com.app.entity.ParkingLot;
import com.app.exception.BadRequestException;
import com.app.exception.NotFoundException;
import com.app.exception.PayloadTooLargeException;
import com.app.mapper.LotMapper;
import com.app.repository.LotImageRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.net.MalformedURLException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class FileStorageService {

    private static final Set<String> ALLOWED_CONTENT_TYPES = Set.of(
            "image/jpeg",
            "image/png",
            "image/webp"
    );

    private static final Map<String, Set<String>> CONTENT_TYPE_EXTENSIONS = Map.of(
            "image/jpeg", Set.of("jpg", "jpeg"),
            "image/png", Set.of("png"),
            "image/webp", Set.of("webp")
    );

    private final AppProperties appProperties;
    private final LotImageRepository lotImageRepository;
    private final LotService lotService;
    private final LotMapper lotMapper;

    public record LoadedFile(Resource resource, String contentType) {}

    @Transactional
    public LotImageResponse uploadImage(Long ownerId, Long lotId, MultipartFile file) {
        ParkingLot lot = lotService.requireOwnedLot(ownerId, lotId);

        int existingCount = lotImageRepository.countByLotId(lotId);
        if (existingCount >= appProperties.getUpload().getMaxImagesPerLot()) {
            throw new BadRequestException("Maximum " + appProperties.getUpload().getMaxImagesPerLot() + " images allowed per lot");
        }

        if (file == null || file.isEmpty()) {
            throw new BadRequestException("Image file is required");
        }

        if (file.getSize() > appProperties.getUpload().getMaxFileSizeBytes()) {
            throw new PayloadTooLargeException("Image file exceeds maximum size of 5 MB");
        }

        String contentType = file.getContentType() != null
                ? file.getContentType().toLowerCase(Locale.ROOT)
                : "";
        if (!ALLOWED_CONTENT_TYPES.contains(contentType)) {
            throw new BadRequestException("Only JPG, PNG, and WEBP images are allowed");
        }

        String originalName = sanitizeOriginalName(file.getOriginalFilename());
        String ext = extractExtension(originalName);
        if (!CONTENT_TYPE_EXTENSIONS.getOrDefault(contentType, Set.of()).contains(ext)) {
            throw new BadRequestException("File extension does not match content type");
        }

        String storedName = UUID.randomUUID() + "." + ext;
        Path rootDir = getUploadRoot();
        Path target = rootDir.resolve(storedName).normalize();
        if (!target.startsWith(rootDir)) {
            throw new BadRequestException("Invalid file path");
        }

        try {
            Files.createDirectories(rootDir);
            try (InputStream in = file.getInputStream()) {
                Files.copy(in, target, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            throw new IllegalStateException("Failed to store image file", e);
        }

        LotImage image = LotImage.builder()
                .lot(lot)
                .fileName(storedName)
                .originalName(originalName)
                .contentType(contentType)
                .sizeBytes(file.getSize())
                .build();

        return lotMapper.toImageResponse(lotImageRepository.save(image));
    }

    @Transactional
    public void deleteImage(Long ownerId, Long lotId, Long imageId) {
        lotService.requireOwnedLot(ownerId, lotId);
        LotImage image = lotImageRepository.findByIdAndLotId(imageId, lotId)
                .orElseThrow(() -> new NotFoundException("Image not found"));

        Path rootDir = getUploadRoot();
        Path target = rootDir.resolve(image.getFileName()).normalize();
        if (target.startsWith(rootDir)) {
            try {
                Files.deleteIfExists(target);
            } catch (IOException ignored) {
            }
        }
        lotImageRepository.delete(image);
    }

    @Transactional(readOnly = true)
    public LoadedFile loadFile(String filename) {
        if (filename == null || filename.isBlank()
                || filename.contains("..")
                || filename.contains("/")
                || filename.contains("\\")) {
            throw new BadRequestException("Invalid filename");
        }

        Path rootDir = getUploadRoot();
        Path target = rootDir.resolve(filename).normalize();
        if (!target.startsWith(rootDir) || !Files.exists(target) || !Files.isRegularFile(target)) {
            throw new NotFoundException("File not found");
        }

        try {
            Resource resource = new UrlResource(target.toUri());
            if (!resource.exists() || !resource.isReadable()) {
                throw new NotFoundException("File not found");
            }
            String contentType = lotImageRepository.findByFileName(filename)
                    .map(LotImage::getContentType)
                    .orElseGet(() -> {
                        try {
                            String probed = Files.probeContentType(target);
                            return probed != null ? probed : "application/octet-stream";
                        } catch (IOException e) {
                            return "application/octet-stream";
                        }
                    });
            return new LoadedFile(resource, contentType);
        } catch (MalformedURLException e) {
            throw new NotFoundException("File not found");
        }
    }

    private Path getUploadRoot() {
        return Paths.get(appProperties.getUpload().getDir()).toAbsolutePath().normalize();
    }

    private String sanitizeOriginalName(String original) {
        if (original == null || original.isBlank()) {
            return "image.jpg";
        }
        String base = Paths.get(original).getFileName().toString();
        return base.replaceAll("[^a-zA-Z0-9._-]", "_");
    }

    private String extractExtension(String filename) {
        int idx = filename.lastIndexOf('.');
        if (idx < 0 || idx == filename.length() - 1) {
            throw new BadRequestException("File must have a valid image extension (.jpg, .png, .webp)");
        }
        return filename.substring(idx + 1).toLowerCase(Locale.ROOT);
    }
}
