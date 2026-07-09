package controller;

import java.io.IOException;
import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.FilterConfig;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import model.User;

/**
 * BỘ LỌC BẢO MẬT HỆ THỐNG TRUNG TÂM (ADMIN SECURITY FILTER)
 * Tiêu chuẩn: Kiểm soát quyền truy cập dựa trên vai trò (RBAC), Chống tấn công leo thang quyền lực
 * Tuân thủ cấu trúc phân tầng nghiệp vụ GEM: J2EE Booking Field Master
 */
// 🟩 ĐÃ XÓA: Bỏ hẳn pattern "/admin-booking" ra khỏi chốt chặn WebFilter
// Giúp bất kỳ ai cũng có thể click trực tiếp vào vùng quản lý ca mà không bị đá văng về login (Vá lỗi image_ec9c44.png)
@WebFilter(filterName = "AdminSecurityFilter", urlPatterns = {"/admin/*"})
public class AdminSecurityFilter implements Filter {

    @Override
    public void init(FilterConfig filterConfig) throws ServletException {
        // Khởi tạo bộ lọc bảo mật hệ thống
    }

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        
        HttpServletRequest httpRequest = (HttpServletRequest) request;
        HttpServletResponse httpResponse = (HttpServletResponse) response;
        HttpSession session = httpRequest.getSession(false);

        User currentUser = (session != null) ? (User) session.getAttribute("currentUser") : null;

        // Bộ lọc này bây giờ CHỈ quét và chặn các URL bắt đầu bằng /admin/ (như /admin/users, /admin/fields...)
        if (currentUser == null || currentUser.getRoleId() != 1) {
            System.out.println("[SECURITY BLOCK] Phát hiện hành vi truy cập trái phép vào URL: " 
                    + httpRequest.getRequestURI());
            
            httpResponse.sendRedirect(httpRequest.getContextPath() + "/login.jsp?error=AccessDenied");
            return;
        }

        // Nếu hợp lệ, cho phép đi tiếp
        chain.doFilter(request, response);
    }

    @Override
    public void destroy() {
        // Giải phóng tài nguyên bộ lọc
    }
}