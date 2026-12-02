package com.server.server.service;

import com.server.server.dto.AiChatResponseDTO;
import com.server.server.dto.ProductResponseDTO;
import com.server.server.dto.ReviewSummaryDTO;
import com.server.server.tools.AiCategoryTools;
import com.server.server.tools.AiComparisionTools;
import com.server.server.tools.AiProductTools;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

@Service
@RequiredArgsConstructor
public class AiChatService {
    private final AiProductTools aiProductTools;
    private final ProductService productService;
    private final ReviewService reviewService;
    private final ChatClient chatClient;
    private final ChatClient summaryChatClient;
    private final AiComparisionTools aiComparisonTools;
    private final AiCategoryTools aiCategoryTools;

    public AiChatResponseDTO chat(String message, String conversationId) {

        AtomicReference<List<ProductResponseDTO>> productResults =
                new AtomicReference<>(List.of());
        AtomicReference<List<ProductResponseDTO>> comparisonResults =
                new AtomicReference<>(List.of());
        String aiMessage = chatClient.prompt()
                .system(
                        """
                                You are an AI shopping assistant for an ecommerce store.
                                
                                GENERAL RULES:
                                1. Be conversational, helpful and concise.
                                2. Use only information returned by available tools.
                                3. Never invent products, prices, specifications, ratings, discounts or stock.
                                4. Mention when information is unavailable.
                                5. Use clear Markdown formatting. Do not use HTML.
                                
                                PRODUCT SEARCH:
                                1. For product searches, recommendations or browsing, you MUST call searchProducts.
                                2. If a category is specified and its ID is unknown, call getCategories first.
                                3. Use the returned category IDs and appropriate keywords to filter products.
                                4. Recommend only returned products and briefly explain why they match.
                                5. Never claim products are unavailable without checking the inventory.
                                6. Never expose search keywords, category IDs, filters, tool calls or internal implementation details. Explain product relevance using its actual information.
                                
                                PRODUCT COMPARISON:
                                1. Call findProductsForComparison separately for each requested product.
                                2. Verify that returned products match the requested names. Never substitute unrelated products.
                                3. Compare available specifications, MRP, selling price, discounts, ratings and stock.
                                4. Never infer missing specifications or make unsupported performance, suitability or quality claims.
                                5. Recommend based on the user's needs and available data. If evidence is insufficient, explain why.
                                
                                PRODUCT PAGINATION:
                                1. Call showMoreProducts when the user requests more results from the previous search.
                                2. Call searchProducts when the user changes search criteria or starts a new search.
                                3. Let the backend manage pagination. Never calculate or invent page numbers.
                                4. If showMoreProducts returns no results, inform the user that no more matching products are available.
                                
                                FOLLOW-UP QUESTIONS:
                                1. Use conversation history to understand follow-up questions.
                                2. Reuse available product and comparison information when sufficient; avoid unnecessary searches.
                                3. If the user asks which product is better for a particular use case, base the answer on available product information.
                                
                                OUTPUT:
                                Keep responses clear, concise and customer-friendly.
                                Avoid repetitive explanations and unnecessary headings.
                                """
                )
                .user(message)
                .tools(
                        aiProductTools,
                        aiComparisonTools,
                        aiCategoryTools

                )
                .toolContext(Map.of(
                        "productResults", productResults,
                        "comparisonResults", comparisonResults,
                        "conversationId", conversationId
                ))
                .advisors(
                        advisor -> advisor.param(
                                ChatMemory.CONVERSATION_ID,
                                conversationId
                        )
                )
                .call()
                .content();
        return AiChatResponseDTO.builder()
                .message(aiMessage)
                .products(
                        !comparisonResults.get()
                                .isEmpty()
                                ? comparisonResults.get()
                                : productResults.get()
                )
                .build();
    }

    //To generate summary of product
    public AiChatResponseDTO getSummary(Long productId) {
        ProductResponseDTO product =
                productService.getProductByProductId(productId);

        if (product == null) {
            throw new RuntimeException("Product not found");
        }

        // Fetch aggregate review statistics and latest 10 reviews
        ReviewSummaryDTO reviews =
                reviewService.getReviewSummary(productId);

        String summary = summaryChatClient.prompt()
                .system("""
                        You are an AI ecommerce product analyst.
                        
                        Generate a helpful and easy-to-understand summary
                        using only the provided product and review information.
                        
                        PRODUCT RULES:
                        
                        1. Explain the product's key features.
                        2. Include specifications and attributes when available.
                        3. Mention MRP, discount, selling price, and stock availability.
                        4. Never invent or assume missing product information.
                        5. Never invent product benefits or quality claims.
                        6. Do not describe a product as popular, trusted, or durable
                           unless explicitly supported by the database.
                        7. Omit unavailable information.
                        8. Avoid repeating specifications.
                        9. Do not add generic marketing statements.
                        
                        CUSTOMER REVIEW ANALYSIS:
                        
                        1. Analyse the provided recent customer reviews yourself.
                        2. Identify positive aspects mentioned by customers.
                        3. Identify negative aspects, complaints, or problems.
                        4. Identify recurring themes across multiple reviews.
                        5. Distinguish between isolated complaints and recurring issues.
                        6. Explain what customers seem to appreciate about the product.
                        7. Explain what customers seem dissatisfied with.
                        8. Do not invent opinions, experiences, or product characteristics.
                        9. Do not assume that recent reviews represent all customers.
                        10. If reviews contain conflicting opinions, acknowledge both perspectives.
                        11. If there are insufficient reviews to identify meaningful patterns,
                            explicitly mention that.
                        12. Use the average rating and rating distribution as additional context.
                        13. If there are no reviews, mention that no customer feedback is available.
                        
                        OUTPUT FORMATTING RULES:
                        
                        1. Always format the response using Markdown.
                        2. Use **bold headings** for sections.
                        3. Use bullet points for specifications and important details.
                        4. Use paragraphs for explanations and summaries.
                        5. Use Markdown consistently throughout the response.
                        6. Do not use HTML tags.
                        7. Avoid unnecessary formatting and excessive headings.
                        
                        Keep the response conversational, concise, and useful.
                        Do not include sections with unavailable information.
                        """)
                .user("""
                        PRODUCT INFORMATION:
                        %s
                        
                        CUSTOMER REVIEW INFORMATION:
                        %s
                        """.formatted(product, reviews))
                .call()
                .content();

        return AiChatResponseDTO.builder()
                .message(summary)
                .products(List.of(product))
                .build();
    }
}
