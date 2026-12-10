package com.arusuvai.service;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class FileStorageServiceTest {

    @Test
    void detectsImageTypesFromContentNotFileName() {
        byte[] jpeg = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0, 0, 0, 0, 0, 0, 0, 0};
        byte[] png = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 0, 0, 0, 0};
        byte[] webp = "RIFF....WEBP".getBytes(StandardCharsets.US_ASCII);
        assertEquals("jpg", FileStorageService.detectExtension(jpeg, jpeg.length));
        assertEquals("png", FileStorageService.detectExtension(png, png.length));
        assertEquals("webp", FileStorageService.detectExtension(webp, webp.length));
    }

    @Test
    void rejectsScriptsAndOtherFiles() {
        byte[] html = "<script>alert(1)</script>".getBytes(StandardCharsets.US_ASCII);
        byte[] shortFile = {1, 2};
        assertNull(FileStorageService.detectExtension(html, 12));
        assertNull(FileStorageService.detectExtension(shortFile, 2));
    }
}
