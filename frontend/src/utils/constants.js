export const ROLES = {
  BORROWER: 'NguoiMuon',
  STAFF: 'NhanVienQL',
  ADMIN: 'QuanTriVien',
};

export const ROLE_LABELS = {
  NguoiMuon: 'Người mượn',
  NhanVienQL: 'Nhân viên quản lý',
  QuanTriVien: 'Quản trị viên',
};

export const ROLE_BADGE_STYLES = {
  NguoiMuon: 'bg-[#FFF1F2] text-[#A30D25] border border-[#FECDD3]',
  NhanVienQL: 'bg-stone-100 text-[#1D2126] border border-[#D8DCE3]',
  QuanTriVien: 'bg-[#262A30] text-white border border-[#262A30]',
};

export const BORROWER_TYPE_LABELS = {
  SinhVien: 'Sinh viên',
  GiangVien: 'Giảng viên',
  CanBo: 'Cán bộ',
};

export const RETURN_CONDITION_LABELS = {
  Tot: 'Tốt',
  HuHongNhe: 'Hư hỏng nhẹ',
  HuHongNang: 'Hư hỏng nặng',
  Mat: 'Mất thiết bị',
};

export const VIOLATION_TYPE_LABELS = {
  TreHan: 'Trễ hạn',
  HuHong: 'Hư hỏng',
  MatThietBi: 'Mất thiết bị',
};

export const NOTIFICATION_TYPE_LABELS = {
  NhacHan24h: 'Nhắc hạn 24h',
  DonDocQuaHan: 'Đôn đốc quá hạn',
  KetQuaDuyet: 'Kết quả duyệt',
  ViPham: 'Vi phạm',
  HeThong: 'Hệ thống',
};

export const NOTIFICATION_TYPE_STYLES = {
  NhacHan24h: 'bg-amber-50 text-amber-800 border border-amber-200',
  DonDocQuaHan: 'bg-rose-50 text-rose-800 border border-rose-200',
  KetQuaDuyet: 'bg-sky-50 text-sky-800 border border-sky-200',
  ViPham: 'bg-red-50 text-red-800 border border-red-200',
  HeThong: 'bg-slate-50 text-slate-700 border border-slate-200',
};

export const DEFAULT_HOME_BY_ROLE = {
  NguoiMuon: '/borrow/catalog',
  NhanVienQL: '/staff/loans',
  QuanTriVien: '/admin/dashboard',
};

export const STATUS_LABELS = {
  ChoDuyet: 'Chờ duyệt',
  DaDuyet: 'Đã duyệt',
  DangMuon: 'Đang mượn',
  ChoThanhToan: 'Chờ thanh toán',
  DaHoanThanh: 'Đã hoàn thành',
  TuChoi: 'Từ chối',
  DaHuy: 'Đã hủy',
  SanSang: 'Sẵn sàng',
  HongChoBaoTri: 'Hỏng chờ bảo trì',
  DangBaoTri: 'Đang bảo trì',
  DaThanhLy: 'Đã thanh lý',
  DaMat: 'Đã mất',
  DangKiemKe: 'Đang kiểm kê',
  DaChot: 'Đã chốt sổ',
  DangSua: 'Đang sửa',
  HoanThanh: 'Hoàn thành',
  KhongSuaDuoc: 'Không sửa được',
  Khop: 'Khớp thực tế',
  Thieu: 'Chưa quét',
  HongPhatHien: 'Hỏng phát hiện',
  SaiPhongKho: 'Sai phòng kho',
};

export const STATUS_STYLES = {
  SanSang: 'bg-[#DCFCE7] text-[#15803D]',
  DaHoanThanh: 'bg-[#DCFCE7] text-[#15803D]',
  HoanThanh: 'bg-[#DCFCE7] text-[#15803D]',
  Khop: 'bg-[#DCFCE7] text-[#15803D]',
  ChoDuyet: 'bg-[#FEF3C7] text-[#B45309]',
  DangKiemKe: 'bg-[#FEF3C7] text-[#B45309]',
  Thieu: 'bg-[#FEF3C7] text-[#B45309]',
  DaDuyet: 'bg-[#E0F2FE] text-[#0369A1]',
  DangMuon: 'bg-[#DBEAFE] text-[#1D4ED8]',
  ChoThanhToan: 'bg-[#FEF3C7] text-[#B45309]',
  DaChot: 'bg-[#F3F4F6] text-[#4B5563]',
  HongChoBaoTri: 'bg-[#FFEDD5] text-[#C2410C]',
  HongPhatHien: 'bg-[#FFEDD5] text-[#C2410C]',
  DangBaoTri: 'bg-[#F3E8FF] text-[#7E22CE]',
  DangSua: 'bg-[#F3E8FF] text-[#7E22CE]',
  SaiPhongKho: 'bg-[#FEE2E2] text-[#DC2626]',
  TuChoi: 'bg-[#FEE2E2] text-[#DC2626]',
  KhongSuaDuoc: 'bg-[#FEE2E2] text-[#DC2626]',
  DaHuy: 'bg-[#F3F4F6] text-[#4B5563]',
  DaThanhLy: 'bg-[#F3F4F6] text-[#4B5563]',
  DaMat: 'bg-[#FEE2E2] text-[#DC2626]',
};
