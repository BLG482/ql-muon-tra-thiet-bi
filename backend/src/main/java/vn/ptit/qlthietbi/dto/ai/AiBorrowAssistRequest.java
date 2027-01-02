package vn.ptit.qlthietbi.dto.ai;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

public record AiBorrowAssistRequest(
        @NotBlank(message = "Vui lòng nhập câu hỏi hoặc nhu cầu mượn thiết bị")
        @Size(max = 500, message = "Câu hỏi không được vượt quá 500 ký tự")
        String cauHoi,
        LocalDateTime tuNgay,
        LocalDateTime denNgay,
        @Size(max = 10) List<@NotNull @Valid PreviousItem> mauTbTruoc
) {
    public record PreviousItem(@NotNull Long mauTbId, @Min(1) @Max(50) int soLuong) {}

    public AiBorrowAssistRequest(String cauHoi, LocalDateTime tuNgay, LocalDateTime denNgay) {
        this(cauHoi, tuNgay, denNgay, null);
    }
}
