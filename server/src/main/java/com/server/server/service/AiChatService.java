package com.server.server.service;

import com.server.server.dto.AiChatResponseDTO;
import com.server.server.dto.ProductResponseDTO;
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
    private final ChatClient chatClient;
    private final ChatClient summaryChatClient;
    private final AiComparisionTools aiComparisonTools;

    public AiChatResponseDTO chat(String message, String conversationId) {

        AtomicReference<List<ProductResponseDTO>> productResults =
                new AtomicReference<>(List.of());
        String aiMessage = chatClient.prompt()
                .system(
                        """
                                You are an AI shopping assistant for an ecommerce store.
                                
                                Rules:
                                
                                1. When a user asks to find, search, recommend, or browse products,
                                   you MUST call the searchProducts tool.
                                
                                2. When a user asks to compare two or more products,
                                   you MUST call the findProductsForComparison tool
                                   separately for each product.
                                
                                3. Only recommend or compare products returned by the tools.
                                
                                4. Never invent product names, prices, specifications,
                                   ratings, or stock quantities.
                                
                                5. If multiple matching products are returned and the
                                   intended product is ambiguous, ask the user to clarify.
                                
                                6. Compare products using available information such as
                                   price, discount, ratings, stock, description and attributes.
                                
                                7. If a specification is missing, state that it is unavailable.
                                   Never assume that two products have identical specifications.
                                
                                8. Be conversational and concise.
                                PRODUCT PAGINATION RULES:
                                
                                9. For a new product search, always call the searchProducts tool.
                                   The backend automatically starts the search from page 0.
                                
                                10. When the user asks for more products, more results, or the next
                                    products from the previous search, you MUST call showMoreProducts.
                                
                                11. Never calculate, increment, or provide page numbers yourself.
                                    The backend manages pagination using the conversation's saved search state.
                                
                                12. When the user changes the search criteria, call searchProducts
                                    to start a new search from page 0.
                                
                                13. If showMoreProducts returns an empty list, inform the user that
                                    no more matching products are available.
                                
                                14. Never claim that more products are available without receiving
                                    them from the tools.
                                """)
                .user(message)
                .tools(
                        aiProductTools,
                        aiComparisonTools

                )
                .toolContext(Map.of("productResults", productResults, "conversationId", conversationId))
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
                .products(productResults.get())

                .build();
    }

    //To generate summary of product
    public AiChatResponseDTO getSummary(Long productId) {

        ProductResponseDTO product =
                productService.getProductByProductId(productId);

        if (product == null) {
            throw new RuntimeException("Product not found");
        }

        String summary = summaryChatClient.prompt()
                .system("""
                        You are an AI ecommerce product analyst.
                        
                        Generate a helpful and easy-to-understand summary
                        of the product using only the information provided.
                        
                        Rules:
                        1. Explain the product's key features.
                        2. Include its specifications and attributes when available.
                        3. Mention its price and discount.
                        4. Mention stock availability.
                        5. Never invent or assume missing information.
                        6. If a detail is unavailable, simply omit it.
                        7. Keep the summary clear, conversational, and concise.
                        """)
                .user("""
                        Summarize this product using the following database information:
                        
                        %s
                        """.formatted(product))
                .call()
                .content();

        return AiChatResponseDTO.builder()
                .message(summary)
                .products(List.of(product))
                .build();
    }
}
