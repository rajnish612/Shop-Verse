package com.server.server.tools;

import com.server.server.dto.ProductResponseDTO;
import com.server.server.entity.Product;
import com.server.server.repository.ProductRepo;
import com.server.server.service.ProductService;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
public class AiComparisionTools {
    private final ProductRepo productRepo;
    private final ProductService productService;

    @Tool(description = """
            Find products by their names for product comparison.
            Search separately for each product name.
            Return matching products from the database only.
            Never invent product information.
            """)
    public List<ProductResponseDTO> findProductsForComparison(
            @ToolParam(description = "Product name to search for")
            String productName
    ) {
        List<Product> products =
                productRepo.searchByNormalizedName(
                        productName,
                        PageRequest.of(0, 5)
                );

        return products.stream()
                .map(productService::toProductResponseDTO)
                .toList();
    }
}
