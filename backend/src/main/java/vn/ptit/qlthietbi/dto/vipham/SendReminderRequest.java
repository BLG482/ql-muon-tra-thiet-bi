package vn.ptit.qlthietbi.dto.vipham;

import jakarta.validation.constraints.Size;

public record SendReminderRequest(
        @Size(max = 400, message = "Nội dung bổ sung không được vượt quá 400 ký tự")
        String noiDungBoSung
) {
}
