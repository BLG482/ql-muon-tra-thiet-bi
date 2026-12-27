package vn.ptit.qlthietbi.dto.admin;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record DanhMucRequest(
        @NotBlank(message = "Vui lòng nhập mã danh mục")
        @Size(min = 2, max = 20, message = "Mã danh mục phải từ 2 đến 20 ký tự")
        String maDanhMuc,
        @NotBlank(message = "Vui lòng nhập tên danh mục")
        @Size(min = 2, max = 100, message = "Tên danh mục phải từ 2 đến 100 ký tự")
        String tenDanhMuc,
        @Size(max = 500, message = "Mô tả không được vượt quá 500 ký tự")
        String moTa
) {
}
