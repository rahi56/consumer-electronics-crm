
package com.rahim.crm.product.repository;

import com.rahim.crm.product.entity.Product;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ProductRepository extends JpaRepository<Product, Long> {

    List<Product> findByActiveTrueOrderByNameAsc();

    List<Product> findByCategoryIgnoreCaseAndActiveTrueOrderByNameAsc(
            String category
    );

    boolean existsByModelBarcodeIgnoreCase(String modelBarcode);

    Optional<Product> findByModelBarcodeIgnoreCase(String modelBarcode);
}
