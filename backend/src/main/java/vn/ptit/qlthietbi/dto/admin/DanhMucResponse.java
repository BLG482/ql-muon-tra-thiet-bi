package vn.ptit.qlthietbi.dto.admin;

public record DanhMucResponse(
        Long id,
        String maDanhMuc,
        String tenDanhMuc,
        String moTa,
        long soMauThietBi
) {
}
