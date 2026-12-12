package com.server.server.controller;

import com.server.server.dto.CreateReviewRequestDTO;
import com.server.server.dto.ReviewResponseDTO;
import com.server.server.dto.UpdateReviewRequestDTO;
import com.server.server.service.ReviewService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/review")
@RequiredArgsConstructor
public class ReviewController {
    private final ReviewService reviewService;

    //Endpoint to get reviews for a specific product
    @GetMapping("/product/{productId}")
    public ResponseEntity<Page<ReviewResponseDTO>> getReviewsByProductId(@PathVariable Long productId, @RequestParam(defaultValue = "0") int page,
                                                                         @RequestParam(defaultValue = "5") int size, @AuthenticationPrincipal Jwt jwt) {

        Long userId = jwt != null ? jwt.getClaim("userId") : null;

        Page<ReviewResponseDTO> reviews = reviewService.getReviewsByProductId(productId, userId, page, size);
        return ResponseEntity.ok(reviews);
    }


    //Endpoint to create a new review for a product
    @PostMapping("/product/{productId}")
    @PreAuthorize("hasRole('USER') or hasRole('ADMIN')")
    public ResponseEntity<ReviewResponseDTO> createReview(@PathVariable Long productId, @RequestBody CreateReviewRequestDTO dto, @AuthenticationPrincipal Jwt jwt) {
        Long userId = jwt.getClaim("userId");
        ReviewResponseDTO createdReview = reviewService.createReview(dto, userId);
        return ResponseEntity.ok(createdReview);
    }

    // Update an existing review
    @PutMapping("/{reviewId}")
    @PreAuthorize("hasRole('USER') or hasRole('ADMIN')")
    public ResponseEntity<ReviewResponseDTO> updateReview(
            @PathVariable Long reviewId,
            @Valid @RequestBody UpdateReviewRequestDTO dto,
            @AuthenticationPrincipal Jwt jwt
    ) {
        Long userId = jwt.getClaim("userId");

        ReviewResponseDTO updatedReview =
                reviewService.updateReview(reviewId, dto, userId);

        return ResponseEntity.ok(updatedReview);
    }

    // Delete an existing review
    @DeleteMapping("/{reviewId}")
    @PreAuthorize("hasRole('USER') or hasRole('ADMIN')")
    public ResponseEntity<Void> deleteReview(
            @PathVariable Long reviewId,
            @AuthenticationPrincipal Jwt jwt
    ) {
        Long userId = jwt.getClaim("userId");

        reviewService.deleteReview(reviewId, userId);

        return ResponseEntity.noContent()
                .build();
    }
}
