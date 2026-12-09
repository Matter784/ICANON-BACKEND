package com.icanon.backend.service;

import com.icanon.backend.config.storage.StorageProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.GetObjectPresignRequest;
import software.amazon.awssdk.services.s3.presigner.model.PresignedGetObjectRequest;

import java.io.InputStream;
import java.time.Duration;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class StorageService {
    private final S3Client s3Client;
    private final S3Presigner s3Presigner;
    private final StorageProperties props;

    /**
     * @param stream      - stream derived from uploaded image bytes
     * @param contentType - content type derived from MultiPart/Form data
     * @param objectName  - image file path
     * @apiNote stores the image into minio at the specified bucket,
     * inside the object name(file path)
     */
    public String uploadFile(InputStream stream, int contentLength, String contentType, String objectName) {
        PutObjectRequest putObjectRequest = PutObjectRequest.builder()
                .bucket(props.getBucket())
                .key(objectName)
                .contentType(contentType)
                .build();

        s3Client.putObject(
                putObjectRequest,
                RequestBody.fromInputStream(stream, contentLength)
        );
        return objectName;
    }

    /**
     *
     * @param objectName - image file path
     * @return image
     */
    public InputStream downloadFile(String objectName) {
        GetObjectRequest getObjectRequest = GetObjectRequest.builder()
                .bucket(props.getBucket())
                .key(objectName)
                .build();

        return s3Client.getObject(getObjectRequest);
    }

    /**
     * @param customerId - used to cache preassigned
     * @param objectName - file path to image
     * @return - preassigned url, lasts 1hr
     * @apiNote returns a url that's only valid for 1hr, during that 1hr the url is cached
     * inside redis at the key "[customerId]:image-urls", for faster access speeds
     */
    @Cacheable(key = "#customerId + ':' + #objectName", value = "image-urls", unless = "#result == null")
    public String getPresignedUrl(UUID customerId, String objectName) {
        log.debug("[getPresignedUrl] customerId: {}, objectName: {}", customerId, objectName);

        GetObjectRequest getObjectRequest = GetObjectRequest.builder()
                .bucket(props.getBucket())
                .key(objectName)
                .build();

        GetObjectPresignRequest presignRequest = GetObjectPresignRequest.builder()
                .signatureDuration(Duration.ofHours(1))
                .getObjectRequest(getObjectRequest)
                .build();

        PresignedGetObjectRequest presigned = s3Presigner.presignGetObject(presignRequest);
        log.debug("[presignedUrl] link: {}", presigned.url());
        return presigned.url().toString();
    }

    @CacheEvict(value = "image-urls", key = "#customerId + ':' + #objectName")
    public void deleteObject(UUID customerId, String objectName) {
        DeleteObjectRequest deleteObjectRequest = DeleteObjectRequest.builder()
                .bucket(props.getBucket())
                .key(objectName)
                .build();

        s3Client.deleteObject(deleteObjectRequest);
    }
}
