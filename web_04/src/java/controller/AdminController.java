package controller;

import dao.BookingDAO;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import model.Booking;

/**
 * BỘ ĐIỀU HƯỚNG QUẢN TRỊ TRUNG TÂM (ADMIN CENTRAL CONTROLLER)
 * Tiêu chuẩn bảo mật: Role-Based Access Control (RBAC) qua Filter, Server-side Data Binding
 * Tuân thủ cấu trúc phân tầng nghiệp vụ J2EE Booking Field Master
 */
@WebServlet(name = "AdminController", urlPatterns = {"/admin"})
public class AdminController extends HttpServlet {

    private final BookingDAO bookingDAO = new BookingDAO();

    /**
     * HIỂN THỊ MÀN HÌNH DASHBOARD BIỂU ĐỒ VÀ TRA CỨU DANH SÁCH ĐƠN ĐỘNG
     */
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        
        // Chặn đứng bộ nhớ đệm cache trình duyệt để ép trình duyệt tải số liệu doanh thu mới nhất
        response.setHeader("Cache-Control", "no-cache, no-store, must-revalidate");
        response.setHeader("Pragma", "no-cache");
        response.setDateHeader("Expires", 0);

        request.setCharacterEncoding("UTF-8");
        response.setContentType("text/html;charset=UTF-8");

        try {
            // 1. Đọc dữ liệu số liệu thống kê tổng quan từ tầng dữ liệu DAO (Hiển thị lên các thẻ Card)
            int totalBookings = bookingDAO.countTotalActiveBookings();
            double totalRevenue = bookingDAO.calculateTotalRevenue();

            // 2. Thu thập dữ liệu phân tích kinh doanh (BI) chuyên sâu từ MySQL Workbench
            Map<String, Double> chartData = bookingDAO.getRevenueLast7Days(); // Phục vụ Chart.js
            List<Map<String, Object>> topFields = bookingDAO.getTopFields();   // Top 5 sân đấu
            List<Map<String, Object>> topCustomers = bookingDAO.getTopCustomers(); // Top 5 khách VIP

            // 3. Tải toàn bộ danh sách đơn đặt sân chi tiết phục vụ bảng dữ liệu kiểm soát nhanh tại Dashboard
            List<Booking> bookingList = bookingDAO.findAllBookings();

            // 4. Đẩy đồng bộ tất cả số liệu, biểu đồ và danh sách xếp hạng sang trang quản trị View (JSP)
            request.setAttribute("totalBookings", totalBookings);
            request.setAttribute("totalRevenue", totalRevenue);
            request.setAttribute("adminBookingList", bookingList); 
            
            // TIÊM DỮ LIỆU ĐỘNG: Đảm bảo trang dashboard.jsp không dính lỗi NullPointerException khi render đồ thị
            request.setAttribute("chartData", chartData);
            request.setAttribute("topFieldsList", topFields);
            request.setAttribute("topCustomersList", topCustomers);

            // Sử dụng đường dẫn tuyệt đối bắt đầu bằng dấu "/" đẩy về đúng thư mục admin/ (image_eb9d80.png)
            request.getRequestDispatcher("/admin/dashboard.jsp").forward(request, response);
            return;
            
        } catch (Exception e) {
            e.printStackTrace();
            response.sendRedirect(request.getContextPath() + "/login.jsp?error=SystemServerError");
        }
    }

    /**
     * TIẾP NHẬN YÊU CẦU THAY ĐỔI TRẠNG THÁI ĐƠN CA TỪ FORM TRÊN DASHBOARD
     */
    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        
        request.setCharacterEncoding("UTF-8");
        response.setContentType("text/html;charset=UTF-8");

        String action = request.getParameter("action");
        
        if ("updateStatus".equals(action)) {
            try {
                int bookingId = Integer.parseInt(request.getParameter("bookingId"));
                String status = request.getParameter("status");

                // Thực thi cập nhật dữ liệu an toàn qua ACID Database Transaction tại BookingDAO
                if (bookingDAO.updateBookingStatus(bookingId, status)) {
                    // 🟩 SỬA ĐIỂM ĐIỀU PHỐI QUYẾT ĐỊNH: Chuyển hướng về đúng phân hệ quản lý ca đấu số ít /admin/booking
                    // Giúp giữ chân chủ sân lại giao diện danh sách vừa thao tác thay vì đẩy văng về Dashboard chính
                    response.sendRedirect(request.getContextPath() + "/admin/booking?msg=update_success");
                } else {
                    response.sendRedirect(request.getContextPath() + "/admin/booking?error=update_failed");
                }
            } catch (NumberFormatException e) {
                e.printStackTrace();
                response.sendRedirect(request.getContextPath() + "/admin/booking?error=invalid_id");
            }
        } else {
            response.sendRedirect(request.getContextPath() + "/admin/booking");
        }
    }
}