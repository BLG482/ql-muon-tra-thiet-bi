package vn.ptit.qlthietbi.service;

import org.springframework.stereotype.Service;
import vn.ptit.qlthietbi.common.enums.TrangThaiPhieuMuon;
import vn.ptit.qlthietbi.repository.ChiTietPhieuMuonRepository;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.TreeMap;

@Service
public class LoanAvailabilityService {
    private final ChiTietPhieuMuonRepository details;

    public LoanAvailabilityService(ChiTietPhieuMuonRepository details) {
        this.details = details;
    }

    // Số máy bị giữ đồng thời lớn nhất theo mẫu trong khoảng [start, end).
    public Map<Long, Long> peakHeldByModel(Collection<Long> modelIds, Long excludedLoanId,
                                           LocalDateTime start, LocalDateTime end, LocalDateTime now) {
        if (modelIds.isEmpty()) return Map.of();
        var changes = new HashMap<Long, TreeMap<LocalDateTime, Long>>();
        for (var slot : details.findReservationWindows(modelIds, excludedLoanId, start, end, now)) {
            LocalDateTime from = slot.getNgayMuonDuKien().isBefore(start) ? start : slot.getNgayMuonDuKien();
            LocalDateTime to = slot.getHanTra();
            // Máy đã quá hạn nhưng chưa trả vẫn bị giữ khi tra cứu để mượn ngay.
            if (slot.getTrangThaiPhieu() == TrangThaiPhieuMuon.DangMuon && !to.isAfter(now)) {
                to = end;
            }
            var events = changes.computeIfAbsent(slot.getMauTbId(), id -> new TreeMap<>());
            // Gộp lượt trả và lượt mượn cùng thời điểm để hai ca liền nhau không bị cộng trùng.
            events.merge(from, 1L, Long::sum);
            if (to.isBefore(end)) events.merge(to, -1L, Long::sum);
        }

        Map<Long, Long> peaks = new HashMap<>();
        changes.forEach((id, events) -> {
            long held = 0, peak = 0;
            for (long delta : events.values()) {
                held += delta;
                peak = Math.max(peak, held);
            }
            peaks.put(id, peak);
        });
        return peaks;
    }
}
