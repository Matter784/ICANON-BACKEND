package com.icanon.backend.config.storage;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

@Data
@Component
@ConfigurationProperties(prefix = "storage")
public class StorageProperties {
    private String accessKey;
    private String secretKey;
    private String bucket;
    private String region;

    /**
     * Optional S3-compatible server (e.g. MinIO) the backend talks to.
     * Empty means AWS S3. May be given without a scheme ("host:port"),
     * as Render's private-network references are; http is assumed then.
     */
    private String endpoint;

    /**
     * Optional address browsers use to load images (presigned URLs are signed
     * for this host). Defaults to {@link #endpoint}.
     */
    private String publicEndpoint;

    public boolean isSelfHosted() {
        return StringUtils.hasText(endpoint);
    }

    public String endpointUrl() {
        return withScheme(endpoint);
    }

    public String publicEndpointUrl() {
        return StringUtils.hasText(publicEndpoint) ? withScheme(publicEndpoint) : endpointUrl();
    }

    private static String withScheme(String url) {
        if (!StringUtils.hasText(url)) {
            return null;
        }
        String trimmed = url.trim();
        return trimmed.contains("://") ? trimmed : "http://" + trimmed;
    }
}
