package com.icanon.backend;

import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

import java.io.InputStream;

@SpringBootApplication
public class IcanonBackendApplication {

    public static void main(String[] args) {
        SpringApplication.run(IcanonBackendApplication.class, args);
    }

    @Bean
    CommandLineRunner verifyGeoIp() {
        return args -> {
            InputStream db = getClass().getResourceAsStream("/geoip/GeoLite2-Country.mmdb");
            if (db == null) {
                System.err.println("GeoLite2-Country.mmdb NOT found on classpath");
            } else {
                System.out.println("GeoLite2-Country.mmdb found on classpath");
                db.close();
            }
        };
    }
}
