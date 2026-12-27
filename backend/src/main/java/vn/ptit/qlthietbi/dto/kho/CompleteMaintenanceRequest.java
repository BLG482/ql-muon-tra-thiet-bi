package vn.ptit.qlthietbi.dto.kho;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import vn.ptit.qlthietbi.common.enums.TrangThaiBaoTri;

import java.math.BigDecimal;
import java.time.LocalDate;

public record CompleteMaintenanceRequest(
        @NotNull(message = "Vui lòng chọn kết quả nghiệm thu")
        TrangThaiBaoTri ketQua,
        LocalDate ngayHoanThanh,
        @DecimalMin(value = "0.00", message = "Chi phí sửa chữa không được âm")
        BigDecimal chiPhi,
        @Size(max = 255, message = "Ghi chú nghiệm thu không được vượt quá 255 ký tự")
        String ghiChuNghiemThu
) {
}
