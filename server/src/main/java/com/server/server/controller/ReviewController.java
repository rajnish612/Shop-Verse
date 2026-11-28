package com.server.server.controller;

import com.server.server.dto.CreateReviewRequestDTO;
import com.server.server.dto.ReviewResponseDTO;
import com.server.server.service.ReviewService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/review")
@RequiredArgsConstructor
public class ReviewController {
    private final ReviewService reviewService;

    //Endpoint to get reviews for a specific product
    @GetMapping("/product/{productId}")
    public ResponseEntity<Page<ReviewResponseDTO>> getReviewsByProductId(@PathVariable Long productId, @RequestParam(defaultValue = "0") int page,
                                                                         @RequestParam(defaultValue = "5") int size) {
        Page<ReviewResponseDTO> reviews = reviewService.getReviewsByProductId(productId, page, size);
        return ResponseEntity.ok(reviews);
    }


    //Endpoint to create a new review for a product
    @PostMapping("/product/{productId}")
    @PreAuthorize("hasRole('USER') or hasRole('ADMIN')")
    public ResponseEntity<ReviewResponseDTO> createReview(@PathVariable Long productId, @RequestBody CreateReviewRequestDTO dto, @RequestParam Long userId) {
        ReviewResponseDTO createdReview = reviewService.createReview(dto, userId);
        return ResponseEntity.ok(createdReview);
    }
}
