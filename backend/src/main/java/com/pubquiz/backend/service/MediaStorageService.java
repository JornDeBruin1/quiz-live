package com.pubquiz.backend.service;

import com.pubquiz.backend.exception.InvalidMediaException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.UUID;

@Service
public class MediaStorageService {

    // Alleen deze types zijn toegestaan; de waarde is de extensie die wij eraan geven
    private static final Map<String, String> EXTENSIONS = Map.ofEntries(
            Map.entry("image/jpeg", ".jpg"),
            Map.entry("image/png", ".png"),
            Map.entry("image/gif", ".gif"),
            Map.entry("image/webp", ".webp"),
            Map.entry("audio/mpeg", ".mp3"),
            Map.entry("audio/wav", ".wav"),
            Map.entry("audio/ogg", ".ogg"),
            Map.entry("audio/mp4", ".m4a"),
            Map.entry("audio/x-m4a", ".m4a"),
            Map.entry("video/mp4", ".mp4"),
            Map.entry("video/webm", ".webm"));

    private final Path uploadDir;

    public MediaStorageService(@Value("${app.upload-dir}") String uploadDir) {
        this.uploadDir = Path.of(uploadDir);
    }

    public StoredMedia store(MultipartFile file) {
        String contentType = file.getContentType();
        if (file.isEmpty() || contentType == null || !EXTENSIONS.containsKey(contentType)) {
            throw new InvalidMediaException();
        }

        // Eigen bestandsnaam: de naam van de gebruiker komt nooit in een pad terecht
        String filename = UUID.randomUUID() + EXTENSIONS.get(contentType);

        try (InputStream in = file.getInputStream()) {
            Files.createDirectories(uploadDir);
            Files.copy(in, uploadDir.resolve(filename));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }

        // "audio/mpeg" wordt "audio"
        String mediaType = contentType.substring(0, contentType.indexOf('/'));
        return new StoredMedia(mediaType, "/media/" + filename);
    }

    public record StoredMedia(String mediaType, String mediaUrl) {
    }
}
