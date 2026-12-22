package com.helpdesk.mappers;

import com.helpdesk.dto.category.CategoryResponse;
import com.helpdesk.entities.Category;
import org.springframework.stereotype.Component;

@Component
public class CategoryMapper {

    public CategoryResponse toResponse(Category c) {
        return new CategoryResponse(c.getId(), c.getName(), c.getDescription());
    }
}
