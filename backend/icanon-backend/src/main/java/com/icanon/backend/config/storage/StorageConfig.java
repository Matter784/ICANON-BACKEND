package com.icanon.backend.config.storage;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.S3ClientBuilder;
import software.amazon.awssdk.services.s3.S3Configuration;
import software.amazon.awssdk.services.s3.model.CreateBucketRequest;
import software.amazon.awssdk.services.s3.model.HeadBucketRequest;
import software.amazon.awssdk.services.s3.model.NoSuchBucketException;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;

import java.net.URI;

@Slf4j
@Configuration
public class StorageConfig {

    @Bean
    public S3Client s3Client(StorageProperties props) {
        S3ClientBuilder builder = S3Client.builder()
                .region(Region.of(props.getRegion()))
                .credentialsProvider(credentials(props));

        if (props.isSelfHosted()) {
            // MinIO and other S3-compatible servers need path-style URLs
            // (http://host/bucket/key instead of http://bucket.host/key).
            builder.endpointOverride(URI.create(props.endpointUrl()))
                    .forcePathStyle(true);
        }
        return builder.build();
    }

    @Bean
    public S3Presigner s3Presigner(StorageProperties props) {
        S3Presigner.Builder builder = S3Presigner.builder()
                .region(Region.of(props.getRegion()))
                .credentialsProvider(credentials(props));

        if (props.isSelfHosted()) {
            // Sign for the address the browser will use, not the internal one.
            builder.endpointOverride(URI.create(props.publicEndpointUrl()))
                    .serviceConfiguration(
                            S3Configuration.builder()
                                    .pathStyleAccessEnabled(true)
                                    .build()
                    );
        }
        return builder.build();
    }

    /**
     * A fresh self-hosted server (e.g. MinIO on Render) starts empty, so create the
     * bucket on startup. Skipped for AWS S3, where the bucket is managed in AWS.
     * Failures are logged, not fatal, so the API still starts if storage is slow to boot.
     */
    @Bean
    public ApplicationRunner ensureStorageBucket(S3Client s3Client, StorageProperties props) {
        return args -> {
            if (!props.isSelfHosted()) {
                return;
            }
            String bucket = props.getBucket();
            try {
                s3Client.headBucket(HeadBucketRequest.builder().bucket(bucket).build());
                log.info("[storage] bucket '{}' ready at {}", bucket, props.endpointUrl());
            } catch (NoSuchBucketException e) {
                s3Client.createBucket(CreateBucketRequest.builder().bucket(bucket).build());
                log.info("[storage] created bucket '{}' at {}", bucket, props.endpointUrl());
            } catch (Exception e) {
                log.error("[storage] could not check bucket '{}' at {}: {}",
                        bucket, props.endpointUrl(), e.getMessage());
            }
        };
    }

    private static StaticCredentialsProvider credentials(StorageProperties props) {
        return StaticCredentialsProvider.create(
                AwsBasicCredentials.create(props.getAccessKey(), props.getSecretKey())
        );
    }
}
