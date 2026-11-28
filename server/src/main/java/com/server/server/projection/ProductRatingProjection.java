package com.server.server.projection;

public interface ProductRatingProjection {
    Long getProductId();

    Double getAverageRating();

    Long getNumRatings();
}
