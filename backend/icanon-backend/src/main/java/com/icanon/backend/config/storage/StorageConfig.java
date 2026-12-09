package com.icanon.backend.config.storage;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;

@Configuration
public class StorageConfig {

    @Bean
    public S3Client s3Client(StorageProperties props) {
        AwsBasicCredentials credentials = AwsBasicCredentials
                .create(
                        props.getAccessKey(),
                        props.getSecretKey()
                );
        return S3Client.builder()
                .region(Region.of(props.getRegion()))
                .credentialsProvider(
                        StaticCredentialsProvider.create(credentials)
                )
                .build();
    }

    @Bean
    public S3Presigner s3Presigner(StorageProperties props) {
        AwsBasicCredentials credentials = AwsBasicCredentials
                .create(
                        props.getAccessKey(),
                        props.getSecretKey()
                );

        return S3Presigner.builder()
                .region(Region.of(props.getRegion()))
                .credentialsProvider(
                        StaticCredentialsProvider.create(credentials)
                )
                .build();
    }
}
