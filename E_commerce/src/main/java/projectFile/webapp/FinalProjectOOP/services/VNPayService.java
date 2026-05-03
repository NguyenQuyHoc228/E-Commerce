package group5.webapp.FinalProjectOOP.services;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.servlet.http.HttpServletRequest;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.*;

@Service
public class VNPayService {

    @Value("${vnpay.tmnCode}")
    private String vnpTmnCode;

    @Value("${vnpay.hashSecret}")
    private String vnpHashSecret;

    @Value("${vnpay.payUrl}")
    private String vnpPayUrl;

    @Value("${vnpay.returnUrl}")
    private String vnpReturnUrl;

    // Tạo URL thanh toán VNPay
    public String createPaymentUrl(HttpServletRequest request, double amount, String orderInfo, String billId) throws Exception {
        String vnpVersion = "2.1.0";
        String vnpCommand = "pay";
        String vnpTxnRef = billId + "_" + System.currentTimeMillis(); // Mã đơn hàng (billId + timestamp để tránh trùng lặp)
        String vnpIpAddr = request.getRemoteAddr();
        String vnpOrderType = "billpayment";

        Map<String, String> vnpParams = new HashMap<>();
        vnpParams.put("vnp_Version", vnpVersion);
        vnpParams.put("vnp_Command", vnpCommand);
        vnpParams.put("vnp_TmnCode", vnpTmnCode);
        vnpParams.put("vnp_Amount", String.valueOf((long) (amount * 100))); // Số tiền (VND, nhân 100 theo yêu cầu VNPay)
        vnpParams.put("vnp_CurrCode", "VND");
        vnpParams.put("vnp_TxnRef", vnpTxnRef);
        vnpParams.put("vnp_OrderInfo", orderInfo);
        vnpParams.put("vnp_OrderType", vnpOrderType);
        vnpParams.put("vnp_Locale", "vn");
        vnpParams.put("vnp_ReturnUrl", vnpReturnUrl);
        vnpParams.put("vnp_IpAddr", vnpIpAddr);
        vnpParams.put("vnp_CreateDate", String.format("%tY%<tm%<td%<tH%<tM%<tS", new Date()));

        // Sắp xếp params theo thứ tự alphabet
        List<String> fieldNames = new ArrayList<>(vnpParams.keySet());
        Collections.sort(fieldNames);
        StringBuilder hashData = new StringBuilder();
        StringBuilder query = new StringBuilder();
        for (String fieldName : fieldNames) {
            String fieldValue = vnpParams.get(fieldName);
            if (fieldValue != null && !fieldValue.isEmpty()) {
                hashData.append(fieldName).append("=").append(URLEncoder.encode(fieldValue, StandardCharsets.UTF_8)).append("&");
                query.append(fieldName).append("=").append(URLEncoder.encode(fieldValue, StandardCharsets.UTF_8)).append("&");
            }
        }
        hashData.setLength(hashData.length() - 1); // Xóa dấu & cuối cùng
        query.setLength(query.length() - 1);

        // Tạo checksum
        String vnpSecureHash = hmacSHA512(hashData.toString(), vnpHashSecret);
        query.append("&vnp_SecureHash=").append(vnpSecureHash);

        return vnpPayUrl + "?" + query.toString();
    }

    // Kiểm tra tính toàn vẹn của dữ liệu trả về từ VNPay
    public boolean verifyReturn(HttpServletRequest request) throws Exception {
        Map<String, String> vnpParams = new HashMap<>();
        for (String paramName : request.getParameterMap().keySet()) {
            if (!paramName.equals("vnp_SecureHash")) {
                vnpParams.put(paramName, request.getParameter(paramName));
            }
        }

        // Tạo dữ liệu để kiểm tra checksum
        List<String> fieldNames = new ArrayList<>(vnpParams.keySet());
        Collections.sort(fieldNames);
        StringBuilder hashData = new StringBuilder();
        for (String fieldName : fieldNames) {
            String fieldValue = vnpParams.get(fieldName);
            if (fieldValue != null && !fieldValue.isEmpty()) {
                hashData.append(fieldName).append("=").append(URLEncoder.encode(fieldValue, StandardCharsets.UTF_8)).append("&");
            }
        }
        hashData.setLength(hashData.length() - 1);

        String vnpSecureHash = request.getParameter("vnp_SecureHash");
        String calculatedHash = hmacSHA512(hashData.toString(), vnpHashSecret);

        return vnpSecureHash.equals(calculatedHash);
    }

    // Hàm tạo mã HMAC SHA512
    private String hmacSHA512(String data, String key) throws Exception {
        javax.crypto.Mac mac = javax.crypto.Mac.getInstance("HmacSHA512");
        javax.crypto.spec.SecretKeySpec secretKey = new javax.crypto.spec.SecretKeySpec(key.getBytes(StandardCharsets.UTF_8), "HmacSHA512");
        mac.init(secretKey);
        byte[] hmacData = mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
        StringBuilder sb = new StringBuilder();
        for (byte b : hmacData) {
            sb.append(String.format("%02x", b));
        }
        return sb.toString();
    }
}