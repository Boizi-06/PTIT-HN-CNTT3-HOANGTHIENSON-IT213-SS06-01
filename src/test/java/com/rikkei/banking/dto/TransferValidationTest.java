package com.rikkei.banking.dto;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class TransferValidationTest {

    private static Validator validator;

    @BeforeAll
    static void setUpValidator() {
        try (ValidatorFactory factory = Validation.buildDefaultValidatorFactory()) {
            validator = factory.getValidator();
        }
    }

    @Test
    @DisplayName("TC01: TransferRequest hợp lệ hoàn toàn -> Không có lỗi validation")
    void testValidTransferRequest() {
        TransferRequest request = new TransferRequest(
            "ACC123456",
            "987654321012",
            "VCB",
            new BigDecimal("50000.00"),
            "Chuyen tien tra nhat"
        );

        Set<ConstraintViolation<TransferRequest>> violations = validator.validate(request);
        assertTrue(violations.isEmpty(), "Request hợp lệ không được có lỗi validation nào");
    }

    @Test
    @DisplayName("TC02: Số tiền chuyển khoản nhỏ hơn 10,000 VND -> Phải bị vi phạm @DecimalMin")
    void testAmountLessThanMinimum() {
        TransferRequest request = new TransferRequest(
            "ACC123456",
            "987654321012",
            "TCB",
            new BigDecimal("9999.00"), // < 10,000 VND
            "Chuyen tien 9999 VND"
        );

        Set<ConstraintViolation<TransferRequest>> violations = validator.validate(request);
        assertEquals(1, violations.size());
        ConstraintViolation<TransferRequest> violation = violations.iterator().next();
        assertEquals("amount", violation.getPropertyPath().toString());
        assertTrue(violation.getMessage().contains("10,000 VND"));
    }

    @Test
    @DisplayName("TC03: Mã ngân hàng không hợp lệ (Không thuộc Napas) -> Phải bị vi phạm @Pattern")
    void testInvalidBankCode() {
        TransferRequest request = new TransferRequest(
            "ACC123456",
            "987654321012",
            "XYZ_BANK", // Mã ngân hàng sai
            new BigDecimal("20000.00"),
            "Chuyen tien qua ngan hang gia lap"
        );

        Set<ConstraintViolation<TransferRequest>> violations = validator.validate(request);
        assertEquals(1, violations.size());
        ConstraintViolation<TransferRequest> violation = violations.iterator().next();
        assertEquals("bankCode", violation.getPropertyPath().toString());
        assertTrue(violation.getMessage().contains("Napas"));
    }

    @Test
    @DisplayName("TC04: Số tài khoản người nhận rỗng -> Phải bị vi phạm @NotBlank và @Pattern")
    void testBlankReceiverAccountNumber() {
        TransferRequest request = new TransferRequest(
            "ACC123456",
            "",
            "MB",
            new BigDecimal("15000.00"),
            "Chuyen tien"
        );

        Set<ConstraintViolation<TransferRequest>> violations = validator.validate(request);
        assertFalse(violations.isEmpty());
        boolean hasReceiverError = violations.stream()
                .anyMatch(v -> v.getPropertyPath().toString().equals("receiverAccountNumber"));
        assertTrue(hasReceiverError);
    }
}
