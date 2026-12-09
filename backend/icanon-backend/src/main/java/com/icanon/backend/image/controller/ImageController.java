package com.icanon.backend.image.controller;

import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Tag(name = "Images")
@RequiredArgsConstructor
@RequestMapping("/api/images")
public class ImageController {


}
