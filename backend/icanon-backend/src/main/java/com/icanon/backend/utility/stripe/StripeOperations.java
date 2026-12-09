package com.icanon.backend.utility.stripe;

import com.stripe.exception.ApiConnectionException;
import com.stripe.exception.RateLimitException;
import com.stripe.exception.StripeException;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class StripeOperations {

    private StripeOperations(){}

    public static <T> T withRetry(String operation, StripeOperation<T> task) {
        int maxAttempts = 3;
        long delayMs = 500;
        for (int attempt = 1; attempt <= maxAttempts; attempt++) {
            try {
                return task.execute();
            } catch (RateLimitException e) {
                log.warn("[withRetry] {} - Rate limited on attempt {}/{}, retrying in {}ms",
                        operation, attempt, maxAttempts, delayMs);
            } catch (ApiConnectionException e) {
                log.warn("[withRetry] {} - Connection error on attempt {}/{}, retrying in {}ms",
                        operation, attempt, maxAttempts, delayMs);
            } catch (StripeException e) {
                // don't retry on card errors, auth errors etc — these won't resolve on retry
                log.error("[withRetry] {} - Non-retryable Stripe error: {}", operation, e.getMessage());
                throw new RuntimeException(e);
            }

            if (attempt < maxAttempts) {
                try {
                    Thread.sleep(delayMs);
                    delayMs *= 2; // exponential backoff
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                    throw new RuntimeException("Retry interrupted", ie);
                }
            }
        }

        throw new RuntimeException("Stripe operation [" + operation + "] failed after " + maxAttempts + " attempts");
    }
}
