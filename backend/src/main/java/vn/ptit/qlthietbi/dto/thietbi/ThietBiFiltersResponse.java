package vn.ptit.qlthietbi.dto.thietbi;

import java.util.List;

public record ThietBiFiltersResponse(
        List<DanhMucItem> danhMucs,
        List<PhongKhoItem> phongKhos
) {
    public record DanhMucItem(Long id, String maDanhMuc, String tenDanhMuc) {
    }

    public record PhongKhoItem(Long id, String maPhong, String tenPhong, String viTri) {
    }
}
