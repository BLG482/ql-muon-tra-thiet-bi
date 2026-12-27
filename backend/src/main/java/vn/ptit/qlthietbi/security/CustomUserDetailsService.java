package vn.ptit.qlthietbi.security;

import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import vn.ptit.qlthietbi.entity.TaiKhoan;
import vn.ptit.qlthietbi.repository.TaiKhoanRepository;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class CustomUserDetailsService implements UserDetailsService {

    private final TaiKhoanRepository taiKhoanRepository;

    public CustomUserDetailsService(TaiKhoanRepository taiKhoanRepository) {
        this.taiKhoanRepository = taiKhoanRepository;
    }

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        TaiKhoan tk = taiKhoanRepository.findByTenDangNhapWithDetails(username)
                .orElseThrow(() -> new UsernameNotFoundException("Không tìm thấy tài khoản: " + username));
        String role = "ROLE_" + tk.getVaiTro().getTenVaiTro().name();
        boolean enabled = Boolean.TRUE.equals(tk.getTrangThai())
                && !Boolean.TRUE.equals(tk.getNguoiDung().getDaXoa());
        boolean accountNonLocked = tk.getThoiGianKhoaDen() == null
                || !tk.getThoiGianKhoaDen().isAfter(LocalDateTime.now());
        return new User(tk.getTenDangNhap(), tk.getMatKhau(), enabled, true, true, accountNonLocked,
                List.of(new SimpleGrantedAuthority(role)));
    }
}
