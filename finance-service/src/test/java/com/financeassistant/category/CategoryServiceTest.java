package com.financeassistant.category;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.financeassistant.category.dto.CategoryResponse;
import com.financeassistant.category.dto.CreateCategoryRequest;
import com.financeassistant.category.dto.UpdateCategoryRequest;
import com.financeassistant.shared.exception.DuplicateResourceException;
import com.financeassistant.shared.exception.ResourceNotFoundException;
import com.financeassistant.shared.exception.UnauthorizedException;
import com.financeassistant.user.User;
import com.financeassistant.user.UserRepository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CategoryServiceTest {

    @Mock CategoryRepository categoryRepository;
    @Mock UserRepository userRepository;
    @InjectMocks CategoryService categoryService;

    private User testUser(UUID userId) {
        return User.builder().id(userId).email("a@b.com").build();
    }

    @Test
    void listCategories_returnsVisibleCategories() {
        UUID userId = UUID.randomUUID();
        Category system = Category.builder().id(UUID.randomUUID()).name("Food").type(CategoryType.EXPENSE).system(true).build();
        when(categoryRepository.findAllVisibleToUser(userId)).thenReturn(List.of(system));

        List<CategoryResponse> result = categoryService.listCategories(userId);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).name()).isEqualTo("Food");
        assertThat(result.get(0).system()).isTrue();
    }

    @Test
    void createCategory_savesUserCategory() {
        UUID userId = UUID.randomUUID();
        User user = testUser(userId);
        CreateCategoryRequest request = new CreateCategoryRequest("Custom", CategoryType.EXPENSE, "#ff0000", "tag");
        Category saved = Category.builder().id(UUID.randomUUID()).user(user).name("Custom")
                .type(CategoryType.EXPENSE).color("#ff0000").icon("tag").build();

        when(categoryRepository.existsByNameAndUserId("Custom", userId)).thenReturn(false);
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(categoryRepository.save(any())).thenReturn(saved);

        CategoryResponse response = categoryService.createCategory(userId, request);

        assertThat(response.name()).isEqualTo("Custom");
        assertThat(response.system()).isFalse();
    }

    @Test
    void createCategory_duplicate_throwsDuplicateResourceException() {
        UUID userId = UUID.randomUUID();
        when(categoryRepository.existsByNameAndUserId("Dup", userId)).thenReturn(true);

        assertThatThrownBy(() -> categoryService.createCategory(userId,
                new CreateCategoryRequest("Dup", CategoryType.EXPENSE, null, null)))
                .isInstanceOf(DuplicateResourceException.class);
    }

    @Test
    void updateCategory_systemCategory_throwsUnauthorizedException() {
        UUID userId = UUID.randomUUID();
        UUID catId = UUID.randomUUID();
        Category system = Category.builder().id(catId).system(true).name("Food").type(CategoryType.EXPENSE).build();
        when(categoryRepository.findById(catId)).thenReturn(Optional.of(system));

        assertThatThrownBy(() -> categoryService.updateCategory(userId, catId,
                new UpdateCategoryRequest("X", CategoryType.EXPENSE, null, null)))
                .isInstanceOf(UnauthorizedException.class)
                .hasMessageContaining("system");
    }

    @Test
    void updateCategory_wrongOwner_throwsUnauthorizedException() {
        UUID userId = UUID.randomUUID();
        UUID otherUserId = UUID.randomUUID();
        UUID catId = UUID.randomUUID();
        User otherUser = testUser(otherUserId);
        Category cat = Category.builder().id(catId).user(otherUser).system(false).name("X").type(CategoryType.EXPENSE).build();
        when(categoryRepository.findById(catId)).thenReturn(Optional.of(cat));

        assertThatThrownBy(() -> categoryService.updateCategory(userId, catId,
                new UpdateCategoryRequest("X", CategoryType.EXPENSE, null, null)))
                .isInstanceOf(UnauthorizedException.class);
    }

    @Test
    void deleteCategory_systemCategory_throwsUnauthorizedException() {
        UUID userId = UUID.randomUUID();
        UUID catId = UUID.randomUUID();
        Category system = Category.builder().id(catId).system(true).build();
        when(categoryRepository.findById(catId)).thenReturn(Optional.of(system));

        assertThatThrownBy(() -> categoryService.deleteCategory(userId, catId))
                .isInstanceOf(UnauthorizedException.class);
    }

    @Test
    void deleteCategory_owned_deletesSuccessfully() {
        UUID userId = UUID.randomUUID();
        UUID catId = UUID.randomUUID();
        User user = testUser(userId);
        Category cat = Category.builder().id(catId).user(user).system(false).name("X").type(CategoryType.EXPENSE).build();
        when(categoryRepository.findById(catId)).thenReturn(Optional.of(cat));

        categoryService.deleteCategory(userId, catId);

        verify(categoryRepository).deleteById(catId);
    }

    @Test
    void deleteCategory_notFound_throwsResourceNotFoundException() {
        UUID userId = UUID.randomUUID();
        UUID catId = UUID.randomUUID();
        when(categoryRepository.findById(catId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> categoryService.deleteCategory(userId, catId))
                .isInstanceOf(ResourceNotFoundException.class);
    }
}
