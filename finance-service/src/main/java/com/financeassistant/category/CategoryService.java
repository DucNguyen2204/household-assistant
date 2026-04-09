package com.financeassistant.category;

import java.util.List;
import java.util.UUID;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.financeassistant.category.dto.CategoryResponse;
import com.financeassistant.category.dto.CreateCategoryRequest;
import com.financeassistant.category.dto.UpdateCategoryRequest;
import com.financeassistant.shared.exception.DuplicateResourceException;
import com.financeassistant.shared.exception.ResourceNotFoundException;
import com.financeassistant.shared.exception.UnauthorizedException;
import com.financeassistant.user.User;
import com.financeassistant.user.UserRepository;

@Service
@RequiredArgsConstructor
public class CategoryService {

    private final CategoryRepository categoryRepository;
    private final UserRepository userRepository;

    public List<CategoryResponse> listCategories(UUID userId) {
        return categoryRepository.findAllVisibleToUser(userId)
                .stream()
                .map(CategoryResponse::from)
                .toList();
    }

    @Transactional
    public CategoryResponse createCategory(UUID userId, CreateCategoryRequest request) {
        if (categoryRepository.existsByNameAndUserId(request.name(), userId)) {
            throw new DuplicateResourceException("Category already exists: " + request.name());
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        Category category = Category.builder()
                .user(user)
                .name(request.name())
                .type(request.type())
                .color(request.color())
                .icon(request.icon())
                .build();

        return CategoryResponse.from(categoryRepository.save(category));
    }

    @Transactional
    public CategoryResponse updateCategory(UUID userId, UUID categoryId, UpdateCategoryRequest request) {
        Category category = categoryRepository.findById(categoryId)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found"));

        if (category.isSystem()) {
            throw new UnauthorizedException("Cannot modify system categories");
        }
        if (category.getUser() == null || !category.getUser().getId().equals(userId)) {
            throw new UnauthorizedException("Category does not belong to user");
        }

        category.setName(request.name());
        category.setType(request.type());
        category.setColor(request.color());
        category.setIcon(request.icon());

        return CategoryResponse.from(categoryRepository.save(category));
    }

    @Transactional
    public void deleteCategory(UUID userId, UUID categoryId) {
        Category category = categoryRepository.findById(categoryId)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found"));

        if (category.isSystem()) {
            throw new UnauthorizedException("Cannot delete system categories");
        }
        if (category.getUser() == null || !category.getUser().getId().equals(userId)) {
            throw new UnauthorizedException("Category does not belong to user");
        }

        categoryRepository.deleteById(categoryId);
    }
}
