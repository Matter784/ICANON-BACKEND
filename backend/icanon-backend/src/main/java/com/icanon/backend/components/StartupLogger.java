package com.icanon.backend.components;

import jakarta.servlet.MultipartConfigElement;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class StartupLogger implements ApplicationRunner {

    private final MultipartConfigElement multipartConfig;

    @Override
    public void run(ApplicationArguments args) {
        log.info("Max file size: {}", multipartConfig.getMaxFileSize());
        log.info("Max request size: {}", multipartConfig.getMaxRequestSize());
    }
}
