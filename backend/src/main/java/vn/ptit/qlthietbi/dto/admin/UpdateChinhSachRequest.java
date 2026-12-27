package vn.ptit.qlthietbi.dto.admin;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record UpdateChinhSachRequest(
        @NotNull(message = "Vui lòng nhập số thiết bị tối đa")
        @Min(value = 1, message = "Số thiết bị tối đa phải ít nhất là 1")
        Integer soTbToiDa,
        @NotNull(message = "Vui lòng nhập số ngày mượn tối đa")
        @Min(value = 1, message = "Số ngày mượn tối đa phải ít nhất là 1")
        Integer soNgayMuonToiDa,
        @NotNull(message = "Vui lòng nhập số lần gia hạn tối đa")
        @Min(value = 0, message = "Số lần gia hạn tối đa không được âm")
        Integer soLanGiaHanToiDa,
        @NotNull(message = "Vui lòng nhập số ngày gia hạn tối đa")
        @Min(value = 0, message = "Số ngày gia hạn tối đa không được âm")
        Integer soNgayGiaHanToiDa,
        @NotNull(message = "Vui lòng nhập đơn giá phạt trễ")
        @DecimalMin(value = "0.00", message = "Đơn giá phạt trễ không được âm")
        BigDecimal donGiaPhatTre,
        @NotNull(message = "Vui lòng nhập số giờ tự động hủy")
        @Min(value = 1, message = "Số giờ tự động hủy phải ít nhất là 1")
        Integer gioTuDongHuy
) {
}
