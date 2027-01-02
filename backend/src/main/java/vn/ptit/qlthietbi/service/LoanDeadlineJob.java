package vn.ptit.qlthietbi.service;

import java.time.LocalDateTime;
import vn.ptit.qlthietbi.repository.PhieuMuonRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@EnableScheduling
@ConditionalOnProperty(name = "app.loans.scheduler", matchIfMissing = true)
class LoanDeadlineJob {
    private static final Logger log = LoggerFactory.getLogger(LoanDeadlineJob.class);
    private final QlMuonTraService loans;

    private final PhieuMuonRepository repository;

    LoanDeadlineJob(QlMuonTraService loans, PhieuMuonRepository repository) {
        this.repository = repository;
        this.loans = loans;
    }

    @Scheduled(fixedDelay = 60000)
    void process() {
        var now = LocalDateTime.now();
        int warningHours = loans.getDueSoonWarningHours();
        for (Long id : repository.findDeadlineCandidates(now, now.plusHours(warningHours))) {
            try {
                loans.processDeadline(id, now, warningHours);
            } catch (RuntimeException ex) {
                log.error("Không thể cập nhật hạn phiếu {}", id, ex);
            }
        }
    }
}
