package com.nhauyen.flower.service;

import com.nhauyen.flower.dto.ProductForm;
import com.nhauyen.flower.entity.Category;
import com.nhauyen.flower.entity.Product;
import com.nhauyen.flower.repository.CategoryRepository;
import com.nhauyen.flower.repository.OrderDetailRepository;
import com.nhauyen.flower.repository.ProductRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Optional;

@Service
public class ProductService {

    public static final int STOREFRONT_PAGE_SIZE = 12;
    public static final int ADMIN_PAGE_SIZE = 10;

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final OrderDetailRepository orderDetailRepository;
    private final ImageStorageService imageStorageService;

    public ProductService(ProductRepository productRepository,
                          CategoryRepository categoryRepository,
                          OrderDetailRepository orderDetailRepository,
                          ImageStorageService imageStorageService) {
        this.productRepository = productRepository;
        this.categoryRepository = categoryRepository;
        this.orderDetailRepository = orderDetailRepository;
        this.imageStorageService = imageStorageService;
    }

    @Transactional(readOnly = true)
    public Page<Product> getActiveCatalog(int page) {
        int safePage = Math.max(page, 0);
        Pageable pageable = PageRequest.of(safePage, STOREFRONT_PAGE_SIZE, Sort.by(Sort.Direction.DESC, "id"));
        Page<Product> result = productRepository.findByActiveTrue(pageable);
        if (result.getTotalPages() > 0 && safePage >= result.getTotalPages()) {
            return productRepository.findByActiveTrue(
                    PageRequest.of(result.getTotalPages() - 1, STOREFRONT_PAGE_SIZE, Sort.by(Sort.Direction.DESC, "id")));
        }
        return result;
    }

    @Transactional(readOnly = true)
    public Page<Product> searchActiveCatalog(String keyword, int page) {
        String trimmed = keyword != null ? keyword.trim() : "";
        if (!StringUtils.hasText(trimmed)) {
            return getActiveCatalog(page);
        }
        int safePage = Math.max(page, 0);
        Pageable pageable = PageRequest.of(safePage, STOREFRONT_PAGE_SIZE, Sort.by(Sort.Direction.DESC, "id"));
        Page<Product> result = productRepository.findByActiveTrueAndNameContainingIgnoreCase(trimmed, pageable);
        if (result.getTotalPages() > 0 && safePage >= result.getTotalPages()) {
            return productRepository.findByActiveTrueAndNameContainingIgnoreCase(trimmed,
                    PageRequest.of(result.getTotalPages() - 1, STOREFRONT_PAGE_SIZE, Sort.by(Sort.Direction.DESC, "id")));
        }
        return result;
    }

    @Transactional(readOnly = true)
    public Page<Product> getActiveCatalogByCategory(Long categoryId, int page) {
        int safePage = Math.max(page, 0);
        Pageable pageable = PageRequest.of(safePage, STOREFRONT_PAGE_SIZE, Sort.by(Sort.Direction.DESC, "id"));
        Page<Product> result = productRepository.findByActiveTrueAndCategoryId(categoryId, pageable);
        if (result.getTotalPages() > 0 && safePage >= result.getTotalPages()) {
            return productRepository.findByActiveTrueAndCategoryId(categoryId,
                    PageRequest.of(result.getTotalPages() - 1, STOREFRONT_PAGE_SIZE, Sort.by(Sort.Direction.DESC, "id")));
        }
        return result;
    }

    @Transactional(readOnly = true)
    public Optional<Product> findActiveProductWithCategory(Long id) {
        return productRepository.findWithCategoryById(id).filter(Product::isActive);
    }

    @Transactional(readOnly = true)
    public Page<Product> getAdminProducts(String keyword, int page) {
        int safePage = Math.max(page, 0);
        Pageable pageable = PageRequest.of(safePage, ADMIN_PAGE_SIZE, Sort.by(Sort.Direction.DESC, "id"));
        if (StringUtils.hasText(keyword)) {
            return productRepository.findByNameContainingIgnoreCase(keyword.trim(), pageable);
        }
        return productRepository.findAll(pageable);
    }

    @Transactional(readOnly = true)
    public Optional<ProductForm> getProductForm(Long id) {
        return productRepository.findWithCategoryById(id).map(p -> {
            ProductForm form = new ProductForm();
            form.setId(p.getId());
            form.setName(p.getName());
            form.setPrice(p.getPrice());
            form.setImage(p.getImage());
            form.setDescription(p.getDescription());
            form.setCategoryId(p.getCategory() != null ? p.getCategory().getId() : null);
            form.setActive(p.isActive());
            return form;
        });
    }

    @Transactional
    public Product saveProduct(ProductForm form, MultipartFile imageFile) throws IOException {
        Product product = form.getId() != null
                ? productRepository.findById(form.getId()).orElseThrow(() -> new IllegalArgumentException("Không tìm thấy sản phẩm #" + form.getId()))
                : new Product();

        product.setName(form.getName().trim());
        product.setPrice(form.getPrice());
        product.setDescription(form.getDescription() != null ? form.getDescription().trim() : null);
        product.setActive(form.isActive());

        if (form.getCategoryId() != null) {
            Category category = categoryRepository.findById(form.getCategoryId())
                    .orElseThrow(() -> new IllegalArgumentException("Danh mục không tồn tại."));
            product.setCategory(category);
        } else {
            product.setCategory(null);
        }

        if (imageFile != null && !imageFile.isEmpty()) {
            String storedFilename = imageStorageService.storeImage(imageFile);
            product.setImage(storedFilename);
            form.setImage(storedFilename);
        } else if (form.getId() == null && StringUtils.hasText(form.getImage())) {
            product.setImage(form.getImage());
        }

        Product saved = productRepository.save(product);
        return productRepository.findWithCategoryById(saved.getId()).orElse(saved);
    }

    @Transactional
    public String deleteOrDeactivateProduct(Long id) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Sản phẩm #" + id + " không tồn tại."));
        if (orderDetailRepository.existsByProductId(id)) {
            product.setActive(false);
            productRepository.save(product);
            return "Sản phẩm đã có trong đơn hàng trước đó nên đã được ẩn (ngừng kinh doanh).";
        }
        productRepository.delete(product);
        return "Đã xóa sản phẩm thành công.";
    }
}
