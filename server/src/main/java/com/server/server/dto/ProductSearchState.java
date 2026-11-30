package com.server.server.dto;


import lombok.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Data
@Builder
@Getter
@NoArgsConstructor
@AllArgsConstructor
public class ProductSearchState {

    private String keyword;
    private Set<String> categoryNames;

    private BigDecimal minPrice;
    private BigDecimal maxPrice;

    private Double minRating;
    private Boolean inStock;

    private Integer stockMin;
    private Integer stockMax;

    private Map<String, List<String>> requestedAttributes;

    private int currentPage;
    private int pageSize;
}