package controller;

import dao.BookingDAO;
import dao.FieldDAO;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.List;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * API ENDPOINT XỬ LÝ KIỂM TRA TRÙNG LỊCH ĐẶT SÂN VÀ QUÉT TRẠNG THÁI BẢO TRÌ THỜI GIAN THỰC
 * Tiêu chuẩn: Phản hồi thuần Object JSON, chống đổ vỡ dữ liệu khi dính lỗi định dạng Date
 */
@WebServlet(name = "CheckFieldServlet", urlPatterns = {"/api/check-fields"})
public class CheckFieldServlet extends HttpServlet {

    private final BookingDAO bookingDAO = new BookingDAO();
    private final FieldDAO fieldDAO = new FieldDAO(); 

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        
        // Đảm bảo thiết lập Content-Type là JSON sạch và mã hóa UTF-8 chống lỗi font nhãn
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        PrintWriter out = response.getWriter();
        
        String dateParam = request.getParameter("date");
        String slotParam = request.getParameter("slotId");
        
        List<Integer> bookedIds = new ArrayList<>();
        List<Integer> maintenanceIds = new ArrayList<>();

        // 🟩 GIẢI PHÁP AN TOÀN: Cô lập các khối lệnh để tránh lỗi dây chuyền
        if (dateParam != null && !dateParam.trim().isEmpty() && slotParam != null && !slotParam.trim().isEmpty()) {
            String cleanDate = dateParam.trim();
            
            // Khối 1: Bẫy lỗi và lấy danh sách ca trùng lịch
            try {
                int slotId = Integer.parseInt(slotParam.trim());
                // Chuyển sang gọi phương thức nhận String Date để tối ưu hóa so khớp câu lệnh SQL
                bookedIds = bookingDAO.getBookedFieldIdsByDateAndSlot(cleanDate, slotId);
            } catch (Exception e) {
                System.err.println("[SERVER API] Lỗi truy vấn danh sách đơn ca bận: " + e.getMessage());
            }
        }

        // Khối 2: Bẫy lỗi độc lập lấy danh sách sân đang đóng bảo trì
        try {
            maintenanceIds = fieldDAO.getFieldIdsByStatus("MAINTENANCE");
        } catch (Exception e) {
            System.err.println("[SERVER API] Lỗi truy vấn danh sách sân bảo trì: " + e.getMessage());
        }

        // --- XÂY DỰNG CHUỖI JSON OBJECT ĐỒNG BỘ TUYỆT ĐỐI ---
        StringBuilder json = new StringBuilder();
        json.append("{");
        
        // Ghi mảng bookedFieldIds
        json.append("\"bookedFieldIds\": [");
        if (bookedIds != null) {
            for (int i = 0; i < bookedIds.size(); i++) {
                json.append(bookedIds.get(i));
                if (i < bookedIds.size() - 1) {
                    json.append(",");
                }
            }
        }
        json.append("],");

        // Ghi mảng maintenanceFieldIds
        json.append("\"maintenanceFieldIds\": [");
        if (maintenanceIds != null) {
            for (int i = 0; i < maintenanceIds.size(); i++) {
                json.append(maintenanceIds.get(i));
                if (i < maintenanceIds.size() - 1) {
                    json.append(",");
                }
            }
        }
        json.append("]");
        
        json.append("}");
        
        // Đẩy luồng JSON thô về client
        out.print(json.toString());
        out.flush();
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        doGet(request, response);
    }
}