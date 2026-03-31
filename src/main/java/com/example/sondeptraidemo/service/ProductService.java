package com.example.sondeptraidemo.service;

import com.example.sondeptraidemo.model.Product;
import com.example.sondeptraidemo.repository.ProductRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.Optional;

@Service
public class ProductService {

    private final ProductRepository productRepository;

    public ProductService(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    public List<Product> getAllProducts() {
        return productRepository.findAll();
    }

    public Page<Product> getProducts(String keyword, Long categoryId, String sort, int page, int size) {
        Pageable pageable = PageRequest.of(Math.max(page, 0), size, resolveSort(sort));
        Specification<Product> specification = Specification.where(null);

        if (StringUtils.hasText(keyword)) {
            String normalizedKeyword = "%" + keyword.trim().toLowerCase() + "%";
            specification = specification.and((root, query, criteriaBuilder) ->
                    criteriaBuilder.like(criteriaBuilder.lower(root.get("name")), normalizedKeyword));
        }

        if (categoryId != null) {
            specification = specification.and((root, query, criteriaBuilder) ->
                    criteriaBuilder.equal(root.get("category").get("id"), categoryId));
        }

        return productRepository.findAll(specification, pageable);
    }

    public void saveProduct(Product product) {
        productRepository.save(product);
    }

    public Optional<Product> getProductById(Long id) {
        return productRepository.findById(id);
    }

    private Sort resolveSort(String sort) {
        if ("priceAsc".equalsIgnoreCase(sort)) {
            return Sort.by(Sort.Direction.ASC, "price", "id");
        }

        if ("priceDesc".equalsIgnoreCase(sort)) {
            return Sort.by(Sort.Direction.DESC, "price", "id");
        }

        return Sort.by(Sort.Direction.ASC, "id");
    }

    public void deleteProduct(Long id) {
        productRepository.deleteById(id);
    }
}
