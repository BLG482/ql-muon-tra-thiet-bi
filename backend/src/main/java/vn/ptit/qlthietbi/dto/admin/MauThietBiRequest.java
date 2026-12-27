package vn.ptit.qlthietbi.dto.admin;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record MauThietBiRequest(
        @NotBlank(message = "Vui lòng nhập mã mẫu thiết bị")
        @Size(min = 3, max = 20, message = "Mã mẫu thiết bị phải từ 3 đến 20 ký tự")
        String maMauTb,
        @NotNull(message = "Vui lòng chọn danh mục thiết bị")
        Long danhMucId,
        @NotBlank(message = "Vui lòng nhập tên mẫu thiết bị")
        @Size(min = 2, max = 150, message = "Tên mẫu thiết bị phải từ 2 đến 150 ký tự")
        String tenMauTb,
        @NotBlank(message = "Vui lòng nhập hãng sản xuất")
        @Size(min = 1, max = 100, message = "Hãng sản xuất phải từ 1 đến 100 ký tự")
        String hangSanXuat,
        @NotBlank(message = "Vui lòng nhập model")
        @Size(min = 1, max = 100, message = "Model phải từ 1 đến 100 ký tự")
        String model,
        @Size(max = 1000, message = "Thông số kỹ thuật không được vượt quá 1000 ký tự")
        String thongSoKyThuat,
        @Size(max = 500, message = "Phụ kiện kèm theo không được vượt quá 500 ký tự")
        String phuKienKemTheo,
        @NotNull(message = "Vui lòng nhập nguyên giá mặc định")
        @DecimalMin(value = "0.00", message = "Nguyên giá mặc định không được âm")
        BigDecimal nguyenGiaMacDinh,
        @Size(max = 255, message = "Đường dẫn hình ảnh không được vượt quá 255 ký tự")
        String hinhAnhUrl
) {
}
