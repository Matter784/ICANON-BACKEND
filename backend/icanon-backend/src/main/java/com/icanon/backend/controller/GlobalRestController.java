package com.icanon.backend.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/")
public class GlobalRestController {
    @GetMapping
    public ResponseEntity<?> getGlobalRestTemplate() {
        return ResponseEntity.ok().build();
    }
}
