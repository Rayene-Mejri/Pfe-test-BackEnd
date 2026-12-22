package com.helpdesk.services;

import com.helpdesk.dto.category.CategoryRequest;
import com.helpdesk.dto.category.CategoryResponse;
import java.util.List;

public interface CategoryService {

    List<CategoryResponse> list();

    CategoryResponse create(CategoryRequest request);

    CategoryResponse update(Long id, CategoryRequest request);

    void delete(Long id);
}
