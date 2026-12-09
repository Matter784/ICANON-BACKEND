package com.icanon.backend.service;

import com.maxmind.geoip2.DatabaseReader;
import com.maxmind.geoip2.model.CountryResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.InputStream;
import java.net.InetAddress;

@Slf4j
@Service
public class GeoIpService {

    private final DatabaseReader reader;

    public GeoIpService() throws IOException {
        InputStream db = getClass().getResourceAsStream("/geoip/GeoLite2-Country.mmdb");
        this.reader = new DatabaseReader.Builder(db).build();
    }

    public String getRegionFromIp(String ip) {
        try {
            InetAddress address = InetAddress.getByName(ip);
            CountryResponse response = reader.country(address);
            log.debug("[isValid] clientIp:{} ipRegion:{}", ip, response.getCountry());
            return response.getCountry().getIsoCode(); // e.g. "ZA", "US", "GB"
        } catch (Exception e) {
            return null;
        }
    }
}
