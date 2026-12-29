package vn.ptit.qlthietbi.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import vn.ptit.qlthietbi.common.dto.ApiResponse;
import vn.ptit.qlthietbi.entity.CauHinhHeThong;
import vn.ptit.qlthietbi.repository.CauHinhHeThongRepository;

import java.util.Map;

/**
 * Cung cấp một số tham số vận hành công khai (chỉ đọc) cho mọi tài khoản đã đăng nhập.
 */
@RestController
@RequestMapping("/api/cau-hinh")
public class PublicConfigController {

    private final CauHinhHeThongRepository cauHinhHeThongRepository;

    public PublicConfigController(CauHinhHeThongRepository cauHinhHeThongRepository) {
        this.cauHinhHeThongRepository = cauHinhHeThongRepository;
    }

    @GetMapping("/cong-khai")
    public ApiResponse<Map<String, String>> getPublicConfig() {
        String gioMoCuaKho = cauHinhHeThongRepository.findByMaThamSo("GIO_MO_CUA_KHO")
                .map(CauHinhHeThong::getGiaTri)
                .filter(v -> v != null && !v.isBlank())
                .orElse("07:30-17:00");
        String gioNhacHanTruoc = cauHinhHeThongRepository.findByMaThamSo("GIO_NHAC_HAN_TRUOC")
                .map(CauHinhHeThong::getGiaTri)
                .filter(v -> v != null && !v.isBlank())
                .orElse("24");
        return ApiResponse.ok(Map.of(
                "gioMoCuaKho", gioMoCuaKho,
                "gioNhacHanTruoc", gioNhacHanTruoc
        ));
    }
}
