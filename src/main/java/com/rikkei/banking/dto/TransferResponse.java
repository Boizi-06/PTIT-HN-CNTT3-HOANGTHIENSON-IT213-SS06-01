package com.rikkei.banking.dto;

/**
 * Java Record đại diện cho Kết quả Giao dịch Chuyển khoản (TransferResponse).
 * Được Core Banking trả về cho AI Agent hoặc client sau khi xử lý yêu cầu chuyển khoản.
 *
 * @param transactionId Mã giao dịch duy nhất (UUID / Transaction Reference ID)
 * @param status        Trạng thái giao dịch (SUCCESS hoặc FAILED)
 * @param message       Thông báo chi tiết kết quả giao dịch
 */
public record TransferResponse(
    String transactionId,
    TransactionStatus status,
    String message
) {
    /**
     * Helper factory method tạo phản hồi giao dịch thành công.
     */
    public static TransferResponse success(String transactionId, String message) {
        return new TransferResponse(transactionId, TransactionStatus.SUCCESS, message);
    }

    /**
     * Helper factory method tạo phản hồi giao dịch thất bại.
     */
    public static TransferResponse failed(String message) {
        return new TransferResponse(null, TransactionStatus.FAILED, message);
    }
}
