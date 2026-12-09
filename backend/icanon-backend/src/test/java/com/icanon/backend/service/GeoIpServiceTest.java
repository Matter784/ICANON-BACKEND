package com.icanon.backend.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;

import static org.junit.jupiter.api.Assertions.*;

class GeoIpServiceTest {

    private GeoIpService geoIpService;

    @BeforeEach
    void setUp() throws IOException {
        geoIpService = new GeoIpService();
    }

    @Test
    void shouldResolveRegionFromKnownIp() {
        // Google's public DNS — resolves to US
        String region = geoIpService.getRegionFromIp("8.8.8.8");
        assertNotNull(region);
        assertEquals("US", region);
        System.out.println("Resolved region: " + region);
    }

    @Test
    void shouldReturnNullForLocalhostIp() {
        // Loopback IPs can't be geolocated
        String region = geoIpService.getRegionFromIp("127.0.0.1");
        assertNull(region);
    }
}
