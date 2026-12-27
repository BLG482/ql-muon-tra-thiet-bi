package vn.ptit.qlthietbi.dto.muontra;

import jakarta.validation.constraints.Size;

public record ReviewExtensionRequest(
        boolean chapNhan,
        @Size(max = 255, message = "Lý do từ chối không được vượt quá 255 ký tự")
        String lyDoTuChoi
) {
}
