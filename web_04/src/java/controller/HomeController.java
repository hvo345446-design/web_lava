package controller;

import dao.FieldDAO;
import java.io.IOException;
import java.util.List;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import model.Field;

/**
 * BỘ ĐIỀU HƯỚNG TRANG CHỦ HỆ THỐNG (CENTRAL HOME CONTROLLER)
 * Tiêu chuẩn: J2EE Thuần, Chống Browser Cache, Đồng bộ dữ liệu hiển thị đa tầng
 * Tuân thủ cấu trúc phân tầng nghiệp vụ GEM: J2EE Booking Field Master
 */
@WebServlet(name = "HomeController", urlPatterns = {"/home", ""}) 
public class HomeController extends HttpServlet {

    private final FieldDAO fieldDAO = new FieldDAO();

    /**
     * TIẾP NHẬN YÊU CẦU TRUY CẬP, XỬ LÝ BỘ LỌC BỘ MÔN VÀ TẢI DANH SÁCH SÂN TOÀN VẸN
     */
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        
        // CHẶN ĐỨNG BỘ NHỚ ĐỆM CACHE TRÌNH DUYỆT (Khắc phục lỗi trơ dữ liệu cũ)
        response.setHeader("Cache-Control", "no-cache, no-store, must-revalidate"); // HTTP 1.1
        response.setHeader("Pragma", "no-cache"); // HTTP 1.0
        response.setDateHeader("Expires", 0); // Proxies

        // Khóa phông chữ Tiếng Việt đồng bộ hệ thống
        request.setCharacterEncoding("UTF-8");
        response.setContentType("text/html;charset=UTF-8");

        try {
            // Đón nhận tham số categoryId gửi từ Bộ Lọc trên index.jsp về
            String categoryIdParam = request.getParameter("categoryId");
            int categoryId = 0; // Mặc định là 0 (Hiển thị tất cả các môn)
            
            if (categoryIdParam != null && !categoryIdParam.trim().isEmpty()) {
                categoryId = Integer.parseInt(categoryIdParam.trim());
            }

            List<Field> availableFields;
            
            // ⚡ THAY ĐỔI LOGIC: Gọi hàm lấy toàn vẹn dữ liệu (Bao gồm cả trạng thái MAINTENANCE)
            if (categoryId == 0) {
                // Nếu chọn "Tất cả các môn" hoặc tải trang lần đầu -> Lấy toàn bộ sân hệ thống
                availableFields = fieldDAO.findAll();
            } else {
                // Nếu chọn bộ môn cụ thể -> Gọi hàm lọc toàn vẹn theo CategoryId vừa viết ở Bước 1
                availableFields = fieldDAO.findAllByCategoryId(categoryId);
            }
            
            // Đẩy danh sách sạch sang luồng Request Attribute để index.jsp bóc tách render ra Grid
            request.setAttribute("availableFields", availableFields);
            
            // Chuyển tiếp vùng dữ liệu sang giao diện trang chủ đặt sân
            request.getRequestDispatcher("index.jsp").forward(request, response);
            
        } catch (Exception e) {
            e.printStackTrace();
            response.sendRedirect(request.getContextPath() + "/login.jsp?error=SystemError");
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        doGet(request, response);
    }
}