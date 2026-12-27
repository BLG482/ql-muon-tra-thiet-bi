package vn.ptit.qlthietbi.dto.admin;

import java.util.List;

public record ImportUsersResponse(
        int tongSoDong,
        int thanhCong,
        int thatBai,
        String matKhauMacDinh,
        List<ImportUserRowResult> ketQuaChiTiet
) {
}
