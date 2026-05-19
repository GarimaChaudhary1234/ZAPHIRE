package com.ZapHire.ZapHire_backend.screening;

import com.ZapHire.ZapHire_backend.service.FileStorageService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.tika.Tika;
import org.apache.tika.exception.TikaException;
import org.springframework.stereotype.Component;

import java.io.ByteArrayInputStream;
import java.io.IOException;

@Component
@RequiredArgsConstructor
@Slf4j
public class ResumeTextExtractor {

    private final Tika tika = new Tika();
    private final FileStorageService fileStorageService;

    public String extractText(String resumePath) {
        try {
            // ✅ Download from S3 then extract text
            byte[] fileBytes = fileStorageService.downloadResume(resumePath);

            String text = tika.parseToString(
                    new ByteArrayInputStream(fileBytes));

            log.info("Extracted {} characters from resume", text.length());
            return text.toLowerCase();

        } catch (IOException | TikaException e) {
            log.error("Failed to extract text from resume: {}", resumePath, e);
            return "";
        }
    }
}