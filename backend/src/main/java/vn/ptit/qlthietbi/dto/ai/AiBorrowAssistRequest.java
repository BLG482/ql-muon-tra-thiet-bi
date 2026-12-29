package vn.ptit.qlthietbi.dto.ai;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

public record AiBorrowAssistRequest(
        @NotBlank(message = "Vui lòng nhập câu hỏi hoặc nhu cầu mượn thiết bị")
        @Size(max = 500, message = "Câu hỏi không được vượt quá 500 ký tự")
        String cauHoi,
        LocalDateTime tuNgay,
        LocalDateTime denNgay
) {
}
