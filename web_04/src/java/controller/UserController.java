package controller;

import dao.UserDAO;
import java.io.IOException;
import java.util.List;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import model.User;

/**
 * BỘ ĐIỀU HƯỚNG QUẢN LÝ TÀI KHOẢN KHÁCH HÀNG (USER MANAGEMENT CONTROLLER)
 * Tiêu chuẩn: Tinh gọn RBAC thông qua Filter, Chống Browser Cache, Mô hình PRG bảo mật
 */
@WebServlet(name = "UserController", urlPatterns = {"/admin/users"})
public class UserController extends HttpServlet {

    private final UserDAO userDAO = new UserDAO();

    /**
     * TẢI VÀ HIỂN THỊ DANH SÁCH KHÁCH HÀNG TOÀN HỆ THỐNG
     */
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        
        // CHẶN ĐỨNG BỘ NHỚ ĐỆM CACHE TRÌNH DUYỆT ĐỂ ĐỒNG BỘ TRẠNG THÁI KHÓA/MỞ TIME-REAL
        response.setHeader("Cache-Control", "no-cache, no-store, must-revalidate");
        response.setHeader("Pragma", "no-cache");
        response.setDateHeader("Expires", 0);

        // LƯU Ý: Không cần viết lại đoạn check quyền Admin tại đây vì AdminSecurityFilter trong web.xml đã bọc bảo vệ đường dẫn /admin/*
        
        // Đọc danh sách toàn bộ khách hàng (loại trừ tài khoản admin)
        List<User> userList = userDAO.findAllUsers();
        request.setAttribute("adminUserList", userList);
        
        // 🟩 ĐIỂM SỬA QUYẾT ĐỊNH: Dùng đường dẫn tương đối để Tomcat tìm đúng Web Pages/admin/user.jsp
        request.getRequestDispatcher("user.jsp").forward(request, response);
    }

    /**
     * THỰC THI THAO TÁC KHÓA / MỞ KHÓA TÀI KHOẢN NGƯỜI DÙNG KHÁCH HÀNG
     */
    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        
        String action = request.getParameter("action");
        
        if ("toggleStatus".equals(action)) {
            try {
                int userId = Integer.parseInt(request.getParameter("userId"));
                String currentStatus = request.getParameter("status");
                
                // Cơ chế chuyển đổi trạng thái (Toggle logic) an toàn dữ liệu
                String newStatus = "ACTIVE".equals(currentStatus) ? "LOCKED" : "ACTIVE";

                if (userDAO.updateUserStatus(userId, newStatus)) {
                    // Áp dụng mô hình PRG điều hướng sạch kèm thông điệp thành công
                    response.sendRedirect(request.getContextPath() + "/admin/users?msg=update_success");
                } else {
                    response.sendRedirect(request.getContextPath() + "/admin/users?error=failed");
                }
            } catch (NumberFormatException e) {
                e.printStackTrace();
                response.sendRedirect(request.getContextPath() + "/admin/users?error=invalid_id");
            }
        } else {
            response.sendRedirect(request.getContextPath() + "/admin/users");
        }
    }
}