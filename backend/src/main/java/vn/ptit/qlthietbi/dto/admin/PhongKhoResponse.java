package vn.ptit.qlthietbi.dto.admin;

public record PhongKhoResponse(
        Long id,
        String maPhong,
        String tenPhong,
        String viTri,
        Long nvPhuTrachId,
        String tenNvPhuTrach,
        String moTa,
        long soThietBi
) {
}
