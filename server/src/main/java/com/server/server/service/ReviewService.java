package com.server.server.service;

import com.server.server.dto.CreateReviewRequestDTO;
import com.server.server.dto.ReviewResponseDTO;
import com.server.server.dto.ReviewSummaryDTO;
import com.server.server.dto.UpdateReviewRequestDTO;
import com.server.server.entity.Product;
import com.server.server.entity.Review;
import com.server.server.entity.User;
import com.server.server.exception.ApiException;
import com.server.server.repository.ProductRepo;
import com.server.server.repository.ReviewRepo;
import com.server.server.repository.UserRepo;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class ReviewService {

    private final ReviewRepo reviewRepo;
    private final ProductRepo productRepo;
    private final UserRepo userRepo;

    //Get reviews by product ID
    public Page<ReviewResponseDTO> getReviewsByProductId(Long productId, Long userId, int page, int size) {

        Pageable pageable = PageRequest.of(page, size);

        Page<Review> reviews = userId == null
                ? reviewRepo.findByProductId(productId, pageable)
                : reviewRepo.findReviewsByProductAndUser(productId, userId, pageable);

        return reviews.map(this::toResponse);
    }

    //Create new review
    public ReviewResponseDTO createReview(CreateReviewRequestDTO dto, Long userId) {
        if (reviewRepo.existsByUserIdAndProductId(
                userId,
                dto.getProductId()
        )) {
            throw new ApiException(
                    "You have already reviewed this product",
                    HttpStatus.CONFLICT
            );
        }
        Product product = productRepo.findById(dto.getProductId())
                .orElseThrow(() -> new ApiException(
                        "Product not found with id: " + dto.getProductId(), HttpStatus.NOT_FOUND
                ));
        User user = userRepo.findById(userId)
                .orElseThrow(() -> new ApiException(
                        "User not found with id: " + userId, HttpStatus.NOT_FOUND
                ));

        Review review = Review.builder()
                .product(product)
                .user(user)
                .text(dto.getText())
                .rating(dto.getRating())
                .build();
        Review savedReview = reviewRepo.save(review);

        return toResponse(savedReview);
    }

    // Update an existing review
    public ReviewResponseDTO updateReview(
            Long reviewId,
            UpdateReviewRequestDTO dto,
            Long userId
    ) {
        Review review = reviewRepo.findByIdAndUserId(reviewId, userId)
                .orElseThrow(() -> new ApiException(
                        "Review not found or you are not authorized to edit it",
                        HttpStatus.NOT_FOUND
                ));

        review.setText(dto.getText());
        review.setRating(dto.getRating());

        Review updatedReview = reviewRepo.save(review);

        return toResponse(updatedReview);
    }

    // Delete an existing review
    public void deleteReview(Long reviewId, Long userId) {
        Review review = reviewRepo.findByIdAndUserId(reviewId, userId)
                .orElseThrow(() -> new ApiException(
                        "Review not found or you are not authorized to delete it",
                        HttpStatus.NOT_FOUND
                ));

        reviewRepo.delete(review);
    }

    public ReviewSummaryDTO getReviewSummary(Long productId) {

        Double averageRating = reviewRepo.findAverageRating(productId);
        Long totalReviews = reviewRepo.countByProductId(productId);

        List<Object[]> distribution =
                reviewRepo.findRatingDistribution(productId);

        Map<Integer, Long> ratingDistribution = new HashMap<>();

        for (int rating = 1; rating <= 5; rating++) {
            ratingDistribution.put(rating, 0L);
        }

        for (Object[] row : distribution) {
            Integer rating = ((Number) row[0]).intValue();
            Long count = ((Number) row[1]).longValue();

            ratingDistribution.put(rating, count);
        }

        List<String> recentReviews =
                reviewRepo.findTop10ByProductIdOrderByCreatedAtDesc(productId)
                        .stream()
                        .map(Review::getText)
                        .toList();

        return ReviewSummaryDTO.builder()
                .averageRating(averageRating)
                .totalReviews(totalReviews)
                .ratingDistribution(ratingDistribution)
                .recentReviews(recentReviews)
                .build();
    }

    //Convert Review entity to ReviewResponseDTO
    public ReviewResponseDTO toResponse(Review review) {
        return ReviewResponseDTO.builder()
                .id(review.getId())
                .productId(review.getProduct()
                        .getId())
                .text(review.getText())
                .userId(review.getUser()
                        .getId())
                .avatar(review.getUser()
                        .getAvatar())
                .username(review.getUser()
                        .getName())
                .rating(review.getRating())
                .createdAt(review.getCreatedAt())
                .build();
    }
}
