
package com.rahim.crm.product.service;

import com.rahim.crm.product.dto.ProductRequest;
import com.rahim.crm.product.dto.ProductResponse;
import com.rahim.crm.product.entity.Product;
import com.rahim.crm.product.repository.ProductRepository;

import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Objects;

@Service
@Transactional
public class ProductService {

    private final ProductRepository productRepository;

    public ProductService(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    public ProductResponse createProduct(ProductRequest request) {

        String barcode = normalizeBarcode(request.getModelBarcode());
        checkDuplicateBarcode(barcode, null);

        Product product = new Product();
        mapRequestToEntity(request, product);

        return mapToResponse(productRepository.save(product));
    }

    public ProductResponse updateProduct(Long productId, ProductRequest request) {

        Product product = getProductEntity(productId);

        String barcode = normalizeBarcode(request.getModelBarcode());
        checkDuplicateBarcode(barcode, productId);

        mapRequestToEntity(request, product);

        return mapToResponse(productRepository.save(product));
    }

    @Transactional(readOnly = true)
    public ProductResponse getProduct(Long productId) {
        return mapToResponse(getProductEntity(productId));
    }

    @Transactional(readOnly = true)
    public List<ProductResponse> getAllProducts() {
        return productRepository.findAll(Sort.by("name").ascending())
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ProductResponse> getActiveProducts() {
        return productRepository.findByActiveTrueOrderByNameAsc()
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    // Admin and Customer: Find active product by barcode
    @Transactional(readOnly = true)
    public ProductResponse getProductByBarcode(String barcode) {

        String normalizedBarcode = normalizeBarcode(barcode);

        Product product = productRepository
                .findByModelBarcodeIgnoreCase(normalizedBarcode)
                .filter(Product::isActive)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Active product not found with this barcode"
                ));

        return mapToResponse(product);
    }

    public void deactivateProduct(Long productId) {
        Product product = getProductEntity(productId);
        product.setActive(false);
        productRepository.save(product);
    }

    public void activateProduct(Long productId) {
        Product product = getProductEntity(productId);
        product.setActive(true);
        productRepository.save(product);
    }

    private Product getProductEntity(Long productId) {
        return productRepository.findById(productId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Product not found"
                ));
    }

    private void checkDuplicateBarcode(String barcode, Long currentProductId) {

        productRepository.findByModelBarcodeIgnoreCase(barcode)
                .ifPresent(existing -> {
                    if (!Objects.equals(existing.getId(), currentProductId)) {
                        throw new ResponseStatusException(
                                HttpStatus.CONFLICT,
                                "A product with this barcode already exists"
                        );
                    }
                });
    }

    private String normalizeBarcode(String barcode) {

        if (barcode == null || barcode.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Product barcode is required"
            );
        }

        return barcode.trim();
    }

    private void mapRequestToEntity(ProductRequest request, Product product) {

        product.setName(request.getName().trim());
        product.setBrand(request.getBrand().trim());
        product.setCategory(request.getCategory().trim());
        product.setModel(request.getModel().trim());
        product.setModelBarcode(normalizeBarcode(request.getModelBarcode()));
        product.setDescription(request.getDescription());
        product.setWarrantyDurationMonths(
                request.getWarrantyDurationMonths()
        );
    }

    private ProductResponse mapToResponse(Product product) {

        return new ProductResponse(
                product.getId(),
                product.getName(),
                product.getBrand(),
                product.getCategory(),
                product.getModel(),
                product.getModelBarcode(),
                product.getDescription(),
                product.getWarrantyDurationMonths(),
                product.isActive(),
                product.getCreatedAt(),
                product.getUpdatedAt()
        );
    }
}
