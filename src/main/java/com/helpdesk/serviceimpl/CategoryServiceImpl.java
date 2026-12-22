package com.helpdesk.serviceimpl;

import com.helpdesk.dto.category.CategoryRequest;
import com.helpdesk.dto.category.CategoryResponse;
import com.helpdesk.entities.Category;
import com.helpdesk.exceptions.ConflictException;
import com.helpdesk.exceptions.ResourceNotFoundException;
import com.helpdesk.mappers.CategoryMapper;
import com.helpdesk.repositories.CategoryRepository;
import com.helpdesk.services.CategoryService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CategoryServiceImpl implements CategoryService {

    private final CategoryRepository categoryRepository;
    private final CategoryMapper categoryMapper;

    @Override
    public List<CategoryResponse> list() {
        return categoryRepository.findAllByOrderByNameAsc().stream().map(categoryMapper::toResponse).toList();
    }

    @Override
    @Transactional
    public CategoryResponse create(CategoryRequest request) {
        return save(new Category(), request);
    }

    @Override
    @Transactional
    public CategoryResponse update(Long id, CategoryRequest request) {
        return save(find(id), request);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        Category category = find(id);
        try {
            categoryRepository.delete(category);
            categoryRepository.flush();
        } catch (DataIntegrityViolationException e) {
            throw new ConflictException("This category is used by tickets");
        }
    }

    private CategoryResponse save(Category category, CategoryRequest request) {
        category.setName(request.name().trim());
        category.setDescription(Texts.blankToNull(request.description()));
        try {
            return categoryMapper.toResponse(categoryRepository.saveAndFlush(category));
        } catch (DataIntegrityViolationException e) {
            throw new ConflictException("A category with this name already exists");
        }
    }

    private Category find(Long id) {
        return categoryRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Category", id));
    }
}
