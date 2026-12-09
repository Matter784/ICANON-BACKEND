package com.icanon.backend.utility.stripe;

import com.stripe.exception.StripeException;

@FunctionalInterface
public interface StripeOperation <T>{
    T execute() throws StripeException;
}
