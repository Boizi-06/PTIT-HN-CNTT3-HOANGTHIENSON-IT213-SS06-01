# BÀI 1: THIẾT KẾ DTO & RÀNG BUỘC DỮ LIỆU GIAO DỊCH CHUYỂN KHOẢN (RIKKEIPAY)

Project độc lập thuộc chuỗi thực hành **Rikkei Intelligent Banking & Assistant Suite (RikkeiPay)** - Session 6.

## Structure
```
session 6/Bai1/
├── build.gradle
├── settings.gradle
├── gradlew / gradlew.bat
├── Bai1.md
├── README.md
└── src/
    ├── main/java/com/rikkei/banking/
    │   ├── MainApplication.java
    │   └── dto/
    │       ├── TransferRequest.java
    │       ├── TransferResponse.java
    │       └── TransactionStatus.java
    └── test/java/com/rikkei/banking/dto/
        └── TransferValidationTest.java
```

## How to Run

1. **Chạy Unit Tests (JUnit 5):**
   ```bash
   ./gradlew test
   ```

2. **Chạy Demo Mô phỏng Validation (Console App):**
   ```bash
   ./gradlew run
   ```

## Key Highlights
- **Java 21 Record**: Immutable Data Transfer Object (`TransferRequest`, `TransferResponse`).
- **BigDecimal Precision**: Đảm bảo chính xác tuyệt đối các phép tính tiền tệ ngân hàng.
- **Jakarta Validation**: Tự động validation với `@DecimalMin(value="10000.00")`, `@NotBlank`, `@Pattern`, `@Size`.
- **Defensive Programming**: Ngăn chặn dữ liệu invalid từ AI Agent / LLM Function Calling trước khi tới Core Banking.
