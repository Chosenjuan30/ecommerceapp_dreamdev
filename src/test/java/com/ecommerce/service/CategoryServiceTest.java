package com.ecommerce.service;

import com.ecommerce.entity.Category;
import com.ecommerce.exception.BadRequestException;
import com.ecommerce.exception.ConflictException;
import com.ecommerce.exception.ResourceNotFoundException;
import com.ecommerce.repository.CategoryRepository;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.*;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("CategoryService CRUD Tests — DreamDev ECommerce")
class CategoryServiceTest {

    @Mock private CategoryRepository categoryRepository;
    @InjectMocks private CategoryService categoryService;

    private UUID catId;
    private Category testCategory;

    @BeforeEach
    void setUp() {
        catId = UUID.randomUUID();
        testCategory = spy(Category.builder()
                .name("Electronics").description("All electronics")
                .active(true).subcategories(new ArrayList<>()).build());
        when(testCategory.getId()).thenReturn(catId);
    }

    @Nested
    @DisplayName("CREATE — createCategory()")
    class CreateTests {

        @Test
        @DisplayName("✅ Should create root category")
        void shouldCreateRootCategory() {
            when(categoryRepository.findAll()).thenReturn(List.of());
            when(categoryRepository.save(any())).thenReturn(testCategory);

            Category result = categoryService.createCategory("Electronics", "All electronics", null, null);

            assertThat(result.getName()).isEqualTo("Electronics");
            assertThat(result.isActive()).isTrue();
            verify(categoryRepository).save(any());
        }

        @Test
        @DisplayName("❌ Should throw ConflictException for duplicate name")
        void shouldThrowForDuplicateName() {
            when(categoryRepository.findAll()).thenReturn(List.of(testCategory));
            assertThatThrownBy(() -> categoryService.createCategory("Electronics", null, null, null))
                    .isInstanceOf(ConflictException.class)
                    .hasMessageContaining("already exists");
        }

        @Test
        @DisplayName("✅ Should create subcategory with valid parent")
        void shouldCreateSubcategory() {
            UUID parentId = UUID.randomUUID();
            Category parent = spy(Category.builder().name("Electronics").active(true)
                    .subcategories(new ArrayList<>()).build());
            when(parent.getId()).thenReturn(parentId);

            when(categoryRepository.findAll()).thenReturn(List.of());
            when(categoryRepository.findById(parentId)).thenReturn(Optional.of(parent));
            when(categoryRepository.save(any())).thenReturn(testCategory);

            Category result = categoryService.createCategory("Smartphones", "All phones", null, parentId);
            assertThat(result).isNotNull();
        }

        @Test
        @DisplayName("❌ Should throw ResourceNotFoundException for invalid parentId")
        void shouldThrowForInvalidParent() {
            UUID badParent = UUID.randomUUID();
            when(categoryRepository.findAll()).thenReturn(List.of());
            when(categoryRepository.findById(badParent)).thenReturn(Optional.empty());
            assertThatThrownBy(() -> categoryService.createCategory("Sub", null, null, badParent))
                    .isInstanceOf(ResourceNotFoundException.class);
        }
    }

    @Nested
    @DisplayName("READ — getCategoryById()")
    class ReadTests {

        @Test
        @DisplayName("✅ Should return category by ID")
        void shouldReturnCategory() {
            when(categoryRepository.findById(catId)).thenReturn(Optional.of(testCategory));
            Category result = categoryService.getCategoryById(catId);
            assertThat(result.getName()).isEqualTo("Electronics");
        }

        @Test
        @DisplayName("❌ Should throw for unknown ID")
        void shouldThrowForUnknownId() {
            UUID unknown = UUID.randomUUID();
            when(categoryRepository.findById(unknown)).thenReturn(Optional.empty());
            assertThatThrownBy(() -> categoryService.getCategoryById(unknown))
                    .isInstanceOf(ResourceNotFoundException.class);
        }
    }

    @Nested
    @DisplayName("UPDATE — updateCategory()")
    class UpdateTests {

        @Test
        @DisplayName("✅ Should update name and description")
        void shouldUpdateCategory() {
            when(categoryRepository.findById(catId)).thenReturn(Optional.of(testCategory));
            when(categoryRepository.save(any())).thenReturn(testCategory);

            categoryService.updateCategory(catId, "Updated Electronics", "New desc", null, null);

            assertThat(testCategory.getName()).isEqualTo("Updated Electronics");
            assertThat(testCategory.getDescription()).isEqualTo("New desc");
            verify(categoryRepository).save(testCategory);
        }

        @Test
        @DisplayName("✅ Should deactivate a category")
        void shouldDeactivateCategory() {
            when(categoryRepository.findById(catId)).thenReturn(Optional.of(testCategory));
            when(categoryRepository.save(any())).thenReturn(testCategory);

            categoryService.updateCategory(catId, null, null, null, false);
            assertThat(testCategory.isActive()).isFalse();
        }
    }

    @Nested
    @DisplayName("DELETE — deleteCategory()")
    class DeleteTests {

        @Test
        @DisplayName("✅ Should soft-delete a leaf category")
        void shouldSoftDeleteLeafCategory() {
            testCategory.getSubcategories().clear();
            when(categoryRepository.findById(catId)).thenReturn(Optional.of(testCategory));
            when(categoryRepository.save(any())).thenReturn(testCategory);

            categoryService.deleteCategory(catId);

            assertThat(testCategory.isDeleted()).isTrue();
            assertThat(testCategory.isActive()).isFalse();
        }

        @Test
        @DisplayName("❌ Should throw when deleting a category with subcategories")
        void shouldThrowWhenHasSubcategories() {
            Category sub = Category.builder().name("Sub").build();
            testCategory.getSubcategories().add(sub);
            when(categoryRepository.findById(catId)).thenReturn(Optional.of(testCategory));

            assertThatThrownBy(() -> categoryService.deleteCategory(catId))
                    .isInstanceOf(BadRequestException.class)
                    .hasMessageContaining("subcategories");
        }
    }
}
