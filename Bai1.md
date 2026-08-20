# BÀI 1: THIẾT KẾ DTO & RÀNG BUỘC DỮ LIỆU GIAO DỊCH CHUYỂN KHOẢN (RIKKEIPAY)

---

## 1. BỐI CẢNH NGHIỆP VỤ & MỤC TIÊU KỸ THUẬT

Trong hệ sinh thái **Rikkei Intelligent Banking & Assistant Suite (RikkeiPay)**, phân hệ trợ lý ảo (Banking AI Agent) chịu trách nhiệm tiếp nhận câu lệnh ngôn ngữ tự nhiên từ khách hàng (ví dụ: *"Chuyển 500k cho số tài khoản 19034567890123 ngân hàng Techcombank nội dung mua đồ"*).

Khi sử dụng cơ chế **Function Calling / Tool Calling** trong Spring AI, mô hình LLM sẽ trích xuất các tham số từ câu thoại của người dùng để đóng gói thành một đối tượng dữ liệu **DTO (Data Transfer Object)** và truyền tới hệ thống Core Banking qua hàm backend.

### Rủi ro nếu không Validation chặt chẽ:
1. **Trích xuất sai hoặc thiếu thông tin:** LLM có thể trích xuất số tiền âm, số tiền quá nhỏ (dưới hạn mức tối thiểu 10,000 VND), hoặc thiếu số tài khoản nhận.
2. **Ngân hàng không hợp lệ / Mã ngân hàng ảo:** LLM có thể tự bịa ra mã ngân hàng không thuộc hệ thống liên thông Napas (như `ABC_BANK`).
3. **Mất mát độ chính xác tiền tệ (Floating-Point Precision Loss):** Nếu dùng `double` hoặc `float`, việc tính toán số tiền chuyển khoản dễ gặp lỗi đại số nhị phân IEEE 754 (ví dụ: `0.1 + 0.2 = 0.30000000000000004`), dẫn đến sai lệch số dư tài khoản.

---

## 2. PHƯƠNG ÁN THIẾT KẾ DTO & BẢO VỆ PHÒNG THỦ

### 2.1. Sử dụng Java Record thay vì POJO truyền thống
- **Immutability (Tính bất biến):** Record tạo ra các thuộc tính `final`, ngăn chặn việc thay đổi dữ liệu trái phép của DTO sau khi được trích xuất từ LLM.
- **Thread-Safety (An toàn đa luồng):** Đảm bảo an toàn tuyệt đối khi truyền ngữ cảnh giao dịch qua nhiều luồng xử lý bất đồng bộ.
- **Conciseness & Transparency:** Loại bỏ boilerplate code (getter, setter, equals, hashCode, toString) và tương thích hoàn hảo với Spring AI Function Calling JSON Schema Generator.

### 2.2. Kiểu dữ liệu `BigDecimal` cho `amount`
- Đảm bảo chính xác tuyệt đối các con số tiền tệ giao dịch ngân hàng.
- Kết hợp với `@DecimalMin(value = "10000.00")` để ngăn chặn chuyển khoản dưới 10,000 VND.

### 2.3. Các ràng buộc Jakarta Validation trực tiếp trên Record Components
- `senderAccountId`: `@NotBlank` -> Đảm bảo tài khoản nguồn của người dùng đăng nhập luôn tồn tại.
- `receiverAccountNumber`: `@NotBlank`, `@Pattern(regexp = "^[0-9]{8,20}$")` -> Đảm bảo STK nhận gồm 8 đến 20 chữ số.
- `bankCode`: `@NotBlank`, `@Pattern(regexp = "^(VCB|TCB|MB|BIDV|CTG|ACB|VPB|TPB|STB|VAB|EIB|MSB|OCB|SHB)$")` -> Ép buộc mã ngân hàng thuộc danh sách ngân hàng Napas chính thức.
- `amount`: `@NotNull`, `@DecimalMin(value = "10000.00")`, `@Digits(integer = 12, fraction = 2)` -> Giới hạn hạn mức tối thiểu 10,000 VND và định dạng tiền tệ hợp lệ.
- `description`: `@NotBlank`, `@Size(max = 200)` -> Đảm bảo nội dung chuyển khoản không trống và không vượt quá 200 ký tự.

---

## 3. MÃ NGUỒN HOÀN CHỈNH

### 3.1. `TransferRequest.java` (Input DTO)

```java
package com.rikkei.banking.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

/**
 * Java Record đại diện cho Yêu cầu Chuyển Khoản (TransferRequest).
 * Được sử dụng làm DTO giao tiếp giữa AI Agent (Function Calling) và Core Banking System.
 */
public record TransferRequest(
    @NotBlank(message = "ID tài khoản nguồn (senderAccountId) không được để trống")
    String senderAccountId,

    @NotBlank(message = "Số tài khoản người nhận (receiverAccountNumber) không được để trống")
    @Pattern(regexp = "^[0-9]{8,20}$", message = "Số tài khoản người nhận phải từ 8 đến 20 chữ số hợp lệ")
    String receiverAccountNumber,

    @NotBlank(message = "Mã ngân hàng nhận (bankCode) không được để trống")
    @Pattern(
        regexp = "^(VCB|TCB|MB|BIDV|CTG|ACB|VPB|TPB|STB|VAB|EIB|MSB|OCB|SHB)$",
        message = "Mã ngân hàng nhận không hợp lệ. Phải thuộc danh sách ngân hàng liên thông Napas (VCB, TCB, MB, BIDV, CTG, ACB, VPB, TPB, STB...)"
    )
    String bankCode,

    @NotNull(message = "Số tiền chuyển khoản (amount) không được để null")
    @DecimalMin(value = "10000.00", message = "Số tiền chuyển khoản tối thiểu phải từ 10,000 VND")
    @Digits(integer = 12, fraction = 2, message = "Số tiền không hợp lệ (Tối đa 12 chữ số nguyên và 2 chữ số thập phân)")
    BigDecimal amount,

    @NotBlank(message = "Nội dung chuyển khoản (description) không được để trống")
    @Size(max = 200, message = "Nội dung chuyển khoản không được vượt quá 200 ký tự")
    String description
) {
}
```

---

### 3.2. `TransactionStatus.java` (Enum Trạng Thái)

```java
package com.rikkei.banking.dto;

public enum TransactionStatus {
    SUCCESS,
    FAILED
}
```

---

### 3.3. `TransferResponse.java` (Output DTO)

```java
package com.rikkei.banking.dto;

/**
 * Java Record đại diện cho Kết quả Giao dịch Chuyển khoản (TransferResponse).
 */
public record TransferResponse(
    String transactionId,
    TransactionStatus status,
    String message
) {
    public static TransferResponse success(String transactionId, String message) {
        return new TransferResponse(transactionId, TransactionStatus.SUCCESS, message);
    }

    public static TransferResponse failed(String message) {
        return new TransferResponse(null, TransactionStatus.FAILED, message);
    }
}
```

---

### 3.4. `MainApplication.java` (Minh Chứng Chạy Thực Tế)

```java
package com.rikkei.banking;

import com.rikkei.banking.dto.TransferRequest;
import com.rikkei.banking.dto.TransferResponse;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;

import java.math.BigDecimal;
import java.util.Set;
import java.util.UUID;

public class MainApplication {

    private static final Validator validator;

    static {
        try (ValidatorFactory factory = Validation.buildDefaultValidatorFactory()) {
            validator = factory.getValidator();
        }
    }

    public static void main(String[] args) {
        System.out.println("==================================================================================");
        System.out.println("   RIKKEIPAY INTELLIGENT BANKING - BÀI 1: THIẾT KẾ DTO & VALIDATION GIAO DỊCH   ");
        System.out.println("==================================================================================\n");

        // TEST CASE 1: Hợp lệ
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

        // TEST CASE 2: Vi phạm số tiền < 10,000 VND
        System.out.println(">>> TEST CASE 2: Vi phạm Số tiền tối thiểu (< 10,000 VND)");
        TransferRequest invalidAmountRequest = new TransferRequest(
            "ACC_USER_9999",
            "19034567890123",
            "VCB",
            new BigDecimal("5000.00"),
            "Chuyen tien tra ly tra da"
        );
        processTransaction("TC02-INVALID-AMOUNT", invalidAmountRequest);

        System.out.println("\n----------------------------------------------------------------------------------\n");

        // TEST CASE 3: Vi phạm Mã ngân hàng & STK sai
        System.out.println(">>> TEST CASE 3: Vi phạm Mã Ngân hàng (BankCode không thuộc Napas) & STK quá ngắn");
        TransferRequest invalidBankAndAccountRequest = new TransferRequest(
            "ACC_USER_9999",
            "12345",
            "INVALID_BANK",
            new BigDecimal("200000.00"),
            "Mung sinh nhat"
        );
        processTransaction("TC03-INVALID-BANK-ACCOUNT", invalidBankAndAccountRequest);

        System.out.println("\n----------------------------------------------------------------------------------\n");

        // TEST CASE 4: Vi phạm Tổng hợp
        System.out.println(">>> TEST CASE 4: Vi phạm Tổng hợp (Sender blank, Amount null, Description > 200 chars)");
        String longDescription = "A".repeat(250);
        TransferRequest multipleViolationsRequest = new TransferRequest(
            "   ",
            "",
            "MB",
            null,
            longDescription
        );
        processTransaction("TC04-MULTIPLE-VIOLATIONS", multipleViolationsRequest);

        System.out.println("\n==================================================================================");
        System.out.println("               HOÀN THÀNH DEMO CHẠY THỰC TẾ CƠ CHẾ VALIDATION DTO                 ");
        System.out.println("==================================================================================");
    }

    private static void processTransaction(String testCaseId, TransferRequest request) {
        System.out.println("--> Đang xử lý Request [" + testCaseId + "]:");
        System.out.println("    + Account Nguồn : " + request.senderAccountId());
        System.out.println("    + Account Nhận  : " + request.receiverAccountNumber());
        System.out.println("    + Ngân Hàng     : " + request.bankCode());
        System.out.println("    + Số Tiền       : " + (request.amount() != null ? request.amount() + " VND" : "NULL"));
        System.out.println("    + Nội Dung      : " + (request.description() != null && request.description().length() > 30 
                ? request.description().substring(0, 30) + "..." : request.description()));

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
```

---

## 4. MINH CHỨNG CHẠY THỰC TẾ & CONSOLE LOGS

Dưới đây là Console Log thu được khi chạy lệnh `./gradlew run` chứng minh cơ chế Jakarta Validation chặn đứng toàn bộ các request không hợp lệ trước khi gửi sang Core Banking:

```text
08:14:21.494 [main] INFO org.hibernate.validator.internal.util.Version -- HV000001: Hibernate Validator 8.0.1.Final
==================================================================================
   RIKKEIPAY INTELLIGENT BANKING - BÀI 1: THIẾT KẾ DTO & VALIDATION GIAO DỊCH   
==================================================================================

>>> TEST CASE 1: Kiểm tra Giao dịch Hợp lệ
--> Đang xử lý Request [TC01-VALID]:
    + Account Nguồn : ACC_USER_9999
    + Account Nhận  : 19034567890123
    + Ngân Hàng     : TCB
    + Số Tiền       : 500000.00 VND
    + Nội Dung      : Chuyen tien mua laptop Rikkei ...

[OK] [CHUYỂN KHOẢN THÀNH CÔNG] Dữ liệu hợp lệ. Đã gửi lệnh tới Core Banking!
<-- Kết Quả Trả Về Core Banking: TransferResponse[transactionId=TXN-A356581B, status=SUCCESS, message=Giao dịch chuyển khoản 500000.00 VND tới tài khoản 19034567890123 (TCB) thành công!]

----------------------------------------------------------------------------------

>>> TEST CASE 2: Vi phạm Số tiền tối thiểu (< 10,000 VND)
--> Đang xử lý Request [TC02-INVALID-AMOUNT]:
    + Account Nguồn : ACC_USER_9999
    + Account Nhận  : 19034567890123
    + Ngân Hàng     : VCB
    + Số Tiền       : 5000.00 VND
    + Nội Dung      : Chuyen tien tra ly tra da

[X] [CẢNH BÁO BẢO MẬT & DỮ LIỆU INVALID] Request bị CHẶN ĐỨNG bởi Validation Framework!
    Phát hiện 1 lỗi ràng buộc dữ liệu:
    1. Trường [amount]: Số tiền chuyển khoản tối thiểu phải từ 10,000 VND (Giá trị bị từ chối: '5000.00')

<-- Kết Quả Trả Về Core Banking: TransferResponse[transactionId=null, status=FAILED, message=Giao dịch thất bại: Dữ liệu đầu vào không hợp lệ (1 lỗi validation).]

----------------------------------------------------------------------------------

>>> TEST CASE 3: Vi phạm Mã Ngân hàng (BankCode không thuộc Napas) & STK quá ngắn
--> Đang xử lý Request [TC03-INVALID-BANK-ACCOUNT]:
    + Account Nguồn : ACC_USER_9999
    + Account Nhận  : 12345
    + Ngân Hàng     : INVALID_BANK
    + Số Tiền       : 200000.00 VND
    + Nội Dung      : Mung sinh nhat

[X] [CẢNH BÁO BẢO MẬT & DỮ LIỆU INVALID] Request bị CHẶN ĐỨNG bởi Validation Framework!
    Phát hiện 2 lỗi ràng buộc dữ liệu:
    1. Trường [receiverAccountNumber]: Số tài khoản người nhận phải từ 8 đến 20 chữ số hợp lệ (Giá trị bị từ chối: '12345')
    2. Trường [bankCode]: Mã ngân hàng nhận không hợp lệ. Phải thuộc danh sách ngân hàng liên thông Napas (VCB, TCB, MB, BIDV, CTG, ACB, VPB, TPB, STB...) (Giá trị bị từ chối: 'INVALID_BANK')

<-- Kết Quả Trả Về Core Banking: TransferResponse[transactionId=null, status=FAILED, message=Giao dịch thất bại: Dữ liệu đầu vào không hợp lệ (2 lỗi validation).]

----------------------------------------------------------------------------------

>>> TEST CASE 4: Vi phạm Tổng hợp (Sender blank, Amount null, Description > 200 chars)
--> Đang xử lý Request [TC04-MULTIPLE-VIOLATIONS]:
    + Account Nguồn :    
    + Account Nhận  : 
    + Ngân Hàng     : MB
    + Số Tiền       : NULL
    + Nội Dung      : AAAAAAAAAAAAAAAAAAAAAAAAAAAAAA...

[X] [CẢNH BÁO BẢO MẬT & DỮ LIỆU INVALID] Request bị CHẶN ĐỨNG bởi Validation Framework!
    Phát hiện 5 lỗi ràng buộc dữ liệu:
    1. Trường [senderAccountId]: ID tài khoản nguồn (senderAccountId) không được để trống (Giá trị bị từ chối: '   ')
    2. Trường [receiverAccountNumber]: Số tài khoản người nhận phải từ 8 đến 20 chữ số hợp lệ (Giá trị bị từ chối: '')
    3. Trường [receiverAccountNumber]: Số tài khoản người nhận (receiverAccountNumber) không được để trống (Giá trị bị từ chối: '')
    4. Trường [description]: Nội dung chuyển khoản không được vượt quá 200 ký tự (Giá trị bị từ chối: 'AAAAA...')
    5. Trường [amount]: Số tiền chuyển khoản (amount) không được để null (Giá trị bị từ chối: 'null')

<-- Kết Quả Trả Về Core Banking: TransferResponse[transactionId=null, status=FAILED, message=Giao dịch thất bại: Dữ liệu đầu vào không hợp lệ (5 lỗi validation).]

==================================================================================
               HOÀN THÀNH DEMO CHẠY THỰC TẾ CƠ CHẾ VALIDATION DTO                 
==================================================================================

BUILD SUCCESSFUL in 12s
```

---

## 5. KẾT LUẬN & HƯỚNG DẪN ĐÓNG GÓI PROJEKT

1. **Kiến trúc DTO đã sẵn sàng:** `TransferRequest` và `TransferResponse` đáp ứng đầy đủ yêu cầu nghiệp vụ ngân hàng an toàn.
2. **Cơ chế Validation phòng thủ:** Chặn đứng 100% dữ liệu lỗi trích xuất từ LLM trước khi thực hiện giao dịch thực tế trên hệ thống Core Banking.
3. **Cách thực thi dự án:**
   - Compile & Run Test suite: `./gradlew test`
   - Run Demo Application: `./gradlew run`
