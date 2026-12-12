package com.nhauyen.flower.service;

import com.nhauyen.flower.dto.CategoryForm;
import com.nhauyen.flower.entity.Category;
import com.nhauyen.flower.repository.CategoryRepository;
import com.nhauyen.flower.repository.ProductRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
public class CategoryService {

    private final CategoryRepository categoryRepository;
    private final ProductRepository productRepository;

    public CategoryService(CategoryRepository categoryRepository, ProductRepository productRepository) {
        this.categoryRepository = categoryRepository;
        this.productRepository = productRepository;
    }

    @Transactional(readOnly = true)
    public List<Category> findAll() {
        return categoryRepository.findAll(Sort.by(Sort.Direction.ASC, "id"));
    }

    @Transactional(readOnly = true)
    public Optional<Category> findById(Long id) {
        return categoryRepository.findById(id);
    }

    @Transactional(readOnly = true)
    public Optional<CategoryForm> getCategoryForm(Long id) {
        return categoryRepository.findById(id).map(c -> {
            CategoryForm form = new CategoryForm();
            form.setId(c.getId());
            form.setName(c.getName());
            return form;
        });
    }

    @Transactional
    public Category saveCategory(CategoryForm form) {
        Category category = form.getId() != null
                ? categoryRepository.findById(form.getId()).orElseThrow(() -> new IllegalArgumentException("Không tìm thấy danh mục #" + form.getId()))
                : new Category();
        category.setName(form.getName().trim());
        return categoryRepository.save(category);
    }

    @Transactional
    public void deleteCategory(Long id) {
        if (!categoryRepository.existsById(id)) {
            throw new IllegalArgumentException("Danh mục #" + id + " không tồn tại.");
        }
        if (productRepository.countByCategoryId(id) > 0) {
            throw new IllegalStateException("Không thể xóa danh mục đang có sản phẩm.");
        }
        categoryRepository.deleteById(id);
    }
}
