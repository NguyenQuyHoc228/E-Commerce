package group5.webapp.FinalProjectOOP.controllers;

import group5.webapp.FinalProjectOOP.models.Address;
import group5.webapp.FinalProjectOOP.models.Card;
import group5.webapp.FinalProjectOOP.models.CustomerInfo;
import group5.webapp.FinalProjectOOP.models.User;
import group5.webapp.FinalProjectOOP.services.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpSession;
import java.sql.Date;
import java.util.List;

@Controller
@RequestMapping(value = "/admin")
public class AdminCRUDController {

    @Autowired
    UserService userService;

    @Autowired
    CustomerInfoService customerInfoService;
    @Autowired
    AddressService addressService;
    @Autowired
    CardService cardService;

    @Autowired
    UploadFileService uploadFileService;

    private static final int PAGE_SIZE = 5;

    // Quản lý người dùng (User)
    @RequestMapping(value = "/list-user/{page}")
    public String ListUserPage(@PathVariable Integer page,
                               HttpServletRequest rq,
                               RedirectAttributes redirectAttributes,
                               Model model) {
        try {
            HttpSession session = rq.getSession();
            User user = (User) session.getAttribute("account");
            if (user == null) {
                redirectAttributes.addFlashAttribute("message", "Vui lòng đăng nhập!!!");
                return "redirect:/admin/login";
            } else {
                if (user.getRole() != 3) {
                    redirectAttributes.addFlashAttribute("message", "Tài khoản không có quyền admin!!!");
                    return "redirect:/admin/login";
                } else {
                    // Kiểm tra page hợp lệ
                    if (page == null || page < 1) {
                        throw new IllegalArgumentException("Số trang không hợp lệ!");
                    }

                    Page<User> userList = userService.pagingUser(page - 1, PAGE_SIZE);
                    int amount = userService.findAll().size();

                    int endPage = amount / PAGE_SIZE;

                    if (amount % PAGE_SIZE != 0) {
                        endPage += 1;
                    }

                    if (page == null) {
                        page = 1;
                    }

                    model.addAttribute("userList", userList);
                    model.addAttribute("tag", page);
                    model.addAttribute("endPage", endPage);

                    return "admin/list-user";
                }
            }
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("message", e.getMessage());
            return "redirect:/admin/list-user/1";
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("message", "Đã xảy ra lỗi không xác định!");
            return "redirect:/admin/list-user/1";
        }
    }

    @RequestMapping(value = "/edit-user")
    public String saveUser(@RequestParam(required = false, name = "editID") Integer id,
                           @RequestParam(required = false, name = "editUserName") String username,
                           @RequestParam(required = false, name = "editPW") String password,
                           @RequestParam(required = false, name = "editStt") Integer status,
                           @RequestParam(required = false, name = "editRole") Integer role, // Thêm tham số role
                           HttpServletRequest rq,
                           RedirectAttributes redirectAttributes) {
        try {
            HttpSession session = rq.getSession();
            User user = (User) session.getAttribute("account");
            if (user == null) {
                redirectAttributes.addFlashAttribute("message", "Vui lòng đăng nhập!!!");
                return "redirect:/admin/login";
            } else {
                if (user.getRole() != 3) {
                    redirectAttributes.addFlashAttribute("message", "Tài khoản không có quyền admin!!!");
                    return "redirect:/admin/login";
                } else {
                    // Kiểm tra dữ liệu đầu vào
                    if (id == null) {
                        throw new IllegalArgumentException("ID người dùng không được để trống!");
                    }
                    if (username == null || username.trim().isEmpty()) {
                        throw new IllegalArgumentException("Tên người dùng không được để trống!");
                    }
                    if (password == null || password.trim().isEmpty()) {
                        throw new IllegalArgumentException("Mật khẩu không được để trống!");
                    }
                    if (status == null || (status != 0 && status != 1)) {
                        throw new IllegalArgumentException("Trạng thái không hợp lệ (phải là 0 hoặc 1)!");
                    }
                    // Kiểm tra vai trò
                    if (role == null || (role != 1 && role != 2)) {
                        throw new IllegalArgumentException("Vai trò không hợp lệ (phải là 1 - Khách hàng hoặc 2 - Nhân viên)!");
                    }

                    // Kiểm tra user tồn tại
                    User newUser = userService.getUserById(id);
                    if (newUser == null) {
                        throw new IllegalArgumentException("Người dùng không tồn tại!");
                    }

                    // Kiểm tra username trùng lặp (trừ chính user đang sửa)
                    User existingUser = userService.getUserByUserName(username);
                    if (existingUser != null && existingUser.getId() != id) {
                        throw new IllegalArgumentException("Tên người dùng đã tồn tại!");
                    }

                    // Cập nhật thông tin user
                    newUser.setUserName(username);
                    newUser.setPassWord(password);
                    newUser.setStatus(status);
                    newUser.setRole(role); // Cập nhật vai trò
                    userService.saveUser(newUser);
                    redirectAttributes.addFlashAttribute("message", "Đã sửa thành công!!!");
                    return "redirect:/admin/list-user/1";
                }
            }
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("messageError", e.getMessage());
            return "redirect:/admin/list-user/1";
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("messageError", "Đã xảy ra lỗi không xác định!");
            return "redirect:/admin/list-user/1";
        }
    }

    @RequestMapping(value = "/delete-user")
    public String deleteUser(@RequestParam(required = false, name = "deleteID") Integer id,
                             @RequestParam(required = false, name = "resultDelete") String listID,
                             HttpServletRequest rq,
                             RedirectAttributes redirectAttributes) {
        try {
            HttpSession session = rq.getSession();
            User user = (User) session.getAttribute("account");
            if (user == null) {
                redirectAttributes.addFlashAttribute("message", "Vui lòng đăng nhập!!!");
                return "redirect:/admin/login";
            } else {
                if (user.getRole() != 3) {
                    redirectAttributes.addFlashAttribute("message", "Tài khoản không có quyền admin!!!");
                    return "redirect:/admin/login";
                } else {
                    // Kiểm tra dữ liệu đầu vào
                    if (id == null && (listID == null || listID.trim().isEmpty())) {
                        throw new IllegalArgumentException("Vui lòng chọn người dùng để xóa!");
                    }

                    if (id != null && id != 0) {
                        // Kiểm tra user tồn tại
                        User userToDelete = userService.getUserById(id);
                        if (userToDelete == null) {
                            throw new IllegalArgumentException("Người dùng không tồn tại!");
                        }
                        userService.deleteUserById(id);
                    } else if (listID != null && !listID.trim().isEmpty()) {
                        String[] splitListId = listID.split(",");
                        for (String x : splitListId) {
                            int userId = Integer.parseInt(x);
                            User userToDelete = userService.getUserById(userId);
                            if (userToDelete == null) {
                                throw new IllegalArgumentException("Người dùng với ID " + userId + " không tồn tại!");
                            }
                            userService.deleteUserById(userId);
                        }
                    }
                    redirectAttributes.addFlashAttribute("message", "Đã xoá thành công!!!");
                    return "redirect:/admin/list-user/1";
                }
            }
        } catch (NumberFormatException e) {
            redirectAttributes.addFlashAttribute("messageError", "ID người dùng không hợp lệ!");
            return "redirect:/admin/list-user/1";
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("messageError", e.getMessage());
            return "redirect:/admin/list-user/1";
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("messageError", "Đã xảy ra lỗi không xác định!");
            return "redirect:/admin/list-user/1";
        }
    }

    @RequestMapping(value = "/add-user")
    public String insertUser(@RequestParam(required = false, name = "addUserName") String username,
                             @RequestParam(required = false, name = "addPW") String password,
                             @RequestParam(required = false, name = "addStt") Integer status,
                             HttpServletRequest rq,
                             RedirectAttributes redirectAttributes) {
        try {
            HttpSession session = rq.getSession();
            User user = (User) session.getAttribute("account");
            if (user == null) {
                redirectAttributes.addFlashAttribute("message", "Vui lòng đăng nhập!!!");
                return "redirect:/admin/login";
            } else {
                if (user.getRole() != 3) {
                    redirectAttributes.addFlashAttribute("message", "Tài khoản không có quyền admin!!!");
                    return "redirect:/admin/login";
                } else {
                    // Kiểm tra dữ liệu đầu vào
                    if (username == null || username.trim().isEmpty()) {
                        throw new IllegalArgumentException("Tên người dùng không được để trống!");
                    }
                    if (password == null || password.trim().isEmpty()) {
                        throw new IllegalArgumentException("Mật khẩu không được để trống!");
                    }
                    if (status == null || (status != 0 && status != 1)) {
                        throw new IllegalArgumentException("Trạng thái không hợp lệ (phải là 0 hoặc 1)!");
                    }

                    User newUser = userService.getUserByUserName(username);
                    if (newUser == null) {
                        newUser = new User();
                        newUser.setUserName(username);
                        newUser.setPassWord(password);
                        newUser.setRole(1); // Mặc định là khách hàng, có thể thêm tham số để chọn role nếu cần
                        newUser.setStatus(status);
                        userService.saveUser(newUser);
                        redirectAttributes.addFlashAttribute("message", "Đã thêm thành công!!!");
                    } else {
                        throw new IllegalArgumentException("Đã tồn tại tên tài khoản!!!");
                    }
                    return "redirect:/admin/list-user/1";
                }
            }
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("messageError", e.getMessage());
            return "redirect:/admin/list-user/1";
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("messageError", "Đã xảy ra lỗi không xác định!");
            return "redirect:/admin/list-user/1";
        }
    }

    // Quản lý khách hàng (CustomerInfo)
    @RequestMapping(value = "/list-customerinfo/{page}")
    public String ListCustomerInfoPage(@PathVariable Integer page, HttpServletRequest rq,
                                       RedirectAttributes redirectAttributes,
                                       Model model) {
        try {
            HttpSession session = rq.getSession();
            User user = (User) session.getAttribute("account");
            if (user == null) {
                redirectAttributes.addFlashAttribute("message", "Vui lòng đăng nhập!!!");
                return "redirect:/admin/login";
            } else {
                if (user.getRole() != 3) {
                    redirectAttributes.addFlashAttribute("message", "Tài khoản không có quyền admin!!!");
                    return "redirect:/admin/login";
                } else {
                    // Kiểm tra page hợp lệ
                    if (page == null || page < 1) {
                        throw new IllegalArgumentException("Số trang không hợp lệ!");
                    }

                    Page<CustomerInfo> customerInfoList = customerInfoService.pagingCustomerInfo(page - 1, PAGE_SIZE);

                    int amount = customerInfoService.findAll().size();

                    int endPage = amount / PAGE_SIZE;

                    if (amount % PAGE_SIZE != 0) {
                        endPage += 1;
                    }

                    if (page == null) {
                        page = 1;
                    }

                    List<User> userList = userService.findAllByRoleAndStatus(1, 1);
                    List<CustomerInfo> customerInfoListTemp = customerInfoService.findAll();
                    boolean flag = true;
                    for (int i = 0; i < userList.size(); ) {
                        for (int j = 0; j < customerInfoListTemp.size(); j++) {
                            if (userList.get(i).getId() == customerInfoListTemp.get(j).getUser().getId()) {
                                userList.remove(i);
                                flag = false;
                                break;
                            }
                        }
                        if (flag) {
                            i++;
                        } else {
                            flag = true;
                        }
                    }

                    model.addAttribute("tag", page);
                    model.addAttribute("endPage", endPage);
                    model.addAttribute("customerInfoList", customerInfoList);
                    model.addAttribute("listUser", userList);
                    model.addAttribute("users", userService.findAll()); // Thêm danh sách tất cả người dùng
                    return "admin/list-customerinfo";
                }
            }
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("message", e.getMessage());
            return "redirect:/admin/list-customerinfo/1";
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("message", "Đã xảy ra lỗi không xác định!");
            return "redirect:/admin/list-customerinfo/1";
        }
    }

    @GetMapping("/customerinfo/add")
    public String showAddCustomerForm(Model model, HttpServletRequest rq, RedirectAttributes redirectAttributes) {
        try {
            HttpSession session = rq.getSession();
            User user = (User) session.getAttribute("account");
            if (user == null) {
                redirectAttributes.addFlashAttribute("message", "Vui lòng đăng nhập!!!");
                return "redirect:/admin/login";
            } else if (user.getRole() != 3) {
                redirectAttributes.addFlashAttribute("message", "Tài khoản không có quyền admin!!!");
                return "redirect:/admin/login";
            } else {
                List<User> users = userService.findAll();
                model.addAttribute("customer", new CustomerInfo());
                model.addAttribute("users", users);
                return "admin/list-customerinfo";
            }
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("messageError", "Đã xảy ra lỗi không xác định!");
            return "redirect:/admin/list-customerinfo/1";
        }
    }

    @RequestMapping(value = "/add-customerinfo", method = RequestMethod.POST)
    public String AddCustomerInfo(@RequestParam(required = false, name = "userName") String userName,
                                  @RequestParam(required = false, name = "addFullName") String addFullName,
                                  @RequestParam(required = false, name = "addBirthday") Date addBirthday,
                                  @RequestParam(required = false, name = "addEmail") String addEmail,
                                  @RequestParam(required = false, name = "addPhone") String addPhone,
                                  @RequestParam(required = false, name = "addAVT") MultipartFile addAVT,
                                  HttpServletRequest rq,
                                  RedirectAttributes redirectAttributes,
                                  Model model) {
        try {
            HttpSession session = rq.getSession();
            User user = (User) session.getAttribute("account");
            if (user == null) {
                redirectAttributes.addFlashAttribute("message", "Vui lòng đăng nhập!!!");
                return "redirect:/admin/login";
            } else {
                if (user.getRole() != 3) {
                    redirectAttributes.addFlashAttribute("message", "Tài khoản không có quyền admin!!!");
                    return "redirect:/admin/login";
                } else {
                    // Kiểm tra dữ liệu đầu vào
                    if (userName == null || userName.trim().isEmpty()) {
                        throw new IllegalArgumentException("Người dùng không được để trống!");
                    }
                    if (addFullName == null || addFullName.trim().isEmpty()) {
                        throw new IllegalArgumentException("Họ tên không được để trống!");
                    }
                    if (addEmail == null || addEmail.trim().isEmpty()) {
                        throw new IllegalArgumentException("Email không được để trống!");
                    }
                    if (!addEmail.matches("^[A-Za-z0-9+_.-]+@(.+)$")) {
                        throw new IllegalArgumentException("Email không hợp lệ!");
                    }
                    if (addPhone == null || addPhone.trim().isEmpty()) {
                        throw new IllegalArgumentException("Số điện thoại không được để trống!");
                    }
                    if (!addPhone.matches("^[0-9]{10}$")) {
                        throw new IllegalArgumentException("Số điện thoại phải có 10 chữ số!");
                    }

                    // Kiểm tra user tồn tại
                    User userToAdd = userService.getUserByUserName(userName);
                    if (userToAdd == null) {
                        throw new IllegalArgumentException("Người dùng không tồn tại!");
                    }

                    // Kiểm tra email trùng lặp
                    CustomerInfo existingCustomer = customerInfoService.findByEmail(addEmail);
                    if (existingCustomer != null) {
                        throw new IllegalArgumentException("Email đã tồn tại!");
                    }

                    CustomerInfo customerInfo = new CustomerInfo();
                    customerInfo.setUser(userToAdd);
                    customerInfo.setFullname(addFullName);
                    customerInfo.setBithday(addBirthday);
                    customerInfo.setPhone(addPhone);
                    customerInfo.setEmail(addEmail);

                    if (addAVT != null && !addAVT.isEmpty()) {
                        String fileName = uploadFileService.storeFile(addAVT);
                        if (fileName == null) {
                            throw new IllegalArgumentException("Không thể tải lên ảnh đại diện!");
                        }
                        customerInfo.setLinkAVT(fileName);
                    }

                    customerInfoService.saveInfo(customerInfo);
                    redirectAttributes.addFlashAttribute("message", "Đã thêm thành công!!!");
                    return "redirect:/admin/list-customerinfo/1";
                }
            }
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("messageError", e.getMessage());
            return "redirect:/admin/list-customerinfo/1";
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("messageError", "Đã xảy ra lỗi không xác định!");
            return "redirect:/admin/list-customerinfo/1";
        }
    }

    @RequestMapping(value = "/edit-customerinfo")
    public String EditCustomerInfo(@RequestParam(required = false, name = "editID") Integer editID,
                                   @RequestParam(required = false, name = "editFullName") String editFullName,
                                   @RequestParam(required = false, name = "editBirthday") Date editBirthday,
                                   @RequestParam(required = false, name = "editEmail") String editEmail,
                                   @RequestParam(required = false, name = "editPhone") String editPhone,
                                   @RequestParam(required = false, name = "editAVT") MultipartFile editAVT,
                                   HttpServletRequest rq,
                                   RedirectAttributes redirectAttributes,
                                   Model model) {
        try {
            HttpSession session = rq.getSession();
            User user = (User) session.getAttribute("account");
            if (user == null) {
                redirectAttributes.addFlashAttribute("message", "Vui lòng đăng nhập!!!");
                return "redirect:/admin/login";
            } else {
                if (user.getRole() != 3) {
                    redirectAttributes.addFlashAttribute("message", "Tài khoản không có quyền admin!!!");
                    return "redirect:/admin/login";
                } else {
                    // Kiểm tra dữ liệu đầu vào
                    if (editID == null) {
                        throw new IllegalArgumentException("ID khách hàng không được để trống!");
                    }
                    if (editFullName == null || editFullName.trim().isEmpty()) {
                        throw new IllegalArgumentException("Họ tên không được để trống!");
                    }
                    if (editEmail == null || editEmail.trim().isEmpty()) {
                        throw new IllegalArgumentException("Email không được để trống!");
                    }
                    if (!editEmail.matches("^[A-Za-z0-9+_.-]+@(.+)$")) {
                        throw new IllegalArgumentException("Email không hợp lệ!");
                    }
                    if (editPhone == null || editPhone.trim().isEmpty()) {
                        throw new IllegalArgumentException("Số điện thoại không được để trống!");
                    }
                    if (!editPhone.matches("^[0-9]{10}$")) {
                        throw new IllegalArgumentException("Số điện thoại phải có 10 chữ số!");
                    }

                    // Kiểm tra khách hàng tồn tại
                    CustomerInfo customerInfo = customerInfoService.getByID(editID);
                    if (customerInfo == null) {
                        throw new IllegalArgumentException("Khách hàng không tồn tại!");
                    }

                    // Kiểm tra email trùng lặp (trừ chính khách hàng đang sửa)
                    CustomerInfo existingCustomer = customerInfoService.findByEmail(editEmail);
                    if (existingCustomer != null && existingCustomer.getId() != editID) {
                        throw new IllegalArgumentException("Email đã tồn tại!");
                    }

                    customerInfo.setFullname(editFullName);
                    customerInfo.setBithday(editBirthday);
                    customerInfo.setPhone(editPhone);
                    customerInfo.setEmail(editEmail);

                    if (editAVT != null && !editAVT.isEmpty()) {
                        String fileName = uploadFileService.storeFile(editAVT);
                        if (fileName == null) {
                            throw new IllegalArgumentException("Không thể tải lên ảnh đại diện!");
                        }
                        customerInfo.setLinkAVT(fileName);
                    }

                    customerInfoService.saveInfo(customerInfo);
                    redirectAttributes.addFlashAttribute("message", "Đã sửa thành công!!!");
                    return "redirect:/admin/list-customerinfo/1";
                }
            }
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("messageError", e.getMessage());
            return "redirect:/admin/list-customerinfo/1";
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("messageError", "Đã xảy ra lỗi không xác định!");
            return "redirect:/admin/list-customerinfo/1";
        }
    }

    @RequestMapping(value = "/delete-customerinfo")
    public String deleteCustomerInfo(@RequestParam(required = false, name = "deleteCustomerInfo") Integer deleteID,
                                     @RequestParam(required = false, name = "resultCustomerInfo") String listID,
                                     HttpServletRequest rq,
                                     RedirectAttributes redirectAttributes) {
        try {
            HttpSession session = rq.getSession();
            User user = (User) session.getAttribute("account");
            if (user == null) {
                redirectAttributes.addFlashAttribute("message", "Vui lòng đăng nhập!!!");
                return "redirect:/admin/login";
            } else {
                if (user.getRole() != 3) {
                    redirectAttributes.addFlashAttribute("message", "Tài khoản không có quyền admin!!!");
                    return "redirect:/admin/login";
                } else {
                    // Kiểm tra dữ liệu đầu vào
                    if (deleteID == null && (listID == null || listID.trim().isEmpty())) {
                        throw new IllegalArgumentException("Vui lòng chọn khách hàng để xóa!");
                    }

                    if (deleteID != null && deleteID != 0) {
                        // Kiểm tra khách hàng tồn tại
                        CustomerInfo customerInfo = customerInfoService.getByID(deleteID);
                        if (customerInfo == null) {
                            throw new IllegalArgumentException("Khách hàng không tồn tại!");
                        }
                        customerInfoService.deletInfoById(deleteID);
                    } else if (listID != null && !listID.trim().isEmpty()) {
                        String[] listIDInt = listID.split(",");
                        for (String idTemp : listIDInt) {
                            int customerId = Integer.parseInt(idTemp);
                            CustomerInfo customerInfo = customerInfoService.getByID(customerId);
                            if (customerInfo == null) {
                                throw new IllegalArgumentException("Khách hàng với ID " + customerId + " không tồn tại!");
                            }
                            customerInfoService.deletInfoById(customerId);
                        }
                    }
                    redirectAttributes.addFlashAttribute("message", "Đã xoá thành công!!!");
                    return "redirect:/admin/list-customerinfo/1";
                }
            }
        } catch (NumberFormatException e) {
            redirectAttributes.addFlashAttribute("messageError", "ID khách hàng không hợp lệ!");
            return "redirect:/admin/list-customerinfo/1";
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("messageError", e.getMessage());
            return "redirect:/admin/list-customerinfo/1";
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("messageError", "Đã xảy ra lỗi không xác định!");
            return "redirect:/admin/list-customerinfo/1";
        }
    }

    // Quản lý thẻ (Card)
    @RequestMapping(value = "/list-card/{page}")
    public String ListCardPage(@PathVariable Integer page,
                               HttpServletRequest rq,
                               RedirectAttributes redirectAttributes,
                               Model model) {
        try {
            HttpSession session = rq.getSession();
            User user = (User) session.getAttribute("account");
            if (user == null) {
                redirectAttributes.addFlashAttribute("message", "Vui lòng đăng nhập!!!");
                return "redirect:/admin/login";
            } else {
                if (user.getRole() != 3) {
                    redirectAttributes.addFlashAttribute("message", "Tài khoản không có quyền admin!!!");
                    return "redirect:/admin/login";
                } else {
                    // Kiểm tra page hợp lệ
                    if (page == null || page < 1) {
                        throw new IllegalArgumentException("Số trang không hợp lệ!");
                    }

                    Page<Card> cardList = cardService.pagingCard(page - 1, PAGE_SIZE);

                    int amount = cardService.findAll().size();

                    int endPage = amount / PAGE_SIZE;

                    if (amount % PAGE_SIZE != 0) {
                        endPage += 1;
                    }

                    if (page == null) {
                        page = 1;
                    }

                    List<User> userList = userService.findAll();

                    model.addAttribute("cardList", cardList);
                    model.addAttribute("tag", page);
                    model.addAttribute("endPage", endPage);
                    model.addAttribute("listUser", userList);
                    return "admin/list-card";
                }
            }
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("message", e.getMessage());
            return "redirect:/admin/list-card/1";
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("message", "Đã xảy ra lỗi không xác định!");
            return "redirect:/admin/list-card/1";
        }
    }

    @RequestMapping(value = "/add-card")
    public String AddCard(@RequestParam(required = false, name = "addUserID") Integer addUserID,
                          @RequestParam(required = false, name = "addBank") String addBank,
                          @RequestParam(required = false, name = "addNumber") String addNumber,
                          HttpServletRequest rq,
                          RedirectAttributes redirectAttributes,
                          Model model) {
        try {
            HttpSession session = rq.getSession();
            User user = (User) session.getAttribute("account");
            if (user == null) {
                redirectAttributes.addFlashAttribute("message", "Vui lòng đăng nhập!!!");
                return "redirect:/admin/login";
            } else {
                if (user.getRole() != 3) {
                    redirectAttributes.addFlashAttribute("message", "Tài khoản không có quyền admin!!!");
                    return "redirect:/admin/login";
                } else {
                    // Kiểm tra dữ liệu đầu vào
                    if (addUserID == null) {
                        throw new IllegalArgumentException("ID người dùng không được để trống!");
                    }
                    if (addBank == null || addBank.trim().isEmpty()) {
                        throw new IllegalArgumentException("Tên ngân hàng không được để trống!");
                    }
                    if (addNumber == null || addNumber.trim().isEmpty()) {
                        throw new IllegalArgumentException("Số thẻ không được để trống!");
                    }
                    if (!addNumber.matches("^[0-9]{16}$")) {
                        throw new IllegalArgumentException("Số thẻ phải có 16 chữ số!");
                    }

                    // Kiểm tra user tồn tại
                    User userToAdd = userService.getUserById(addUserID);
                    if (userToAdd == null) {
                        throw new IllegalArgumentException("Người dùng không tồn tại!");
                    }

                    // Bỏ kiểm tra số thẻ trùng lặp vì không có phương thức findByNumber
                    Card card = new Card();
                    card.setUser(userService.getUserById(addUserID));
                    card.setBank(addBank);
                    card.setNumber(addNumber);
                    cardService.saveCard(card);
                    redirectAttributes.addFlashAttribute("message", "Đã thêm thành công!!!");
                    return "redirect:/admin/list-card/1";
                }
            }
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("messageError", e.getMessage());
            return "redirect:/admin/list-card/1";
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("messageError", "Đã xảy ra lỗi không xác định!");
            return "redirect:/admin/list-card/1";
        }
    }

    @RequestMapping(value = "/edit-card")
    public String EditCard(@RequestParam(required = false, name = "editID") Integer editID,
                           @RequestParam(required = false, name = "editBank") String editBank,
                           @RequestParam(required = false, name = "editNumber") String editNumber,
                           HttpServletRequest rq,
                           RedirectAttributes redirectAttributes,
                           Model model) {
        try {
            HttpSession session = rq.getSession();
            User user = (User) session.getAttribute("account");
            if (user == null) {
                redirectAttributes.addFlashAttribute("message", "Vui lòng đăng nhập!!!");
                return "redirect:/admin/login";
            } else {
                if (user.getRole() != 3) {
                    redirectAttributes.addFlashAttribute("message", "Tài khoản không có quyền admin!!!");
                    return "redirect:/admin/login";
                } else {
                    // Kiểm tra dữ liệu đầu vào
                    if (editID == null) {
                        throw new IllegalArgumentException("ID thẻ không được để trống!");
                    }
                    if (editBank == null || editBank.trim().isEmpty()) {
                        throw new IllegalArgumentException("Tên ngân hàng không được để trống!");
                    }
                    if (editNumber == null || editNumber.trim().isEmpty()) {
                        throw new IllegalArgumentException("Số thẻ không được để trống!");
                    }
                    if (!editNumber.matches("^[0-9]{16}$")) {
                        throw new IllegalArgumentException("Số thẻ phải có 16 chữ số!");
                    }

                    // Kiểm tra thẻ tồn tại
                    Card card = cardService.getById(editID);
                    if (card == null) {
                        throw new IllegalArgumentException("Thẻ không tồn tại!");
                    }

                    // Bỏ kiểm tra số thẻ trùng lặp vì không có phương thức findByNumber
                    card.setBank(editBank);
                    card.setNumber(editNumber);
                    cardService.saveCard(card);
                    redirectAttributes.addFlashAttribute("message", "Đã sửa thành công!!!");
                    return "redirect:/admin/list-card/1";
                }
            }
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("messageError", e.getMessage());
            return "redirect:/admin/list-card/1";
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("messageError", "Đã xảy ra lỗi không xác định!");
            return "redirect:/admin/list-card/1";
        }
    }

    @RequestMapping(value = "/delete-card")
    public String DeleteCard(@RequestParam(required = false, name = "deleteCard") Integer deleteCard,
                             @RequestParam(required = false, name = "resultCard") String resultCard,
                             HttpServletRequest rq,
                             RedirectAttributes redirectAttributes,
                             Model model) {
        try {
            HttpSession session = rq.getSession();
            User user = (User) session.getAttribute("account");
            if (user == null) {
                redirectAttributes.addFlashAttribute("message", "Vui lòng đăng nhập!!!");
                return "redirect:/admin/login";
            } else {
                if (user.getRole() != 3) {
                    redirectAttributes.addFlashAttribute("message", "Tài khoản không có quyền admin!!!");
                    return "redirect:/admin/login";
                } else {
                    // Kiểm tra dữ liệu đầu vào
                    if (deleteCard == null && (resultCard == null || resultCard.trim().isEmpty())) {
                        throw new IllegalArgumentException("Vui lòng chọn thẻ để xóa!");
                    }

                    if (deleteCard != null && deleteCard != 0) {
                        // Kiểm tra thẻ tồn tại
                        Card card = cardService.getById(deleteCard);
                        if (card == null) {
                            throw new IllegalArgumentException("Thẻ không tồn tại!");
                        }
                        cardService.deleteCardById(deleteCard);
                    } else if (resultCard != null && !resultCard.trim().isEmpty()) {
                        String[] listID = resultCard.split(",");
                        for (String idTemp : listID) {
                            int cardId = Integer.parseInt(idTemp);
                            Card card = cardService.getById(cardId);
                            if (card == null) {
                                throw new IllegalArgumentException("Thẻ với ID " + cardId + " không tồn tại!");
                            }
                            cardService.deleteCardById(cardId);
                        }
                    }
                    redirectAttributes.addFlashAttribute("message", "Đã xoá thành công!!!");
                    return "redirect:/admin/list-card/1";
                }
            }
        } catch (NumberFormatException e) {
            redirectAttributes.addFlashAttribute("messageError", "ID thẻ không hợp lệ!");
            return "redirect:/admin/list-card/1";
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("messageError", e.getMessage());
            return "redirect:/admin/list-card/1";
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("messageError", "Đã xảy ra lỗi không xác định!");
            return "redirect:/admin/list-card/1";
        }
    }

    // Quản lý địa chỉ (Address)
    @RequestMapping(value = "/list-address/{page}")
    public String ListAddressPage(@PathVariable Integer page,
                                  HttpServletRequest rq,
                                  RedirectAttributes redirectAttributes,
                                  Model model) {
        try {
            HttpSession session = rq.getSession();
            User user = (User) session.getAttribute("account");
            if (user == null) {
                redirectAttributes.addFlashAttribute("message", "Vui lòng đăng nhập!!!");
                return "redirect:/admin/login";
            } else {
                if (user.getRole() != 3) {
                    redirectAttributes.addFlashAttribute("message", "Tài khoản không có quyền admin!!!");
                    return "redirect:/admin/login";
                } else {
                    // Kiểm tra page hợp lệ
                    if (page == null || page < 1) {
                        throw new IllegalArgumentException("Số trang không hợp lệ!");
                    }

                    Page<Address> addressList = addressService.pagingAddress(page - 1, PAGE_SIZE);
                    int amount = addressService.findAll().size();

                    int endPage = amount / PAGE_SIZE;

                    if (amount % PAGE_SIZE != 0) {
                        endPage += 1;
                    }

                    if (page == null) {
                        page = 1;
                    }

                    List<User> userList = userService.findAll();
                    model.addAttribute("addressList", addressList);
                    model.addAttribute("tag", page);
                    model.addAttribute("endPage", endPage);
                    model.addAttribute("listUser", userList);
                    return "admin/list-address";
                }
            }
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("message", e.getMessage());
            return "redirect:/admin/list-address/1";
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("message", "Đã xảy ra lỗi không xác định!");
            return "redirect:/admin/list-address/1";
        }
    }

    @RequestMapping(value = "/add-address")
    public String AddAddress(@RequestParam(required = false, name = "addUserID") Integer addUserID,
                             @RequestParam(required = false, name = "addDescription") String addDescription,
                             HttpServletRequest rq,
                             RedirectAttributes redirectAttributes,
                             Model model) {
        try {
            HttpSession session = rq.getSession();
            User user = (User) session.getAttribute("account");
            if (user == null) {
                redirectAttributes.addFlashAttribute("message", "Vui lòng đăng nhập!!!");
                return "redirect:/admin/login";
            } else {
                if (user.getRole() != 3) {
                    redirectAttributes.addFlashAttribute("message", "Tài khoản không có quyền admin!!!");
                    return "redirect:/admin/login";
                } else {
                    // Kiểm tra dữ liệu đầu vào
                    if (addUserID == null) {
                        throw new IllegalArgumentException("ID người dùng không được để trống!");
                    }
                    if (addDescription == null || addDescription.trim().isEmpty()) {
                        throw new IllegalArgumentException("Mô tả địa chỉ không được để trống!");
                    }

                    // Kiểm tra user tồn tại
                    User userToAdd = userService.getUserById(addUserID);
                    if (userToAdd == null) {
                        throw new IllegalArgumentException("Người dùng không tồn tại!");
                    }

                    Address address = new Address();
                    address.setUser(userService.getUserById(addUserID));
                    address.setDescription(addDescription);
                    addressService.saveAddress(address);
                    redirectAttributes.addFlashAttribute("message", "Đã thêm thành công!!!");
                    return "redirect:/admin/list-address/1";
                }
            }
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("messageError", e.getMessage());
            return "redirect:/admin/list-address/1";
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("messageError", "Đã xảy ra lỗi không xác định!");
            return "redirect:/admin/list-address/1";
        }
    }

    @RequestMapping(value = "/edit-address")
    public String EditAddress(@RequestParam(required = false, name = "editID") Integer editID,
                              @RequestParam(required = false, name = "editDescription") String editDescription,
                              HttpServletRequest rq,
                              RedirectAttributes redirectAttributes,
                              Model model) {
        try {
            HttpSession session = rq.getSession();
            User user = (User) session.getAttribute("account");
            if (user == null) {
                redirectAttributes.addFlashAttribute("message", "Vui lòng đăng nhập!!!");
                return "redirect:/admin/login";
            } else {
                if (user.getRole() != 3) {
                    redirectAttributes.addFlashAttribute("message", "Tài khoản không có quyền admin!!!");
                    return "redirect:/admin/login";
                } else {
                    // Kiểm tra dữ liệu đầu vào
                    if (editID == null) {
                        throw new IllegalArgumentException("ID địa chỉ không được để trống!");
                    }
                    if (editDescription == null || editDescription.trim().isEmpty()) {
                        throw new IllegalArgumentException("Mô tả địa chỉ không được để trống!");
                    }

                    // Kiểm tra địa chỉ tồn tại
                    Address address = addressService.getById(editID);
                    if (address == null) {
                        throw new IllegalArgumentException("Địa chỉ không tồn tại!");
                    }

                    address.setDescription(editDescription);
                    addressService.saveAddress(address);
                    redirectAttributes.addFlashAttribute("message", "Đã sửa thành công!!!");
                    return "redirect:/admin/list-address/1";
                }
            }
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("messageError", e.getMessage());
            return "redirect:/admin/list-address/1";
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("messageError", "Đã xảy ra lỗi không xác định!");
            return "redirect:/admin/list-address/1";
        }
    }

    @RequestMapping(value = "/delete-address")
    public String DeleteAddress(@RequestParam(required = false, name = "deleteAddress") Integer deleteAddress,
                                @RequestParam(required = false, name = "resultAddress") String resultAddress,
                                HttpServletRequest rq,
                                RedirectAttributes redirectAttributes,
                                Model model) {
        try {
            HttpSession session = rq.getSession();
            User user = (User) session.getAttribute("account");
            if (user == null) {
                redirectAttributes.addFlashAttribute("message", "Vui lòng đăng nhập!!!");
                return "redirect:/admin/login";
            } else {
                if (user.getRole() != 3) {
                    redirectAttributes.addFlashAttribute("message", "Tài khoản không có quyền admin!!!");
                    return "redirect:/admin/login";
                } else {
                    // Kiểm tra dữ liệu đầu vào
                    if (deleteAddress == null && (resultAddress == null || resultAddress.trim().isEmpty())) {
                        throw new IllegalArgumentException("Vui lòng chọn địa chỉ để xóa!");
                    }

                    if (deleteAddress != null && deleteAddress != 0) {
                        // Kiểm tra địa chỉ tồn tại
                        Address address = addressService.getById(deleteAddress);
                        if (address == null) {
                            throw new IllegalArgumentException("Địa chỉ không tồn tại!");
                        }
                        addressService.deleteAddressById(deleteAddress);
                    } else if (resultAddress != null && !resultAddress.trim().isEmpty()) {
                        String[] listID = resultAddress.split(",");
                        for (String idTemp : listID) {
                            int addressId = Integer.parseInt(idTemp);
                            Address address = addressService.getById(addressId);
                            if (address == null) {
                                throw new IllegalArgumentException("Địa chỉ với ID " + addressId + " không tồn tại!");
                            }
                            addressService.deleteAddressById(addressId);
                        }
                    }
                    redirectAttributes.addFlashAttribute("message", "Đã xoá thành công!!!");
                    return "redirect:/admin/list-address/1";
                }
            }
        } catch (NumberFormatException e) {
            redirectAttributes.addFlashAttribute("messageError", "ID địa chỉ không hợp lệ!");
            return "redirect:/admin/list-address/1";
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("messageError", e.getMessage());
            return "redirect:/admin/list-address/1";
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("messageError", "Đã xảy ra lỗi không xác định!");
            return "redirect:/admin/list-address/1";
        }
    }
}