package org.delcom.ifs25042springbootcrisissim.adapter.storage;

import org.delcom.ifs25042springbootcrisissim.domain.exception.DomainException;
import org.delcom.ifs25042springbootcrisissim.domain.exception.ValidationException;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.UUID;

public class FileStorage {

    public static final long MAX_FILE_SIZE_BYTES = 5L * 1024L * 1024L;
    private static final String UPLOADS_PREFIX = "/uploads/";
    private static final Map<String, String> ALLOWED_MIME_EXTENSIONS = Map.of(
            "image/jpeg", ".jpg",
            "image/png", ".png",
            "image/webp", ".webp"
    );

    private final Path uploadRoot;

    public FileStorage(String uploadDir) {
        if (uploadDir == null || uploadDir.isBlank()) {
            throw new ValidationException("Direktori upload wajib diisi.");
        }
        this.uploadRoot = Path.of(uploadDir).toAbsolutePath().normalize();
    }

    public String storeImage(String subFolder, String mimeType, byte[] content) {
        if (content == null || content.length == 0) {
            throw new ValidationException("File gambar tidak boleh kosong.");
        }
        if (content.length > MAX_FILE_SIZE_BYTES) {
            throw new ValidationException("Ukuran gambar melebihi batas maksimal 5 MB.");
        }
        String extension = ALLOWED_MIME_EXTENSIONS.get(mimeType == null ? "" : mimeType.trim().toLowerCase());
        if (extension == null) {
            throw new ValidationException("Format gambar harus JPG, PNG, atau WEBP.");
        }

        String safeFolder = sanitizeSubFolder(subFolder);
        Path targetDir = uploadRoot.resolve(safeFolder).normalize();
        String fileName = UUID.randomUUID() + extension;
        Path targetFile = targetDir.resolve(fileName).normalize();

        try {
            Files.createDirectories(targetDir);
            Files.write(targetFile, content);
            return UPLOADS_PREFIX + safeFolder + "/" + fileName;
        } catch (IOException ex) {
            throw new DomainException("Gagal menyimpan file gambar: " + ex.getMessage(), ex);
        }
    }

    public void delete(String publicPath) {
        if (publicPath == null || !publicPath.startsWith(UPLOADS_PREFIX)) {
            return;
        }
        String relative = publicPath.substring(UPLOADS_PREFIX.length());
        Path resolved = uploadRoot.resolve(relative).normalize();
        if (!resolved.startsWith(uploadRoot)) {
            throw new ValidationException("Path file tidak valid.");
        }
        try {
            Files.deleteIfExists(resolved);
        } catch (IOException ex) {
            throw new DomainException("Gagal menghapus file gambar: " + ex.getMessage(), ex);
        }
    }

    public Path getUploadRoot() {
        return uploadRoot;
    }

    private static String sanitizeSubFolder(String subFolder) {
        String clean = subFolder == null ? "" : subFolder.replaceAll("[^a-zA-Z0-9_-]", "");
        if (clean.isEmpty()) {
            throw new ValidationException("Subfolder upload tidak valid.");
        }
        return clean;
    }
}

