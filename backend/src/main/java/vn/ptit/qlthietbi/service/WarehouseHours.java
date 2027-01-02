package vn.ptit.qlthietbi.service;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import vn.ptit.qlthietbi.common.exception.BusinessException;
import vn.ptit.qlthietbi.repository.CauHinhHeThongRepository;

record WarehouseHours(LocalTime open, LocalTime close) {
    static WarehouseHours load(CauHinhHeThongRepository repo) {
        return parse(repo.findByMaThamSo("GIO_MO_CUA_KHO")
                .map(cfg -> cfg.getGiaTri()).orElse("07:30-17:00"));
    }

    static WarehouseHours parse(String text) {
        var times = text.trim().split("\\s*-\\s*", -1);
        if (times.length == 2 && times[0].length() == 5 && times[1].length() == 5) {
            try {
                var start = LocalTime.parse(times[0]);
                var end = LocalTime.parse(times[1]);
                if (start.isBefore(end)) return new WarehouseHours(start, end);
            } catch (DateTimeParseException ignored) {
                // Report the same format hint for malformed and reversed times.
            }
        }
        throw new BusinessException("Giờ mở kho phải có dạng 07:30-17:00 và giờ mở phải trước giờ đóng.");
    }

    void check(LocalDateTime time) {
        if (time.toLocalTime().isBefore(open) || time.toLocalTime().isAfter(close)) {
            throw new BusinessException("Vui lòng chọn giờ nhận và trả trong giờ mở kho " + open + "–" + close + ".");
        }
    }
}
