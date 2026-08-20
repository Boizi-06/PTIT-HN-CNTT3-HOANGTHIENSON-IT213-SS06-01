package com.rikkei.banking;

import com.rikkei.banking.dto.TransferRequest;
import com.rikkei.banking.dto.TransferResponse;
import com.rikkei.banking.dto.TransactionStatus;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;

import java.math.BigDecimal;
import java.util.Set;
import java.util.UUID;

/**
 * Lớp ứng dụng chính (Main Demonstration Class) giả lập việc tiếp nhận các request chuyển khoản
 * từ AI Agent và thực thi cơ chế Validation chặt chẽ trước khi đẩy qua Core Banking.
 */
public class MainApplication {

    private static final Validator validator;

    static {
        // Khởi tạo Jakarta Validator Factory
        try (ValidatorFactory factory = Validation.buildDefaultValidatorFactory()) {
            validator = factory.getValidator();
        }
    }

    public static void main(String[] args) {
        System.out.println("==================================================================================");
        System.out.println("   RIKKEIPAY INTELLIGENT BANKING - BÀI 1: THIẾT KẾ DTO & VALIDATION GIAO DỊCH   ");
        System.out.println("==================================================================================\n");

        // ----------------------------------------------------------------------------------
        // TEST CASE 1: Request hợp lệ (Valid Request)
        // ----------------------------------------------------------------------------------
        System.out.println(">>> TEST CASE 1: Kiểm tra Giao dịch Hợp lệ");
        TransferRequest validRequest = new TransferRequest(
            "ACC_USER_9999",
            "19034567890123",
            "TCB",
            new BigDecimal("500000.00"),
            "Chuyen tien mua laptop Rikkei Store"
        );

        processTransaction("TC01-VALID", validRequest);

        System.out.println("\n----------------------------------------------------------------------------------\n");

        // ----------------------------------------------------------------------------------
        // TEST CASE 2: Request vi phạm số tiền nhỏ hơn 10,000 VND
        // ----------------------------------------------------------------------------------
        System.out.println(">>> TEST CASE 2: Vi phạm Số tiền tối thiểu (< 10,000 VND)");
        TransferRequest invalidAmountRequest = new TransferRequest(
            "ACC_USER_9999",
            "19034567890123",
            "VCB",
            new BigDecimal("5000.00"), // < 10,000 VND
            "Chuyen tien tra ly tra da"
        );

        processTransaction("TC02-INVALID-AMOUNT", invalidAmountRequest);

        System.out.println("\n----------------------------------------------------------------------------------\n");

        // ----------------------------------------------------------------------------------
        // TEST CASE 3: Request vi phạm Mã ngân hàng không hợp lệ & STK sai định dạng
        // ----------------------------------------------------------------------------------
        System.out.println(">>> TEST CASE 3: Vi phạm Mã Ngân hàng (BankCode không thuộc Napas) & STK quá ngắn");
        TransferRequest invalidBankAndAccountRequest = new TransferRequest(
            "ACC_USER_9999",
            "12345", // Quá ngắn (< 8 chữ số)
            "INVALID_BANK", // Mã ngân hàng không tồn tại trong Regex
            new BigDecimal("200000.00"),
            "Mung sinh nhat"
        );

        processTransaction("TC03-INVALID-BANK-ACCOUNT", invalidBankAndAccountRequest);

        System.out.println("\n----------------------------------------------------------------------------------\n");

        // ----------------------------------------------------------------------------------
        // TEST CASE 4: Request vi phạm Tổng hợp (Sender null/blank, Amount null, Content > 200 ký tự)
        // ----------------------------------------------------------------------------------
        System.out.println(">>> TEST CASE 4: Vi phạm Tổng hợp (Sender blank, Amount null, Description > 200 chars)");
        String longDescription = "A".repeat(250); // 250 ký tự > 200 ký tự cho phép
        TransferRequest multipleViolationsRequest = new TransferRequest(
            "   ", // Blank senderAccountId
            "",    // Blank receiverAccountNumber
            "MB",
            null,  // Null amount
            longDescription
        );

        processTransaction("TC04-MULTIPLE-VIOLATIONS", multipleViolationsRequest);

        System.out.println("\n==================================================================================");
        System.out.println("               HOÀN THÀNH DEMO CHẠY THỰC TẾ CƠ CHẾ VALIDATION DTO                 ");
        System.out.println("==================================================================================");
    }

    /**
     * Hàm xử lý giả lập giao dịch có tích hợp bước Validation dữ liệu phòng thủ.
     */
    private static void processTransaction(String testCaseId, TransferRequest request) {
        System.out.println("--> Đang xử lý Request [" + testCaseId + "]:");
        System.out.println("    + Account Nguồn : " + request.senderAccountId());
        System.out.println("    + Account Nhận  : " + request.receiverAccountNumber());
        System.out.println("    + Ngân Hàng     : " + request.bankCode());
        System.out.println("    + Số Tiền       : " + (request.amount() != null ? request.amount() + " VND" : "NULL"));
        System.out.println("    + Nội Dung      : " + (request.description() != null && request.description().length() > 30 
                ? request.description().substring(0, 30) + "..." : request.description()));

        // Thực hiện Validate DTO
        Set<ConstraintViolation<TransferRequest>> violations = validator.validate(request);

        if (!violations.isEmpty()) {
            System.err.println("\n[X] [CẢNH BÁO BẢO MẬT & DỮ LIỆU INVALID] Request bị CHẶN ĐỨNG bởi Validation Framework!");
            System.err.println("    Phát hiện " + violations.size() + " lỗi ràng buộc dữ liệu:");
            
            int count = 1;
            for (ConstraintViolation<TransferRequest> violation : violations) {
                System.err.printf("    %d. Trường [%s]: %s (Giá trị bị từ chối: '%s')\n",
                        count++,
                        violation.getPropertyPath(),
                        violation.getMessage(),
                        violation.getInvalidValue());
            }

            TransferResponse failureResponse = TransferResponse.failed(
                "Giao dịch thất bại: Dữ liệu đầu vào không hợp lệ (" + violations.size() + " lỗi validation)."
            );
            System.out.println("\n<-- Kết Quả Trả Về Core Banking: " + failureResponse);
        } else {
            String txnId = "TXN-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
            TransferResponse successResponse = TransferResponse.success(
                txnId,
                "Giao dịch chuyển khoản " + request.amount() + " VND tới tài khoản " + request.receiverAccountNumber() + " (" + request.bankCode() + ") thành công!"
            );
            System.out.println("\n[OK] [CHUYỂN KHOẢN THÀNH CÔNG] Dữ liệu hợp lệ. Đã gửi lệnh tới Core Banking!");
            System.out.println("<-- Kết Quả Trả Về Core Banking: " + successResponse);
        }
    }
}
