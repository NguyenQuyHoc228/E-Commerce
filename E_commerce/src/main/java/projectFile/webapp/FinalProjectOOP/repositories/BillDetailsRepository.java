package group5.webapp.FinalProjectOOP.repositories;

import group5.webapp.FinalProjectOOP.models.Bill;
import group5.webapp.FinalProjectOOP.models.BillDetail;
import group5.webapp.FinalProjectOOP.models.Product;
import group5.webapp.FinalProjectOOP.models.keys.BillDetailKey;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.sql.Date;
import java.util.List;
import java.util.Optional;

public interface BillDetailsRepository extends JpaRepository<BillDetail, BillDetailKey> {
    Optional<BillDetail> findBillDetailsByProductIdAndBillId(Product productId, Bill billId);

    List<BillDetail> findAllByBillId(Bill billId);

    List<BillDetail> findAll();

    void deleteBillDetailByBillIdAndProductId(Bill bill, Product product);

    // Thêm phương thức mới
    @Query("SELECT bd FROM BillDetail bd JOIN bd.billId b WHERE b.date BETWEEN :startDate AND :endDate")
    List<BillDetail> findBillDetailsByDateRange(@Param("startDate") Date startDate, @Param("endDate") Date endDate);

    @Query("SELECT SUM(bd.quantity) FROM BillDetail bd JOIN bd.billId b WHERE b.date BETWEEN :startDate AND :endDate")
    Integer getTotalQuantityByDateRange(@Param("startDate") Date startDate, @Param("endDate") Date endDate);

    @Query("SELECT SUM(bd.quantity * p.price) FROM BillDetail bd JOIN bd.productId p JOIN bd.billId b WHERE b.date BETWEEN :startDate AND :endDate")
    Double getTotalRevenueDetailByDateRange(@Param("startDate") Date startDate, @Param("endDate") Date endDate);
}