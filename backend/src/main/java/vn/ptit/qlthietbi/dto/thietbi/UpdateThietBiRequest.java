package vn.ptit.qlthietbi.dto.thietbi;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import vn.ptit.qlthietbi.common.enums.TrangThaiThietBi;

import java.math.BigDecimal;
import java.time.LocalDate;

public record UpdateThietBiRequest(
        @NotNull(message = "Vui lòng chọn phòng kho")
        Long phongKhoId,
        @NotBlank(message = "Vui lòng nhập số Serial")
        @Size(min = 3, max = 50, message = "Số Serial phải từ 3 đến 50 ký tự")
        String soSerial,
        @NotBlank(message = "Vui lòng nhập mã QR")
        @Size(min = 3, max = 100, message = "Mã QR phải từ 3 đến 100 ký tự")
        String maQr,
        @NotNull(message = "Vui lòng chọn ngày nhập")
        LocalDate ngayNhap,
        @NotNull(message = "Vui lòng nhập giá trị thiết bị")
        @DecimalMin(value = "0.00", message = "Giá trị thiết bị không được âm")
        BigDecimal giaTri,
        TrangThaiThietBi trangThai,
        @Size(max = 255, message = "Ghi chú không được vượt quá 255 ký tự")
        String ghiChu
) {
}
