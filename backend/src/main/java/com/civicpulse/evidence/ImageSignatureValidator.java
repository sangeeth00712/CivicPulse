package com.civicpulse.evidence;

import com.civicpulse.common.BadRequestException;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

/**
 * Validates uploaded image binary signatures (magic bytes) rather than trusting client headers.
 */
public final class ImageSignatureValidator {

    private ImageSignatureValidator() {}

    public record ValidatedImage(String contentType, String extension, String sha256Hex) {}

    public static ValidatedImage validate(byte[] bytes, long maxSizeBytes) {
        if (bytes == null || bytes.length == 0) {
            throw new BadRequestException("Image file must not be empty");
        }
        if (bytes.length > maxSizeBytes) {
            throw new BadRequestException("Image file exceeds maximum allowed size");
        }

        String contentType;
        String extension;
        if (isJpeg(bytes)) {
            contentType = "image/jpeg";
            extension = ".jpg";
        } else if (isPng(bytes)) {
            contentType = "image/png";
            extension = ".png";
        } else if (isWebp(bytes)) {
            contentType = "image/webp";
            extension = ".webp";
        } else {
            throw new BadRequestException("Unsupported file type. Only valid JPEG, PNG, or WebP images are allowed.");
        }

        return new ValidatedImage(contentType, extension, sha256Hex(bytes));
    }

    private static boolean isJpeg(byte[] b) {
        return b.length >= 3 && (b[0] & 0xFF) == 0xFF && (b[1] & 0xFF) == 0xD8 && (b[2] & 0xFF) == 0xFF;
    }

    private static boolean isPng(byte[] b) {
        return b.length >= 8
                && (b[0] & 0xFF) == 0x89 && b[1] == 0x50 && b[2] == 0x4E && b[3] == 0x47
                && b[4] == 0x0D && b[5] == 0x0A && b[6] == 0x1A && b[7] == 0x0A;
    }

    private static boolean isWebp(byte[] b) {
        return b.length >= 12
                && b[0] == 'R' && b[1] == 'I' && b[2] == 'F' && b[3] == 'F'
                && b[8] == 'W' && b[9] == 'E' && b[10] == 'B' && b[11] == 'P';
    }

    public static String sha256Hex(byte[] bytes) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(bytes));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 algorithm unavailable", e);
        }
    }
}
