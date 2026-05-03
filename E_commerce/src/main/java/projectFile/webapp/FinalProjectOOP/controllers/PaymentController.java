package group5.webapp.FinalProjectOOP.controllers;

import group5.webapp.FinalProjectOOP.models.*;
import group5.webapp.FinalProjectOOP.services.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpSession;
import java.sql.Date;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Controller
public class PaymentController {

    @Autowired
    private VNPayService vnPayService;

    @Autowired
    private BillService billService;

    @Autowired
    private BillDetailService billDetailService;

    @Autowired
    private AddressService addressService;

    @Autowired
    private CardService cardService;

    @Autowired
    private CustomerInfoService customerInfoService;

    @Autowired
    private ProductService productService;

    // Xử lý thanh toán qua VNPay
    @PostMapping("/submit-vnpay-payment")
    public String submitVNPayPayment(
            @RequestParam(required = false, name = "address") String address,
            @RequestParam(required = false, name = "card") String card,
            @RequestParam(required = false, name = "email") String email,
            HttpServletRequest request,
            RedirectAttributes attributes) throws Exception {
        HttpSession session = request.getSession();
        User user = (User) session.getAttribute("account");

        if (user == null) {
            return "redirect:/login";
        }

        Optional<Bill> billCheck = billService.findByUserAndStatus(user, -1);
        if (!billCheck.isPresent()) {
            attributes.addFlashAttribute("message", "Vui lòng đặt hàng trước khi thanh toán !!!");
            return "redirect:/cart";
        }

        Bill bill = billCheck.get();
        double amount = bill.getTotal();
        String orderInfo = "Thanh toan don hang " + bill.getId();
        String billId = String.valueOf(bill.getId());

        // Lưu thông tin vào session để sử dụng sau khi thanh toán thành công
        session.setAttribute("paymentAddress", address);
        session.setAttribute("paymentCard", card);
        session.setAttribute("paymentEmail", email);

        // Tạo URL thanh toán VNPay
        String paymentUrl = vnPayService.createPaymentUrl(request, amount, orderInfo, billId);
        return "redirect:" + paymentUrl;
    }

    // Xử lý kết quả trả về từ VNPay
    @GetMapping("/vnpay-payment-return")
    public String handleVNPayReturn(HttpServletRequest request, Model model, RedirectAttributes attributes) throws Exception {
        HttpSession session = request.getSession();
        User user = (User) session.getAttribute("account");

        if (user == null) {
            return "redirect:/login";
        }

        // Kiểm tra tính toàn vẹn dữ liệu
        boolean isValid = vnPayService.verifyReturn(request);
        if (!isValid) {
            attributes.addFlashAttribute("message", "Dữ liệu trả về từ VNPay không hợp lệ!");
            return "redirect:/cart";
        }

        String responseCode = request.getParameter("vnp_ResponseCode");
        String transactionNo = request.getParameter("vnp_TransactionNo");

        // Lấy thông tin từ session
        String address = (String) session.getAttribute("paymentAddress");
        String email = (String) session.getAttribute("paymentEmail");

        Optional<Bill> billCheck = billService.findByUserAndStatus(user, -1);
        if (!billCheck.isPresent()) {
            attributes.addFlashAttribute("message", "Không tìm thấy giỏ hàng!");
            return "redirect:/cart";
        }

        Bill bill = billCheck.get();

        if ("00".equals(responseCode)) {
            // Thanh toán thành công
            Date date = Date.valueOf(LocalDate.now());
            bill.setDate(date);
            bill.setStatus(1); // Cập nhật trạng thái hóa đơn thành "Đã thanh toán"
            bill.setTransactionNo(transactionNo); // Lưu mã giao dịch

            // Cập nhật số lượng sản phẩm
            List<BillDetail> listBillDetail = billDetailService.findAllByBillId(bill);
            for (BillDetail bd : listBillDetail) {
                Product product = bd.getProductId();
                int newAmount = product.getAmount() + bd.getQuantity();
                if (newAmount > product.getQuantity()) {
                    attributes.addFlashAttribute("message", "Thanh toán thất bại do số lượng sản phẩm không đủ!");
                    return "redirect:/cart";
                }
                product.setAmount(newAmount);
                productService.saveProduct(product);
            }

            billService.saveBill(bill);

            // Cập nhật thông tin khách hàng (email)
            CustomerInfo customerInfo = (CustomerInfo) session.getAttribute("info");
            if (customerInfo != null) {
                if (email != null && !email.isEmpty()) {
                    customerInfo.setEmail(email);
                    customerInfo.setUser(user);
                    customerInfoService.saveInfo(customerInfo);
                }
            } else {
                customerInfo = new CustomerInfo();
                customerInfo.setEmail(email);
                customerInfo.setUser(user);
                customerInfoService.saveInfo(customerInfo);
            }

            session.removeAttribute("info");
            session.setAttribute("info", customerInfo);

            // Lưu địa chỉ mới (nếu có)
            if (address != null && !address.isEmpty()) {
                Address newAddress = new Address();
                newAddress.setDescription(address);
                newAddress.setUser(user);
                addressService.saveAddress(newAddress);
            }

            // Xóa thông tin tạm trong session
            session.removeAttribute("paymentAddress");
            session.removeAttribute("paymentCard");
            session.removeAttribute("paymentEmail");

            return "redirect:/payment-success"; // Chuyển hướng đến trang thành công
        } else {
            // Thanh toán thất bại
            attributes.addFlashAttribute("message", "Thanh toán thất bại! Mã lỗi: " + responseCode);
            return "redirect:/cart";
        }
    }
}