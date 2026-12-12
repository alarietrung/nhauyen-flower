package com.nhauyen.flower.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class ImageStorageServiceTest {

    @TempDir
    Path tempDir;

    @Test
    void rejectsNonImageExtensionAndFakeImageBytes() {
        ImageStorageService service = new ImageStorageService(tempDir.toString());

        MockMultipartFile scriptFile = new MockMultipartFile(
                "imageFile", "../evil.jsp", "text/plain", "<% out.println(1); %>".getBytes(StandardCharsets.UTF_8)
        );
        assertThrows(IllegalArgumentException.class, () -> service.storeImage(scriptFile));

        MockMultipartFile fakePng = new MockMultipartFile(
                "imageFile", "shell.png", "image/png", "not-a-real-png-content".getBytes(StandardCharsets.UTF_8)
        );
        assertThrows(IllegalArgumentException.class, () -> service.storeImage(fakePng));
    }

    @Test
    void storesValidPngWithUuidFilenameInsideUploadRoot() throws Exception {
        ImageStorageService service = new ImageStorageService(tempDir.toString());

        BufferedImage img = new BufferedImage(8, 8, BufferedImage.TYPE_INT_RGB);
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        ImageIO.write(img, "png", baos);

        MockMultipartFile validPng = new MockMultipartFile(
                "imageFile", "../../my flower.png", "image/png", baos.toByteArray()
        );

        String storedName = service.storeImage(validPng);
        assertTrue(storedName.endsWith(".png"));
        assertFalse(storedName.contains(".."));
        assertFalse(storedName.contains("my flower"));
        assertTrue(Files.exists(tempDir.resolve(storedName)));
    }
}
