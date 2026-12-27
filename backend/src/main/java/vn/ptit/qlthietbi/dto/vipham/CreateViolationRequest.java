package vn.ptit.qlthietbi.dto.vipham;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import vn.ptit.qlthietbi.common.enums.LoaiViPham;

import java.math.BigDecimal;

public record CreateViolationRequest(
        @NotNull(message = "Vui lòng chọn phiếu mượn")
        Long phieuMuonId,
        Long chiTietPmId,
        @NotNull(message = "Vui lòng chọn loại vi phạm")
        LoaiViPham loaiViPham,
        @NotBlank(message = "Vui lòng nhập mô tả vi phạm")
        @Size(min = 5, max = 500, message = "Mô tả vi phạm phải từ 5 đến 500 ký tự")
        String moTa,
        @Min(value = 0, message = "Số ngày trễ không được âm")
        Integer soNgayTre,
        @DecimalMin(value = "0.00", message = "Chi phí đền bù không được âm")
        BigDecimal chiPhiDenBu
) {
}
