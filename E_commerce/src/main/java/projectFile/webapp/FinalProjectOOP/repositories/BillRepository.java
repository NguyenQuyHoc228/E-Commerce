package group5.webapp.FinalProjectOOP.repositories;

import group5.webapp.FinalProjectOOP.models.Bill;
import group5.webapp.FinalProjectOOP.models.User;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.sql.Date;
import java.util.List;
import java.util.Optional;

@Repository
public interface BillRepository extends JpaRepository<Bill, Integer> {

    Optional<Bill> findByUserAndStatus(User user, Integer status);

    List<Bill> findAll();
    @Query(nativeQuery = true, value = "SELECT * FROM bill WHERE bill.date <= :year2 AND bill.date >= :year1")
    List<Bill> findAllByDate(@Param("year1") String year1, @Param("year2") String year2);

    List<Bill> findAllByUserAndStatus(User user, int status);

    List<Bill> findAllByStatus(int status);

    void deleteBillById(int id);

    Slice<Bill> findAllByStatus(int status, Pageable pageable);

    // Thêm các phương thức mới cho báo cáo thống kê
    @Query("SELECT b FROM Bill b WHERE b.date BETWEEN :startDate AND :endDate")
    List<Bill> findBillsByDateRange(@Param("startDate") Date startDate, @Param("endDate") Date endDate);

    @Query("SELECT SUM(b.total) FROM Bill b WHERE b.date BETWEEN :startDate AND :endDate")
    Double getTotalRevenueByDateRange(@Param("startDate") Date startDate, @Param("endDate") Date endDate);
}