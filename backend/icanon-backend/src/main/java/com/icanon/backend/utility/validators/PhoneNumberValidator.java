package com.icanon.backend.utility.validators;

import com.google.i18n.phonenumbers.NumberParseException;
import com.google.i18n.phonenumbers.PhoneNumberUtil;
import com.google.i18n.phonenumbers.Phonenumber;
import com.icanon.backend.service.GeoIpService;
import com.icanon.backend.utility.annotations.ValidPhoneNumber;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;

@Slf4j
public class PhoneNumberValidator implements ConstraintValidator<ValidPhoneNumber, String> {

    private String defaultRegion;

    @Autowired
    private GeoIpService geoIpService;

    @Autowired
    private HttpServletRequest httpRequest;

    @Override
    public void initialize(ValidPhoneNumber annotation) {
        this.defaultRegion = annotation.defaultRegion();
    }

    @Override
    public boolean isValid(String value, ConstraintValidatorContext context) {
        if (value == null || value.isBlank()) return false;

        PhoneNumberUtil phoneUtil = PhoneNumberUtil.getInstance();
        log.debug("[isValid] Validating '{}' against defaultRegion '{}'", value, defaultRegion);

        // attempt 1: validate against default region
        if (isValidForRegion(phoneUtil, value, defaultRegion)) {
            log.debug("[isValid] '{}' passed defaultRegion '{}' validation", value, defaultRegion);
            return true;
        }

        log.debug("[isValid] '{}' failed defaultRegion '{}', checking further...", value, defaultRegion);

        // attempt 2: if number has a '+' prefix, validate using its own country code
        if (value.startsWith("+")) {
            if (isValidInternationalNumber(phoneUtil, value)) {
                log.debug("[isValid] '{}' passed as a valid international number", value);
                return true;
            }
            log.debug("[isValid] '{}' failed international validation", value);
        } else {
            // no '+' prefix — fall back to IP-based region detection
            String clientIp = resolveClientIp();
            log.debug("[isValid] clientIp: {}", clientIp);
            if (clientIp != null) {
                String ipRegion = geoIpService.getRegionFromIp(clientIp);
                log.debug("[isValid] clientIp:{} ipRegion:{}", clientIp, ipRegion);
                if (ipRegion != null && !ipRegion.equals(defaultRegion)) {
                    if (isValidForRegion(phoneUtil, value, ipRegion)) {
                        log.debug("[isValid] '{}' passed ipRegion '{}' validation", value, ipRegion);
                        return true;
                    }
                }
            }
        }

        // all attempts failed
        context.disableDefaultConstraintViolation();
        context.buildConstraintViolationWithTemplate("Invalid international phone number").
                addConstraintViolation();

        return false;
    }

    private boolean isValidInternationalNumber(PhoneNumberUtil phoneUtil, String number) {
        try {
            // parse with no region hint — relies on country code in the number
            Phonenumber.PhoneNumber parsed = phoneUtil.parse(number, null);
            boolean valid = phoneUtil.isValidNumber(parsed);
            String detectedRegion = phoneUtil.getRegionCodeForNumber(parsed);
            log.debug("[isValidInternational] number:'{}' detectedRegion:'{}' valid:{}",
                    number, detectedRegion, valid);
            return valid;
        } catch (NumberParseException e) {
            return false;
        }

    }

    private boolean isValidForRegion(PhoneNumberUtil phoneUtil, String number, String region) {
        try {
            Phonenumber.PhoneNumber parsed = phoneUtil.parse(number, region);

            if (!phoneUtil.isValidNumber(parsed)) return false;

            String detectedRegion = phoneUtil.getRegionCodeForNumber(parsed);
            log.debug("[isValidForRegion] number:'{}' expectedRegion:'{}' detectedRegion:'{}'",
                    number, region, detectedRegion);

            return region.equalsIgnoreCase(detectedRegion);
        } catch (NumberParseException e) {
            return false;
        }
    }

    private String resolveClientIp() {
        // handles reverse proxies (Nginx, AWS ALB, etc.)
        String forwarded = httpRequest.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim(); // first IP in chain is the real client
        }
        return httpRequest.getRemoteAddr();
    }
}