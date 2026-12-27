package vn.ptit.qlthietbi.dto.kho;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

public record CreateMaintenanceRequest(
        @NotNull(message = "Vui lòng chọn cá thể thiết bị cần bảo trì")
        Long thietBiId,
        Long chiTietPmId,
        Long chiTietKkId,
        @Size(max = 150, message = "Đơn vị sửa chữa không được vượt quá 150 ký tự")
        String donViSuaChua,
        LocalDate ngayBatDau,
        @NotBlank(message = "Vui lòng nhập nội dung sửa chữa")
        @Size(min = 5, max = 500, message = "Nội dung sửa chữa phải từ 5 đến 500 ký tự")
        String noiDungSuaChua,
        @DecimalMin(value = "0.00", message = "Chi phí dự kiến không được âm")
        BigDecimal chiPhi
) {
}
