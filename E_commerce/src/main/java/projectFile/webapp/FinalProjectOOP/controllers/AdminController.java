package group5.webapp.FinalProjectOOP.controllers;

import group5.webapp.FinalProjectOOP.models.*;
import group5.webapp.FinalProjectOOP.services.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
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
import java.time.ZoneId;
import java.util.*;
import java.util.stream.Collectors;

@Controller
@RequestMapping(value = "/admin")
public class AdminController {

    @Autowired
    UserService userService;

    @Autowired
    BillService billService;

    @Autowired
    ProductService productService;

    @Autowired
    BillDetailService billDetailService;

    @Autowired
    CustomerInfoService customerInfoService;

    @Autowired
    CategoryService categoryService;

    @RequestMapping(value = {"/", "/home", "/index"})
    public String HomePage(HttpServletRequest rq, Model model,
                           @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd") java.util.Date startDate,
                           @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd") java.util.Date endDate) {
        HttpSession session = rq.getSession();
        User user = (User) session.getAttribute("account");
        if (user == null || user.getRole() != 3) {
            session.removeAttribute("account");
            return "redirect:/admin/login";
        }

        if (startDate == null) {
            startDate = java.util.Date.from(LocalDate.now().withDayOfMonth(1).atStartOfDay(ZoneId.systemDefault()).toInstant());
        }
        if (endDate == null) {
            endDate = java.util.Date.from(LocalDate.now().atStartOfDay(ZoneId.systemDefault()).toInstant());
        }

        java.sql.Date sqlStartDate = new java.sql.Date(startDate.getTime());
        java.sql.Date sqlEndDate = new java.sql.Date(endDate.getTime());

        // Lấy dữ liệu thống kê
        List<Bill> billList = billService.getBillsByDateRange(sqlStartDate, sqlEndDate);
        Double totalRevenue = billService.getTotalRevenueByDateRange(sqlStartDate, sqlEndDate);
        int totalBills = billList != null ? billList.size() : 0;
        List<BillDetail> billDetailList = billDetailService.findBillDetailsByDateRange(sqlStartDate, sqlEndDate);
        int totalQuantity = billDetailList != null ? billDetailService.getTotalQuantityByDateRange(sqlStartDate, sqlEndDate) : 0;
        List<CustomerInfo> customerInfoList = customerInfoService.findAll();
        int totalCustomers = customerInfoList != null ? customerInfoList.size() : 0;
        long countSellers = userService.findUserByRole(2).size();

        // Dữ liệu cho biểu đồ "Doanh thu theo ngày"
        Map<String, Double> revenueByDate = new HashMap<>();
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd");
        for (Bill bill : billList) {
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
        List<Double> categoryRevenues = new ArrayList<>();
        List<Integer> categoryQuantities = new ArrayList<>();
        for (Category category : categories) {
            int quantity = billDetailList.stream()
                    .filter(detail -> detail.getProductId().getCategory().getId().equals(category.getId()))
                    .mapToInt(BillDetail::getQuantity)
                    .sum();
            double revenue = billDetailList.stream()
                    .filter(detail -> detail.getProductId().getCategory().getId().equals(category.getId()))
                    .mapToDouble(detail -> detail.getQuantity() * detail.getProductId().getPrice())
                    .sum();
            if (quantity > 0) {
                categoryNames.add(category.getName());
                categoryQuantities.add(quantity);
                categoryRevenues.add(revenue);
            }
        }

        // Dữ liệu cho bảng sản phẩm bán ra
        Map<Product, Integer> productQuantities = new HashMap<>();
        Map<Product, Double> productRevenues = new HashMap<>();
        for (BillDetail detail : billDetailList) {
            Product product = detail.getProductId();
            int quantity = detail.getQuantity();
            double revenue = quantity * product.getPrice();
            productQuantities.merge(product, quantity, Integer::sum);
            productRevenues.merge(product, revenue, Double::sum);
        }

        List<Product> productList = new ArrayList<>(productQuantities.keySet());
        List<Integer> quantitiesSold = productList.stream()
                .map(productQuantities::get)
                .collect(Collectors.toList());
        List<Double> revenuesSold = productList.stream()
                .map(productRevenues::get)
                .collect(Collectors.toList());

        // Dữ liệu cho báo cáo thống kê
        List<Map<String, Object>> revenueReport = new ArrayList<>();
        for (int i = 0; i < categoryNames.size(); i++) {
            Map<String, Object> reportItem = new HashMap<>();
            reportItem.put("categoryName", categoryNames.get(i));
            reportItem.put("quantity", categoryQuantities.get(i));
            reportItem.put("revenue", categoryRevenues.get(i));
            reportItem.put("percentage", totalRevenue != null && totalRevenue > 0 ? (categoryRevenues.get(i) / totalRevenue) * 100 : 0.0);
            revenueReport.add(reportItem);
        }

        model.addAttribute("Total", totalRevenue != null ? totalRevenue : 0.0);
        model.addAttribute("TotalBills", totalBills);
        model.addAttribute("TotalQuantity", totalQuantity);
        model.addAttribute("TotalCustomers", totalCustomers);
        model.addAttribute("CountSellers", countSellers);
        model.addAttribute("startDate", startDate);
        model.addAttribute("endDate", endDate);
        model.addAttribute("revenueDates", revenueDates);
        model.addAttribute("revenueValues", revenueValues);
        model.addAttribute("categoryNames", categoryNames);
        model.addAttribute("categoryQuantities", categoryQuantities);
        model.addAttribute("categoryRevenues", categoryRevenues);
        model.addAttribute("productList", productList);
        model.addAttribute("quantitiesSold", quantitiesSold);
        model.addAttribute("revenuesSold", revenuesSold);
        model.addAttribute("revenueReport", revenueReport);
        model.addAttribute("CountCustomer", userService.findUserByRole(1).size());
        model.addAttribute("CountAdmin", userService.findUserByRole(3).size());

        return "admin/home";
    }

    @RequestMapping(value = "/login", method = RequestMethod.GET)
    public String showLoginPage() {
        return "admin/login";
    }

    @RequestMapping(value = "/login", method = RequestMethod.POST)
    public String LoginPage(@RequestParam(required = false, value = "username") String username,
                            @RequestParam(required = false, value = "password") String password,
                            RedirectAttributes redirectAttributes,
                            HttpServletRequest rq) {
        User user = userService.getUserByUserNameAndPassWordAndRole(username, password, 3);
        if (user == null) {
            redirectAttributes.addFlashAttribute("message1", "Sai thông đăng nhập!!!");
            return "redirect:/admin/login";
        } else {
            redirectAttributes.addFlashAttribute("message1", "Đăng nhập thành công!!!");
            CustomerInfo customerInfo = customerInfoService.findByUser(user);
            if (customerInfo == null) {
                CustomerInfo temp = new CustomerInfo();
                temp.setFullname(username);
                customerInfo = temp;
            }
            HttpSession session = rq.getSession();
            session.setAttribute("account", user);
            session.setAttribute("info", customerInfo);
            return "redirect:/admin/home";
        }
    }

    @RequestMapping(value = "/logout")
    public String LogoutPage(HttpServletRequest rq) {
        HttpSession session = rq.getSession();
        session.removeAttribute("account");
        session.removeAttribute("info");
        return "admin/login";
    }

    @RequestMapping(value = "/register", method = RequestMethod.GET)
    public String showRegisterPage() {
        return "admin/register";
    }

    @RequestMapping(value = "/register", method = RequestMethod.POST)
    public String register(@RequestParam("fullname") String fullname,
                           @RequestParam("username") String username,
                           @RequestParam("password") String password,
                           @RequestParam("rppassword") String rppassword,
                           Model model) {
        try {
            if (username == null || username.trim().isEmpty()) {
                model.addAttribute("message1", "Tên người dùng không được để trống!");
                return "admin/register";
            }
            if (password == null || password.trim().isEmpty()) {
                model.addAttribute("message1", "Mật khẩu không được để trống!");
                return "admin/register";
            }
            if (!password.equals(rppassword)) {
                model.addAttribute("message1", "Mật khẩu xác nhận không khớp!");
                return "admin/register";
            }
            if (fullname == null || fullname.trim().isEmpty()) {
                model.addAttribute("message1", "Họ và tên không được để trống!");
                return "admin/register";
            }

            User existingUser = userService.getUserByUserName(username);
            if (existingUser != null) {
                model.addAttribute("message1", "Tên người dùng đã tồn tại!");
                return "admin/register";
            }

            User newUser = new User();
            newUser.setUserName(username);
            newUser.setPassWord(password);
            newUser.setRole(3);
            newUser.setStatus(1);
            userService.saveUser(newUser);

            CustomerInfo customerInfo = new CustomerInfo();
            customerInfo.setFullname(fullname);
            customerInfo.setUser(newUser);
            customerInfoService.saveInfo(customerInfo);

            model.addAttribute("message1", "Đăng ký thành công! Vui lòng đăng nhập.");
            model.addAttribute("registrationSuccess", true);
            return "admin/register";
        } catch (Exception e) {
            model.addAttribute("message1", "Đã xảy ra lỗi không xác định!");
            return "admin/register";
        }
    }

    @RequestMapping(value = "/profile")
    public String Profile() {
        return "admin/profile";
    }

    @RequestMapping(value = "/statistics")
    public String StatisticsPage(HttpServletRequest rq, RedirectAttributes redirectAttributes, Model model) {
        HttpSession session = rq.getSession();
        User user = (User) session.getAttribute("account");
        if (user == null) {
            redirectAttributes.addFlashAttribute("message1", "Vui lòng đăng nhập!!!");
            return "redirect:/admin/login";
        }

        if (user.getRole() != 3) {
            session.removeAttribute("account");
            return "redirect:/admin/login";
        }

        List<BillDetail> billDetailList = billDetailService.findAll();
        List<Category> categories = categoryService.findAll();

        int[] countList = new int[categories.size()];
        for (BillDetail p : billDetailList) {
            for (Category c : categories) {
                if (p.getProductId().getCategory().getId() == c.getId()) {
                    countList[c.getId() - 1] += 1;
                }
            }
        }

        String[] nameList = new String[categories.size()];
        for (int i = 0; i < categories.size(); i++) {
            nameList[i] = categories.get(i).getName();
        }

        model.addAttribute("nameList", nameList);
        model.addAttribute("countList", countList);
        return "admin/statistics";
    }

    @RequestMapping(value = "/revenue-statistics", method = RequestMethod.GET)
    public String RevenueStatisticsPage(
            HttpServletRequest rq,
            Model model,
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd") java.util.Date startDate,
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd") java.util.Date endDate) {
        HttpSession session = rq.getSession();
        User user = (User) session.getAttribute("account");
        if (user == null || user.getRole() != 3) {
            return "redirect:/admin/login";
        }

        if (startDate == null) {
            startDate = java.util.Date.from(LocalDate.now().withDayOfMonth(1).atStartOfDay(ZoneId.systemDefault()).toInstant());
        }
        if (endDate == null) {
            endDate = java.util.Date.from(LocalDate.now().atStartOfDay(ZoneId.systemDefault()).toInstant());
        }

        java.sql.Date sqlStartDate = new java.sql.Date(startDate.getTime());
        java.sql.Date sqlEndDate = new java.sql.Date(endDate.getTime());

        List<Bill> billList = billService.getBillsByDateRange(sqlStartDate, sqlEndDate);
        Double totalRevenue = billService.getTotalRevenueByDateRange(sqlStartDate, sqlEndDate);
        int totalBills = billList != null ? billList.size() : 0;

        List<BillDetail> billDetailList = billDetailService.findBillDetailsByDateRange(sqlStartDate, sqlEndDate);
        int totalQuantity = billDetailList != null ? billDetailService.getTotalQuantityByDateRange(sqlStartDate, sqlEndDate) : 0;
        Double totalRevenueDetail = billDetailList != null ? billDetailService.getTotalRevenueDetailByDateRange(sqlStartDate, sqlEndDate) : 0.0;

        Set<Integer> userIds = billList.stream()
                .map(bill -> bill.getUser().getId())
                .collect(Collectors.toSet());
        List<User> filteredUsers = userService.findAll().stream()
                .filter(u -> userIds.contains(u.getId()))
                .collect(Collectors.toList());
        long countSeller = filteredUsers.stream().filter(u -> u.getRole() == 2).count();
        long countCustomer = filteredUsers.stream().filter(u -> u.getRole() == 1).count();
        long countAdmin = filteredUsers.stream().filter(u -> u.getRole() == 3).count();

        List<Category> categories = categoryService.findAll();
        Map<Category, Double> revenueByCategory = new HashMap<>();
        for (Category category : categories) {
            revenueByCategory.put(category, 0.0);
        }

        if (billDetailList != null && !billDetailList.isEmpty()) {
            for (BillDetail detail : billDetailList) {
                Product product = detail.getProductId();
                Category category = product.getCategory();
                double revenue = detail.getQuantity() * product.getPrice();
                revenueByCategory.put(category, revenueByCategory.getOrDefault(category, 0.0) + revenue);
            }
        }

        List<String> categoryNames = revenueByCategory.keySet().stream()
                .map(Category::getName)
                .collect(Collectors.toList());
        List<Double> categoryRevenues = new ArrayList<>(revenueByCategory.values());

        model.addAttribute("billList", billList != null ? billList : new ArrayList<>());
        model.addAttribute("totalRevenue", totalRevenue != null ? totalRevenue : 0.0);
        model.addAttribute("totalBills", totalBills);
        model.addAttribute("billDetailList", billDetailList != null ? billDetailList : new ArrayList<>());
        model.addAttribute("totalQuantity", totalQuantity);
        model.addAttribute("totalRevenueDetail", totalRevenueDetail != null ? totalRevenueDetail : 0.0);
        model.addAttribute("CountSeller", countSeller);
        model.addAttribute("CountCustomer", countCustomer);
        model.addAttribute("CountAdmin", countAdmin);
        model.addAttribute("categoryNames", categoryNames);
        model.addAttribute("categoryRevenues", categoryRevenues);
        model.addAttribute("startDate", startDate);
        model.addAttribute("endDate", endDate);

        return "admin/revenue-statistics";
    }
}