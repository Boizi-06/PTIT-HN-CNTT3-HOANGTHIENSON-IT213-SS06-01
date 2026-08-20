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
 * 
 * Sử dụng Jakarta Validation Annotations trực tiếp trên record components
 * để đảm bảo tính phòng thủ và toàn vẹn dữ liệu giao dịch.
 *
 * @param senderAccountId       ID tài khoản nguồn của người dùng đang đăng nhập
 * @param receiverAccountNumber Số tài khoản người nhận (chỉ chứa 8-20 chữ số)
 * @param bankCode              Mã ngân hàng nhận (VCB, TCB, MB, BIDV, CTG, ACB, VPB, TPB, STB,...)
 * @param amount                Số tiền chuyển khoản (kiểu BigDecimal, tối thiểu 10,000 VND)
 * @param description           Nội dung chuyển khoản (tối đa 200 ký tự)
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
