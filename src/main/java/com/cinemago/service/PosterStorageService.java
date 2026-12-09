package com.cinemago.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Iterator;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

@Service
public class PosterStorageService {
    private static final long MAX_FILE_SIZE = 5L * 1024 * 1024;
    private static final long MAX_IMAGE_PIXELS = 40_000_000L;
    private static final Set<String> ALLOWED_FORMATS = Set.of("jpeg", "png", "gif");

    private final Path uploadDirectory;

    public PosterStorageService(@Value("${cinemago.upload-dir:uploads/posters}") String uploadDirectory) {
        this.uploadDirectory = Path.of(uploadDirectory).toAbsolutePath().normalize();
    }

    public String store(MultipartFile image) throws IOException {
        if (image.isEmpty()) {
            throw new IllegalArgumentException("Choose a poster image to upload.");
        }
        if (image.getSize() > MAX_FILE_SIZE) {
            throw new IllegalArgumentException("Poster image must be 5 MB or smaller.");
        }

        String format = readImageFormat(image);
        String extension = format.equals("jpeg") ? "jpg" : format;
        String filename = UUID.randomUUID() + "." + extension;

        Files.createDirectories(uploadDirectory);
        image.transferTo(uploadDirectory.resolve(filename));
        return "/uploads/posters/" + filename;
    }

    private String readImageFormat(MultipartFile image) throws IOException {
        try (ImageInputStream input = ImageIO.createImageInputStream(image.getInputStream())) {
            if (input == null) {
                throw new IllegalArgumentException("The selected file is not a supported image.");
            }

            Iterator<ImageReader> readers = ImageIO.getImageReaders(input);
            if (!readers.hasNext()) {
                throw new IllegalArgumentException("The selected file is not a supported image.");
            }

            ImageReader reader = readers.next();
            try {
                reader.setInput(input, true, true);
                String format = reader.getFormatName().toLowerCase(Locale.ROOT);
                if (!ALLOWED_FORMATS.contains(format)) {
                    throw new IllegalArgumentException("Poster images must be JPG, PNG, or GIF files.");
                }

                int width = reader.getWidth(0);
                int height = reader.getHeight(0);
                if (width <= 0 || height <= 0 || (long) width * height > MAX_IMAGE_PIXELS) {
                    throw new IllegalArgumentException("Poster image dimensions are too large.");
                }
                return format;
            } finally {
                reader.dispose();
            }
        }
    }
}
