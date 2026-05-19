package com.ZapHire.ZapHire_backend.service;

import com.ZapHire.ZapHire_backend.exception.InvalidFileException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

import java.io.IOException;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class FileStorageService {

    private final S3Client s3Client;

    @Value("${aws.s3.bucket}")
    private String bucketName;

    @Value("${aws.region}")
    private String region;

    public String storeResume(MultipartFile file, String applicantEmail) {

        // 1. Validate file type
        String originalFilename = file.getOriginalFilename();
        if (originalFilename == null || originalFilename.isBlank()) {
            throw new InvalidFileException("Invalid file name");
        }

        String extension = originalFilename
                .substring(originalFilename.lastIndexOf("."))
                .toLowerCase();

        if (!extension.equals(".pdf") &&
                !extension.equals(".doc") &&
                !extension.equals(".docx")) {
            throw new InvalidFileException(
                    "Invalid file type. Only PDF, DOC, DOCX are allowed");
        }

        // 2. Validate file size
        if (file.getSize() > 5 * 1024 * 1024) {
            throw new InvalidFileException("File size exceeds 5MB limit");
        }

        try {
            // 3. Generate unique S3 key
            // Format: resumes/rahul_at_gmail_com_uuid.pdf
            String safeEmail = applicantEmail
                    .replace("@", "_at_")
                    .replace(".", "_");
            String s3Key = "resumes/" + safeEmail + "_"
                    + UUID.randomUUID() + extension;

            // 4. Detect content type
            String contentType = switch (extension) {
                case ".pdf"  -> "application/pdf";
                case ".doc"  -> "application/msword";
                case ".docx" -> "application/vnd.openxmlformats-officedocument" +
                        ".wordprocessingml.document";
                default      -> "application/octet-stream";
            };

            // 5. Upload to S3
            PutObjectRequest putRequest = PutObjectRequest.builder()
                    .bucket(bucketName)
                    .key(s3Key)
                    .contentType(contentType)
                    .contentLength(file.getSize())
                    .build();

            s3Client.putObject(putRequest,
                    RequestBody.fromInputStream(
                            file.getInputStream(), file.getSize()));

            // 6. Return S3 URL — stored in DB
            String s3Url = "https://" + bucketName + ".s3." + region
                    + ".amazonaws.com/" + s3Key;

            log.info("Resume uploaded to S3: {}", s3Url);
            return s3Url;

        } catch (IOException e) {
            log.error("Failed to upload resume to S3", e);
            throw new InvalidFileException("Failed to upload resume: "
                    + e.getMessage());
        }
    }

    public byte[] downloadResume(String s3Url) {
        try {
            // Extract key from URL
            String s3Key = s3Url.substring(s3Url.indexOf("resumes/"));

            GetObjectRequest getRequest = GetObjectRequest.builder()
                    .bucket(bucketName)
                    .key(s3Key)
                    .build();

            return s3Client.getObjectAsBytes(getRequest).asByteArray();

        } catch (Exception e) {
            log.error("Failed to download resume from S3: {}", s3Url, e);
            throw new InvalidFileException("Could not retrieve resume file");
        }
    }

    public void deleteResume(String s3Url) {
        try {
            String s3Key = s3Url.substring(s3Url.indexOf("resumes/"));

            DeleteObjectRequest deleteRequest = DeleteObjectRequest.builder()
                    .bucket(bucketName)
                    .key(s3Key)
                    .build();

            s3Client.deleteObject(deleteRequest);
            log.info("Resume deleted from S3: {}", s3Key);

        } catch (Exception e) {
            log.error("Failed to delete resume from S3: {}", s3Url, e);
        }
    }
}