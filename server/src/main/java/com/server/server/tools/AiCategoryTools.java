package com.server.server.tools;

import com.server.server.dto.CategoryResponseDTO;
import com.server.server.service.CategoryService;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
@RequiredArgsConstructor
public class AiCategoryTools {

    private final CategoryService categoryService;

    @Tool(description = """
            Retrieve all available product categories from the database,
            including nested categories.
            
            MUST be called before searchProducts whenever the user
            specifies a product category and its ID is not already known.
            
            Always use the returned category IDs.
            Never invent category names or IDs.
            """)
    public List<CategoryResponseDTO> getCategories() {

        List<CategoryResponseDTO> result = new ArrayList<>();

        for (CategoryResponseDTO category : categoryService.getAllCategories()) {
            flattenCategories(category, result);
        }
        System.out.println("Retrieved categories: " + result.size());
        return result;
    }

    private void flattenCategories(
            CategoryResponseDTO category,
            List<CategoryResponseDTO> result
    ) {
        result.add(category);

        if (category.getChildren() != null) {
            for (CategoryResponseDTO child : category.getChildren()) {
                flattenCategories(child, result);
            }
        }
    }
}
