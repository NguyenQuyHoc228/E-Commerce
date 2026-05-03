package group5.webapp.FinalProjectOOP.services;

import group5.webapp.FinalProjectOOP.models.Bill;
import group5.webapp.FinalProjectOOP.models.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Slice;
import org.springframework.data.repository.query.Param;

import java.sql.Date;
import java.util.List;
import java.util.Optional;

public interface BillService {
    // Các phương thức hiện có giữ nguyên
    Optional<Bill> findByUserAndStatus(User user, Integer status);
    void saveBill(Bill bill);
    List<Bill> findAll();
    List<Bill> findAllByDate(@Param("year1") String year1, @Param("year2") String year2);
    List<Bill> findAllByUserAndStatus(User user, int status);
    List<Bill> findAllByStatus(int status);
    Slice<Bill> PagingAllBillByStatus(int offset, int pageSize, int role);
    void deleteBill(int id);
    Bill getBillById(Integer id);

    // Thêm các phương thức mới cho báo cáo thống kê
    List<Bill> getBillsByDateRange(Date startDate, Date endDate);
    Double getTotalRevenueByDateRange(Date startDate, Date endDate);
}