package vn.ptit.qlthietbi.dto.admin;

import java.time.LocalDateTime;

public record CauHinhHeThongResponse(
        Long id,
        String maThamSo,
        String tenThamSo,
        String giaTri,
        String donViTinh,
        String moTa,
        LocalDateTime ngayCapNhat,
        String tenNvCapNhat
) {
}
