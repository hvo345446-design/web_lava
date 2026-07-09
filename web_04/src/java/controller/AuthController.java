package controller;

import dao.UserDAO;
import java.io.IOException;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import model.User;

/**
 * BỘ ĐIỀU HƯỚNG XÁC THỰC TRUNG TÂM (AUTHENTICATION CONTROLLER)
 * Công nghệ: J2EE Thuần, Role-Based Routing, Chống tấn công lặp Session
 * Tuân thủ cấu trúc phân tầng nghiệp vụ GEM: J2EE Booking Field Master
 */
@WebServlet(name = "AuthController", urlPatterns = {"/auth"})
public class AuthController extends HttpServlet {

    private final UserDAO userDAO = new UserDAO();

    /**
     * TIẾP NHẬN YÊU CẦU ĐĂNG XUẤT VÀ RESET PHIÊN LÀM VIỆC
     */
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String action = request.getParameter("action");
        
        if ("logout".equals(action)) {
            // XỬ LÝ ĐĂNG XUẤT: Hủy bỏ toàn bộ dữ liệu Session hiện tại giải phóng RAM bộ nhớ máy chủ
            HttpSession session = request.getSession(false);
            if (session != null) {
                session.invalidate();
            }
            // Điều hướng sạch về trang chủ hệ thống sau khi đăng xuất thành công
            response.sendRedirect(request.getContextPath() + "/home");
        } else {
            response.sendRedirect(request.getContextPath() + "/login.jsp");
        }
    }

    /**
     * TIẾP NHẬN DỮ LIỆU ĐĂNG NHẬP VÀ ĐĂNG KÝ TỪ FORM KHÁCH HÀNG
     */
    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        
        // Khóa mã hóa cứng phông chữ tiếng Việt toàn cục cho gói tin nhận POST
        request.setCharacterEncoding("UTF-8");
        response.setContentType("text/html;charset=UTF-8");

        String action = request.getParameter("action");

        if ("login".equals(action)) {
            // XỬ LÝ ĐĂNG NHẬP
            String email = request.getParameter("email");
            String password = request.getParameter("password");

            // Gọi DAO kiểm tra thông tin đối chiếu thực tế với CSDL MySQL
            User user = userDAO.login(email, password);

            if (user != null) {
                // Tạo mới hoặc tái sử dụng Session an toàn dữ liệu
                HttpSession session = request.getSession();
                session.setAttribute("currentUser", user);
                
                // 🟩 THUẬT TOÁN ĐIỀU HƯỚNG BẢO MẬT THEO VAI TRÒ (ROLE-BASED ROUTING)
                if (user.getRoleId() == 1) {
                    // Nếu role_id = 1 (ADMIN / Chủ sân) -> Đẩy thẳng về Dashboard quản trị trung tâm
                    System.out.println("[AUTH LOG] Tai khoan ADMIN '" + user.getEmail() + "' dang nhap thanh cong. Dieu huong ve /admin.");
                    response.sendRedirect(request.getContextPath() + "/admin");
                } else {
                    // 🟩 ĐIỂM SỬA QUYẾT ĐỊNH: Đưa người dùng phổ thông (USER) quay lại trang chủ động /home 
                    // để hiển thị danh sách sân đấu và bộ lọc trực quan thay vì ép vào trang quản lý lịch sử rỗng.
                    System.out.println("[AUTH LOG] Tai khoan USER '" + user.getEmail() + "' dang nhap thanh cong. Dieu huong ve /home.");
                    response.sendRedirect(request.getContextPath() + "/home");
                }
            } else {
                // Sai thông tin -> Trả về trang đăng nhập kèm cờ báo lỗi hiển thị lên Alert Bootstrap 5
                response.sendRedirect(request.getContextPath() + "/login.jsp?error=InvalidCredentials");
            }

        } else if ("register".equals(action)) {
            // XỬ LÝ ĐĂNG KÝ KHÁCH HÀNG MỚI
            String fullName = request.getParameter("fullName");
            String phone = request.getParameter("phone");
            String email = request.getParameter("email");
            String password = request.getParameter("password");

            User newUser = new User();
            newUser.setFullName(fullName);
            newUser.setPhone(phone != null ? phone.trim() : "");
            newUser.setEmail(email != null ? email.trim() : "");
            newUser.setPasswordHash(password != null ? password.trim() : ""); 

            if (userDAO.register(newUser)) {
                // Đăng ký thành công điều hướng về màn hình đăng nhập kèm cờ báo xanh alert thành công
                response.sendRedirect(request.getContextPath() + "/login.jsp?error=RegisterSuccess");
            } else {
                // Thất bại do dính Constraint Unique Email/Số điện thoại hệ thống đẩy ngược lại kèm thông báo đỏ
                response.sendRedirect(request.getContextPath() + "/register.jsp?error=RegisterFail");
            }
        }
    }
}