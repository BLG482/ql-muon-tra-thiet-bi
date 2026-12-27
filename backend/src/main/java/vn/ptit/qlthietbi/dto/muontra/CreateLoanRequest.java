package vn.ptit.qlthietbi.dto.muontra;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;
import java.util.List;

public record CreateLoanRequest(
        @NotNull(message = "Thời gian mượn dự kiến không được để trống")
        LocalDateTime ngayMuonDuKien,

        @NotNull(message = "Hạn trả không được để trống")
        LocalDateTime hanTra,

        @NotBlank(message = "Mục đích sử dụng không được để trống")
        @Size(max = 255, message = "Mục đích sử dụng không được vượt quá 255 ký tự")
        String mucDichSuDung,

        @NotEmpty(message = "Vui lòng chọn ít nhất 1 thiết bị để mượn")
        @Valid
        List<CreateLoanItemRequest> items
) {
}
