package com.arusuvai.service;

import com.arusuvai.exception.BadRequestException;

/** Only http(s) links and our own /uploads/ paths are accepted as image URLs (blocks javascript: and data: URLs). */
final class ImageUrls {

    private ImageUrls() {
    }

    static String validateOrNull(String url) {
        if (url == null || url.isBlank()) {
            return null;
        }
        String trimmed = url.trim();
        boolean ok = trimmed.startsWith("https://") || trimmed.startsWith("http://") || trimmed.startsWith("/uploads/");
        if (!ok || trimmed.length() > 500 || trimmed.chars().anyMatch(Character::isWhitespace)) {
            throw new BadRequestException("Image URL must be a valid http(s) link or an uploaded image");
        }
        return trimmed;
    }
}
