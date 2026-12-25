
package com.rahim.crm.product.repository;

import com.rahim.crm.product.entity.ProductSale;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ProductSaleRepository extends JpaRepository<ProductSale, Long> {

    Optional<ProductSale> findBySerialNumberIgnoreCase(String serialNumber);

    Optional<ProductSale> findByUnitBarcode(String unitBarcode);

    boolean existsBySerialNumberIgnoreCase(String serialNumber);

    boolean existsByUnitBarcode(String unitBarcode);

    List<ProductSale> findByCustomer_IdOrderBySaleDateDesc(Long customerId);

    List<ProductSale> findByProduct_IdOrderBySaleDateDesc(Long productId);

    List<ProductSale> findByBranch_IdOrderBySaleDateDesc(Long branchId);

    List<ProductSale> findBySaleStatusOrderBySaleDateDesc(
            ProductSale.SaleStatus saleStatus
    );
}
