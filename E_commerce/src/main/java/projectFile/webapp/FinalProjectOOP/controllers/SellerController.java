package group5.webapp.FinalProjectOOP.controllers;

import group5.webapp.FinalProjectOOP.models.*;
import group5.webapp.FinalProjectOOP.services.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpSession;
import java.sql.Date;
import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Controller
@RequestMapping(value = "/seller")
public class SellerController {

    @Autowired
    UserService userService;

    @Autowired
    CustomerInfoService customerInfoService;

    @Autowired
    ProductService productService;

    @Autowired
    BillService billService;

    @Autowired
    BillDetailService billDetailService;

    @Autowired
    CategoryService categoryService;

    @RequestMapping(value = {"/", "/home", "/index"})
    public String HomePage(HttpServletRequest rq, Model model,
                           @RequestParam(required = false) String startDate,
                           @RequestParam(required = false) String endDate) {
        HttpSession session = rq.getSession();

        if (session != null && session.getAttribute("account") != null) {
            User user = (User) session.getAttribute("account");
            if (user.getRole() == 2) {
                // Xác định khoảng thời gian mặc định
            	Date start = startDate != null ? Date.valueOf(startDate) : java.sql.Date.valueOf(LocalDate.now().withDayOfMonth(1));
            	Date end = endDate != null ? Date.valueOf(endDate) : java.sql.Date.valueOf(LocalDate.now());

                // Lấy dữ liệu thống kê
                double totalRevenue = billService.getTotalRevenueByDateRange(start, end);
                int totalQuantity = billDetailService.getTotalQuantityByDateRange(start, end);
                List<Bill> listAllBill = billService.getBillsByDateRange(start, end);
                int countInvoice = listAllBill.size();

                // Dữ liệu cho biểu đồ "Doanh thu theo ngày"
                Map<String, Double> revenueByDate = new HashMap<>();
                SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd");
                for (Bill bill : listAllBill) {
                    String dateStr = sdf.format(bill.getDate());
                    revenueByDate.merge(dateStr, bill.getTotal(), Double::sum);
                }
                List<String> revenueDates = new ArrayList<>(revenueByDate.keySet()).stream()
                        .sorted()
                        .collect(Collectors.toList());
                List<Double> revenueValues = revenueDates.stream()
                        .map(revenueByDate::get)
                        .collect(Collectors.toList());

                // Dữ liệu cho biểu đồ "Sản phẩm bán ra theo danh mục"
                List<Category> categories = categoryService.findAll();
                List<String> categoryNames = new ArrayList<>();
                List<Integer> categoryQuantities = new ArrayList<>();
                for (Category category : categories) {
                    int quantity = billDetailService.findBillDetailsByDateRange(start, end).stream()
                            .filter(detail -> detail.getProductId().getCategory().getId().equals(category.getId()))
                            .mapToInt(BillDetail::getQuantity)
                            .sum();
                    categoryNames.add(category.getName());
                    categoryQuantities.add(quantity);
                }

                model.addAttribute("Total", totalRevenue);
                model.addAttribute("CountInvoice", countInvoice);
                model.addAttribute("TotalQuantity", totalQuantity);
                model.addAttribute("startDate", startDate != null ? startDate : "2025-04-01");
                model.addAttribute("endDate", endDate != null ? endDate : "2025-05-03");
                model.addAttribute("revenueDates", revenueDates);
                model.addAttribute("revenueValues", revenueValues);
                model.addAttribute("categoryNames", categoryNames);
                model.addAttribute("categoryQuantities", categoryQuantities);
            } else {
                session.removeAttribute("account");
                return "redirect:/seller/login";
            }
        } else {
            return "redirect:/seller/login";
        }

        return "seller/home";
    }

    @RequestMapping(value = {"/login"})
    public String LoginPage() {
        return "seller/login";
    }

    @RequestMapping(value = {"/register"})
    public String Register() {
        return "seller/register";
    }

    @RequestMapping(value = {"/profile"})
    public String Profile(HttpServletRequest rq, Model model) {
        HttpSession session = rq.getSession();
        User user = (User) session.getAttribute("account");
        if (session != null && session.getAttribute("account") != null) {
            return "seller/profile";
        } else {
            return "redirect:/seller/login";
        }
    }

    @RequestMapping(value = {"/login"}, method = RequestMethod.POST)
    public String LoginPage(@RequestParam(required = false, value = "username") String username,
                            @RequestParam(required = false, value = "password") String password,
                            RedirectAttributes redirectAttributes,
                            HttpServletRequest rq) {
        User user = userService.getUserByUserNameAndPassWord(username, password);

        if (user == null || user.getRole() != 2) {
            redirectAttributes.addFlashAttribute("message", "Sai thông đăng nhập!!!");
            return "redirect:/seller/login";
        } else {
            redirectAttributes.addFlashAttribute("message", "Đăng nhập thành công!!!");
            CustomerInfo customerInfo = customerInfoService.findByUser(user);
            if (customerInfo == null) {
                CustomerInfo temp = new CustomerInfo();
                temp.setFullname(username);
                customerInfo = temp;
            }
            HttpSession session = rq.getSession();

            session.setAttribute("account", user);
            session.setAttribute("info", customerInfo);
            return "redirect:/seller/home";
        }
    }

    @RequestMapping(value = {"/logout"})
    public String LogoutPage(HttpServletRequest rq) {
        HttpSession session = rq.getSession();
        session.removeAttribute("account");
        session.removeAttribute("info");
        return "seller/login";
    }

    @RequestMapping(value = {"/update-seller"}, method = RequestMethod.POST)
    public String UpdateSeller(@RequestParam(required = false, value = "editID") int ID,
                               @RequestParam(required = false, value = "editFullName") String fullname,
                               @RequestParam(required = false, value = "editUserName") String username,
                               @RequestParam(required = false, value = "editStt") int status,
                               HttpServletRequest rq, RedirectAttributes redirectAttributes) {
        User user = userService.getUserById(ID);
        CustomerInfo info = customerInfoService.findCustomerInfoByUserID(ID);

        int check = 0;

        if (userService.checkEdiUsername(username, ID) == false) {
            user.setUserName(username);
            user.setStatus(status);
            userService.saveUser(user);
            check = 1;
        }
        if (fullname != info.getFullname()) {
            info.setFullname(fullname);
            customerInfoService.saveInfo(info);
            check = 1;
        }

        if (check == 1) {
            HttpSession session = rq.getSession();
            session.removeAttribute("account");
            session.setAttribute("account", user);
            session.removeAttribute("info");
            session.setAttribute("info", info);
            redirectAttributes.addFlashAttribute("check", 1);
        } else {
            redirectAttributes.addFlashAttribute("check", 0);
        }

        return "redirect:/seller/profile";
    }

    @RequestMapping(value = {"/changepassword"}, method = RequestMethod.POST)
    public String UpdateSeller(@RequestParam(required = false, value = "idUser") int id,
                               @RequestParam(required = false, value = "password") String password,
                               @RequestParam(required = false, value = "oldPW") String oldPW,
                               @RequestParam(required = false, value = "newPW") String newPW,
                               @RequestParam(required = false, value = "confirmPW") String confirmPW,
                               HttpServletRequest rq, RedirectAttributes redirectAttributes) {
        if (password.compareTo(oldPW) == 0) {
            if (newPW.compareTo(confirmPW) == 0) {
                User user = userService.getUserById(id);
                user.setPassWord(newPW);
                userService.saveUser(user);
                HttpSession session = rq.getSession();
                session.removeAttribute("account");
                session.setAttribute("account", user);
                redirectAttributes.addFlashAttribute("check", 1);
            } else {
                redirectAttributes.addFlashAttribute("check", 0);
            }
        } else {
            redirectAttributes.addFlashAttribute("check", 0);
        }
        return "redirect:/seller/profile";
    }
}