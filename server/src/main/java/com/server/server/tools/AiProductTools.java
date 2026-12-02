package com.server.server.tools;

import com.server.server.dto.ProductResponseDTO;
import com.server.server.dto.ProductSearchState;
import com.server.server.service.CategoryService;
import com.server.server.service.ProductAttributeService;
import com.server.server.service.ProductSearchStateService;
import com.server.server.service.ProductService;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;

@Component
@RequiredArgsConstructor
public class AiProductTools {
    private final ProductService productService;
    private final CategoryService categoryService;
    private final ProductAttributeService productAttributeService;
    private final ProductSearchStateService productSearchStateService;

    @Tool(description = """
            Search products in the ecommerce database using multiple filters.
            
            Extract only filters explicitly requested by the customer.
            Use null for filters that the customer did not specify.
            
            Available filters:
            
            1. keyword:
               Product name or type.
               Use this to search for a specific product type or characteristic.
               Examples: laptops, gaming, wireless headphones.
            
            2. categoryIds:
               IDs of existing product categories returned by getCategories().
               Use the actual IDs, never invent them.
            
               A product request may contain a type that is not a separate
               category. In that case, use the closest relevant existing
               category ID and use keyword for the product type.
            
            
            
            3. minPrice:
               Minimum price in INR.
            
            4. maxPrice:
               Maximum price in INR.
            
            5. minRating:
               Minimum customer rating.
            
            6. inStock:
               true for available products.
               false for out-of-stock products.
            
            7. stockMin:
               Minimum stock quantity.
            
            8. stockMax:
               Maximum stock quantity.
            
            9. requestedAttributes:
                Map where the key is the attribute name
                and the value is a list of requested values.
            
                Examples:
                {"Color": ["Black"]}
                {"Size": ["M"]}
                {"RAM": ["16GB"]}
                {"Size": ["M", "L"], "Color": ["Black", "Blue"]}
            
            Never invent category names or attribute values.
            Never invent product information.
            Only return products retrieved from the database.
            """)
    public List<ProductResponseDTO> searchProducts(

            @ToolParam(description = "Product name or type. Null if unspecified.", required = false)
            String keyword,

            @ToolParam(
                    description = """
                            IDs of product categories selected from getCategories().
                            Use the actual IDs returned by that tool.
                            Include relevant child category IDs when appropriate.
                            Never invent category IDs.
                            """,
                    required = false
            )
            Set<Long> categoryIds,
            @ToolParam(description = "Minimum price in INR.", required = false)
            BigDecimal minPrice,

            @ToolParam(description = "Maximum price in INR.", required = false)
            BigDecimal maxPrice,

            @ToolParam(description = "Minimum customer rating.", required = false)
            Double minRating,

//            @ToolParam(description = "In-stock filter: true, false, or null.", required = false)
//            Boolean inStock,

            @ToolParam(description = "Minimum stock quantity.", required = false)
            Integer stockMin,

            @ToolParam(description = "Maximum stock quantity.", required = false)
            Integer stockMax,

            @ToolParam(
                    description = """
                            Map of product attribute names to lists of requested values.
                            
                            Key = attribute name.
                            Value = list of requested attribute values.
                            
                            Examples:
                            {"Size": ["S", "M"]}
                            {"Color": ["Black", "Blue"]}
                            {"Size": ["S", "M"], "Color": ["Black", "Blue"]}
                            
                            If multiple values are requested for the same attribute,
                            include all of them in the list.
                            
                            Never omit explicitly requested values.
                            Never invent attribute names or values.
                            Use null if no attributes were specified.
                            """,
                    required = false
            )
            Map<String, List<String>> requestedAttributes,


            @ToolParam(description = """
                    Number of products per page.
                    Use 10 by default unless the user requests a different number.
                    """,
                    required = false
            )

            Integer size,
            ToolContext toolContext
    ) {



        Object result = toolContext.getContext()
                .get("productResults");
        String conversationId = (String) toolContext.getContext()
                .get("conversationId");
        if (conversationId == null || conversationId.isBlank()) {
            throw new IllegalStateException("Conversation ID missing");
        }
        productSearchStateService.deleteSearchState(conversationId);

        if (!(result instanceof AtomicReference<?> reference)) {
            throw new IllegalStateException("Product results reference not found in ToolContext");
        }

        @SuppressWarnings("unchecked")
        AtomicReference<List<ProductResponseDTO>> productResults =
                (AtomicReference<List<ProductResponseDTO>>) reference;
        productResults.set(List.of());



        Set<Long> attributeValueIds = null;

        if (requestedAttributes != null && !requestedAttributes.isEmpty()) {

            List<Long> resolvedIds =
                    productAttributeService.findAttributeValueIds(requestedAttributes);

            System.out.println("Resolved Attribute Value IDs: " + resolvedIds);

            // Every requested attribute must have a matching database value.
            if (resolvedIds.isEmpty()) {
                System.out.println("Some requested attributes were not found.");
                return List.of();
            }

            attributeValueIds = new HashSet<>(resolvedIds);
        }


        int pageSize = size == null ? 10 : Math.min(20, Math.max(1, size));
        Page<ProductResponseDTO> resultPage = productService.getAllProducts(
                keyword,
                categoryIds,
                minPrice,
                maxPrice,
                minRating,
                true,
                stockMin,
                stockMax,
                attributeValueIds,
                PageRequest.of(0, pageSize)
        );
        List<ProductResponseDTO> products = resultPage.getContent();
        ProductSearchState state = ProductSearchState.builder()
                .keyword(keyword)
                .categoryIds(categoryIds)
                .minPrice(minPrice)
                .maxPrice(maxPrice)
                .minRating(minRating)
                .inStock(true)
                .stockMin(stockMin)
                .stockMax(stockMax)
                .requestedAttributes(requestedAttributes)
                .currentPage(0)
                .pageSize(pageSize)
                .build();

        productSearchStateService.saveSearchState(conversationId, state);

        productResults.set(products);
        return products;
    }

    @Tool(description = """
            Fetch the next page of products from the customer's previous search.
            Use this when the customer asks for more products or the next products.
            Do not use this for a new search with different filters.
            """)
    public List<ProductResponseDTO> showMoreProducts(
            ToolContext toolContext) {
        String conversationId = (String) toolContext.getContext()
                .get("conversationId");
        if (conversationId == null || conversationId.isBlank()) {
            throw new IllegalStateException("Conversation ID missing");
        }
        Object result = toolContext.getContext()
                .get("productResults");

        if (!(result instanceof AtomicReference<?> reference)) {
            throw new IllegalStateException("Product results reference not found");
        }

        @SuppressWarnings("unchecked")
        AtomicReference<List<ProductResponseDTO>> productResults =
                (AtomicReference<List<ProductResponseDTO>>) reference;

        productResults.set(List.of());

        ProductSearchState state =
                productSearchStateService.getSearchState(conversationId);

        if (state == null) {
            return List.of();
        }

        int nextPage = state.getCurrentPage() + 1;


        Set<Long> attributeValueIds = null;

        if (state.getRequestedAttributes() != null &&
                !state.getRequestedAttributes()
                        .isEmpty()) {

            List<Long> resolvedIds =
                    productAttributeService.findAttributeValueIds(
                            state.getRequestedAttributes()
                    );

            if (resolvedIds.isEmpty()) {
                return List.of();
            }

            attributeValueIds = new HashSet<>(resolvedIds);
        }

        Page<ProductResponseDTO> resultPage = productService.getAllProducts(
                state.getKeyword(),
                state.getCategoryIds(),
                state.getMinPrice(),
                state.getMaxPrice(),
                state.getMinRating(),
                state.getInStock(),
                state.getStockMin(),
                state.getStockMax(),
                attributeValueIds,
                PageRequest.of(nextPage, state.getPageSize())
        );

        List<ProductResponseDTO> products = resultPage.getContent();

        if (!products.isEmpty()) {
            state.setCurrentPage(nextPage);
            productSearchStateService.saveSearchState(conversationId, state);
        }

        productResults.set(products);

        return products;

    }
}
