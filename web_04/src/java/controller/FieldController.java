package controller;

import dao.FieldDAO;
import dao.CategoryDAO; 
import java.io.IOException;
import java.util.List;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import model.Field;
import model.Category; 
import model.User;

/**
 * BỘ ĐIỀU HƯỚNG QUẢN LÝ SÂN ĐẤU (FIELD MANAGEMENT CONTROLLER)
 * Tiêu chuẩn: Kiểm soát RBAC, Server-side Validation, Xử lý ràng buộc an toàn dữ liệu, Hệ thống Logging hành vi
 * Tuân thủ cấu trúc phân tầng nghiệp vụ J2EE Booking Field Master
 */
@WebServlet(name = "FieldController", urlPatterns = {"/admin/fields"})
public class FieldController extends HttpServlet {

    private final FieldDAO fieldDAO = new FieldDAO();
    private final CategoryDAO categoryDAO = new CategoryDAO(); 

    /**
     * TẢI VÀ HIỂN THỊ DANH SÁCH SÂN ĐẤU TOÀN HỆ THỐNG
     */
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        
        // Chặn đứng bộ nhớ đệm cache trình duyệt (Ép hệ thống nạp trạng thái bảo trì/hoạt động mới nhất)
        response.setHeader("Cache-Control", "no-cache, no-store, must-revalidate");
        response.setHeader("Pragma", "no-cache");
        response.setDateHeader("Expires", 0);

        request.setCharacterEncoding("UTF-8");
        response.setContentType("text/html;charset=UTF-8");

        HttpSession session = request.getSession();
        User currentUser = (User) session.getAttribute("currentUser");

        // 🛡️ BẢO MẬT TẦNG PHÂN QUYỀN (RBAC): Chặn đứng người dùng phổ thông truy cập trái phép
        if (currentUser == null || currentUser.getRoleId() != 1) {
            response.sendRedirect(request.getContextPath() + "/login.jsp?error=PlsLogin");
            return;
        }

        try {
            // Đọc danh sách tất cả sân đấu đổ ra bảng dữ liệu (Bao gồm cả sân đang bảo trì)
            List<Field> fieldList = fieldDAO.findAll();
            request.setAttribute("adminFieldList", fieldList);
            
            // Nạp danh sách phân hệ bộ môn để hiển thị động lên Modal thêm sân
            List<Category> categoryList = categoryDAO.findAll(); 
            request.setAttribute("categoryList", categoryList);
            
            // Sử dụng đường dẫn tuyệt đối bắt đầu bằng dấu "/" để nạp giao diện View sạch
            request.getRequestDispatcher("/admin/field.jsp").forward(request, response);
            
        } catch (Exception e) {
            e.printStackTrace();
            response.sendRedirect(request.getContextPath() + "/admin?error=SystemFieldError");
        }
    }

    /**
     * TIẾP NHẬN CÁC THAO TÁC CRUD VÀ THAY ĐỔI TRẠNG THÁI VẬN HÀNH (THÊM / XÓA / ĐỔI TRẠNG THÁI BẢO TRÌ)
     */
    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        
        request.setCharacterEncoding("UTF-8");
        response.setContentType("text/html;charset=UTF-8");

        HttpSession session = request.getSession();
        User currentUser = (User) session.getAttribute("currentUser");

        // Kiểm tra phân quyền Admin khắt khe chống tấn công leo thang đặc quyền
        if (currentUser == null || currentUser.getRoleId() != 1) {
            response.sendRedirect(request.getContextPath() + "/login.jsp?error=PlsLogin");
            return;
        }

        String action = request.getParameter("action");
        
        if ("add".equals(action)) {
            try {
                // Tiếp nhận dữ liệu từ các thẻ input của Modal Bootstrap
                String fieldName = request.getParameter("fieldName");
                int categoryId = Integer.parseInt(request.getParameter("categoryId"));
                double pricePerSlot = Double.parseDouble(request.getParameter("pricePerSlot"));
                String status = request.getParameter("status");
                String description = request.getParameter("description");

                // SERVER-SIDE VALIDATION: Kiểm tra tính toàn vẹn dữ liệu cơ bản
                if (fieldName == null || fieldName.trim().isEmpty() || pricePerSlot <= 0) {
                    response.sendRedirect(request.getContextPath() + "/admin/fields?error=InvalidInput");
                    return;
                }

                // Khởi tạo đối tượng Model để đóng gói dữ liệu
                Field newField = new Field();
                newField.setFieldName(fieldName);
                newField.setCategoryId(categoryId);
                newField.setPricePerSlot(pricePerSlot);
                newField.setStatus(status);
                newField.setDescription(description);

                // Gọi lớp DAO thực thi câu lệnh INSERT INTO dữ liệu vào MySQL
                if (fieldDAO.insert(newField)) {
                    // 📝 SYSTEM LOGGING: Ghi nhận hành vi khai báo sân mới của Admin
                    System.out.println("[INFO LOG] Admin ID " + currentUser.getUserId() + " đã thêm mới sân đấu thành công: " + fieldName);
                    response.sendRedirect(request.getContextPath() + "/admin/fields?msg=add_success");
                } else {
                    response.sendRedirect(request.getContextPath() + "/admin/fields?error=add_failed");
                }
                
            } catch (NumberFormatException e) {
                e.printStackTrace();
                response.sendRedirect(request.getContextPath() + "/admin/fields?error=InvalidNumber");
            }
        } 
        // 🟩 ĐỒNG BỘ MASTER: TIẾP NHẬN VÀ XỬ LÝ ĐỔI TRẠNG THÁI VẬN HÀNH SÂN ĐẤU (HOẠT ĐỘNG <-> BẢO TRÌ)
        else if ("updateStatus".equals(action)) {
            try {
                int fieldId = Integer.parseInt(request.getParameter("fieldId"));
                String status = request.getParameter("status");

                if (fieldDAO.updateStatus(fieldId, status)) {
                    // 📝 SYSTEM LOGGING: Ghi nhận hành vi thay đổi trạng thái vận hành của Admin
                    System.out.println("[INFO LOG] Admin ID " + currentUser.getUserId() + " đã cập nhật trạng thái Sân ID #" + fieldId + " sang: " + status);
                    response.sendRedirect(request.getContextPath() + "/admin/fields?msg=update_success");
                } else {
                    response.sendRedirect(request.getContextPath() + "/admin/fields?error=update_failed");
                }
            } catch (Exception e) {
                e.printStackTrace();
                response.sendRedirect(request.getContextPath() + "/admin/fields?error=system_error");
            }
        }
        // TIẾP NHẬN VÀ XỬ LÝ YÊU CẦU XÓA SÂN ĐẤU
        else if ("delete".equals(action)) {
            try {
                int fieldId = Integer.parseInt(request.getParameter("fieldId"));
                
                if (fieldDAO.delete(fieldId)) {
                    // 📝 SYSTEM LOGGING: Ghi nhận hành vi xóa tài nguyên hệ thống
                    System.out.println("[WARN LOG] Admin ID " + currentUser.getUserId() + " đã xóa sân đấu mang mã số ID #" + fieldId);
                    response.sendRedirect(request.getContextPath() + "/admin/fields?msg=delete_success");
                } else {
                    response.sendRedirect(request.getContextPath() + "/admin/fields?error=delete_failed");
                }
            } catch (Exception e) {
                e.printStackTrace();
                // Bẫy lỗi ràng buộc toàn vẹn dữ liệu khi sân đấu đang có đơn đặt ca hoạt động trong MySQL (Mã lỗi 1451)
                response.sendRedirect(request.getContextPath() + "/admin/fields?error=foreign_key_constraint");
            }
        } else {
            response.sendRedirect(request.getContextPath() + "/admin/fields");
        }
    }
}