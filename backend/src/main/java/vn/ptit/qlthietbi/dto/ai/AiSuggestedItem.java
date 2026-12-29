package vn.ptit.qlthietbi.dto.ai;

public record AiSuggestedItem(
        Long mauTbId,
        String maMauTb,
        String tenMauTb,
        String tenDanhMuc,
        int soLuongDeXuat,
        long soLuongKhaDung,
        String lyDo
) {
}
