package vn.ptit.qlthietbi.dto.admin;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record PhongKhoRequest(
        @NotBlank(message = "Vui lòng nhập mã phòng kho")
        @Size(min = 2, max = 20, message = "Mã phòng kho phải từ 2 đến 20 ký tự")
        String maPhong,
        @NotBlank(message = "Vui lòng nhập tên phòng kho")
        @Size(min = 2, max = 100, message = "Tên phòng kho phải từ 2 đến 100 ký tự")
        String tenPhong,
        @NotBlank(message = "Vui lòng nhập vị trí phòng kho")
        @Size(min = 2, max = 150, message = "Vị trí phải từ 2 đến 150 ký tự")
        String viTri,
        Long nvPhuTrachId,
        @Size(max = 255, message = "Mô tả không được vượt quá 255 ký tự")
        String moTa
) {
}
