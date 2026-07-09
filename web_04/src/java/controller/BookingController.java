package controller;

import model.User;
import model.Booking;
import model.Field;
import model.TimeSlot; // Bổ sung import thực thể Khung giờ
import dao.BookingDAO;
import dao.UserDAO;
import dao.FieldDAO;
import dao.SlotDAO; // Bổ sung import SlotDAO để bóc tách 8 ca thi đấu
import java.io.IOException;
import java.util.List;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

/**
 * BỘ ĐIỀU HƯỚNG ĐẶT SÂN VÀ LỊCH SỬ ĐƠN CA (BOOKING CONTROLLER)
 * Tiêu chuẩn: Phân quyền truy cập, Chống Cache Đóng Băng, Tích Hợp Hạng Thành Viên Loyalty Tier
 * Tuân thủ cấu trúc phân tầng nghiệp vụ GEM: J2EE Booking Field Master
 * Tích hợp chốt chặn bảo mật kiểm tra trạng thái MAINTENANCE và đồng bộ hóa đa ca động (8 ca)
 */
@WebServlet(name = "BookingController", urlPatterns = {"/booking"})
public class BookingController extends HttpServlet {

    private final BookingDAO bookingDAO = new BookingDAO();
    private final UserDAO userDAO = new UserDAO();       
    private final FieldDAO fieldDAO = new FieldDAO();   
    private final SlotDAO slotDAO = new SlotDAO(); // 🟩 BỔ SUNG: Khởi tạo SlotDAO tập trung hệ thống

    /**
     * TIẾP NHẬN YÊU CẦU TẢI LỊCH SỬ VÀ HIỂN THỊ TRANG ĐẶT LỊCH CA ĐẤU
     */
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        
        // CHẶN ĐỨNG BỘ NHỚ ĐỆM CACHE TRÌNH DUYỆT ĐỂ ĐỒNG BỘ DỮ LIỆU ĐỐI CHIẾU THỜI GIAN THỰC
        response.setHeader("Cache-Control", "no-cache, no-store, must-revalidate"); // HTTP 1.1
        response.setHeader("Pragma", "no-cache"); // HTTP 1.0
        response.setDateHeader("Expires", 0); // Proxies

        request.setCharacterEncoding("UTF-8");
        response.setContentType("text/html;charset=UTF-8");
        
        HttpSession session = request.getSession();
        User sessionUser = (User) session.getAttribute("currentUser");
        
        // Kiểm tra phân quyền truy cập hệ thống
        if (sessionUser == null) {
            response.sendRedirect(request.getContextPath() + "/login.jsp?error=PlsLogin");
            return;
        }

        String action = request.getParameter("action");
        if (action == null) action = "list";

        try {
            switch (action) {
                case "list":
                    // Đồng bộ và làm mới thông tin điểm thưởng của khách hàng từ DB lên Session
                    User u = userDAO.findById(sessionUser.getUserId());
                    if (u != null) {
                        session.setAttribute("currentUser", u);
                    }
                    
                    // Nạp danh sách lịch sử đơn ca tương ứng với tài khoản khách hàng
                    List<Booking> bookingList = bookingDAO.findByUserId(sessionUser.getUserId());
                    request.setAttribute("bookingList", bookingList);
                    
                    // Kéo danh sách sân thật từ Database đẩy lên View
                    List<Field> fieldList = fieldDAO.findAll();
                    request.setAttribute("fieldList", fieldList);
                    
                    // 🟩 SỬA LỖI ĐỒNG BỘ GIỜ ĐÁ: Bốc tách động toàn vẹn 8 ca ngày đêm đẩy sang form đặt lịch
                    List<TimeSlot> slotList = slotDAO.findAll();
                    request.setAttribute("slotList", slotList);
                    
                    // Chuyển tiếp vùng dữ liệu sang giao diện trang đặt sân
                    request.getRequestDispatcher("/booking.jsp").forward(request, response);
                    break;
                default:
                    response.sendRedirect(request.getContextPath() + "/booking?action=list");
            }
        } catch (Exception e) {
            e.printStackTrace();
            response.sendRedirect(request.getContextPath() + "/booking?action=list&msg=system_error");
        }
    }

    /**
     * TIẾP NHẬN XỬ LÝ CÁC TÁC VỤ THAY ĐỔI DỮ LIỆU ĐƠN ĐẶT LỊCH (CREATE - UPDATE - CANCEL)
     */
    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.setCharacterEncoding("UTF-8");
        response.setContentType("text/html;charset=UTF-8");

        HttpSession session = request.getSession();
        User sessionUser = (User) session.getAttribute("currentUser");
        
        if (sessionUser == null) {
            response.sendRedirect(request.getContextPath() + "/login.jsp?error=PlsLogin");
            return;
        }

        String action = request.getParameter("action");
        
        try {
            if ("create".equals(action)) {
                handleCreateBooking(request, response, sessionUser);
            } else if ("update".equals(action)) {
                handleUpdateBooking(request, response);
            } else if ("cancel".equals(action)) {
                handleCancelBooking(request, response);
            } else {
                response.sendRedirect(request.getContextPath() + "/booking?action=list");
            }
        } catch (Exception e) {
            e.printStackTrace();
            response.sendRedirect(request.getContextPath() + "/booking?action=list&msg=system_error");
        }
    }

    // --- CÁC PHƯƠNG THỨC XỬ LÝ NGHIỆP VỤ PHÂN TẦNG ---

    /**
     * XỬ LÝ THÊM MỚI ĐƠN CA ĐẶT SÂN VÀ TÍCH HỢP ĐỒNG BỘ ƯU ĐÃI THEO CỘST MỐC HẠNG THÀNH VIÊN
     */
    private void handleCreateBooking(HttpServletRequest request, HttpServletResponse response, User user) 
            throws IOException, ServletException {
        try {
            String fieldIdParam = request.getParameter("fieldId");
            String slotIdParam = request.getParameter("slotId");
            String dateParam = request.getParameter("bookingDate");
            String priceParam = request.getParameter("price");
            
            String paymentMethod = request.getParameter("paymentMethod"); 
            String isCheckoutConfirm = request.getParameter("isCheckoutConfirm"); 

            // 1. SERVER-SIDE VALIDATION
            if (fieldIdParam == null || fieldIdParam.trim().isEmpty() ||
                slotIdParam == null || slotIdParam.trim().isEmpty() ||
                dateParam == null || dateParam.trim().isEmpty() ||
                priceParam == null || priceParam.trim().isEmpty()) {
                
                response.sendRedirect(request.getContextPath() + "/booking?action=list&msg=system_error");
                return;
            }

            int fieldId = Integer.parseInt(fieldIdParam);
            int slotId = Integer.parseInt(slotIdParam);
            java.sql.Date bookingDate = java.sql.Date.valueOf(dateParam);

            // CHỐT CHẶN BẢO MẬT: Quét trạng thái đóng bảo trì từ Server-side
            Field targetField = fieldDAO.getFieldById(fieldId);
            if (targetField != null && "MAINTENANCE".equalsIgnoreCase(targetField.getStatus())) {
                response.sendRedirect(request.getContextPath() + "/booking?action=list&msg=slot_taken");
                return;
            }

            // Lấy giá trị tiền gửi lên, làm sạch chuỗi
            String cleanPrice = priceParam.replaceAll("[^0-9.]", "");
            double submittedPrice = Double.parseDouble(cleanPrice);

            // Chống phá hoại luồng giá trị tiền tệ
            if (submittedPrice <= 0) {
                response.sendRedirect(request.getContextPath() + "/booking?action=list&msg=system_error");
                return;
            }

            // 2. LUỒNG ĐIỀU PHỐI ĐẾN TRANG CHECKOUT XÁC NHẬN HÓA ĐƠN
            if (!"true".equals(isCheckoutConfirm) && (paymentMethod == null || paymentMethod.trim().isEmpty())) {
                request.setAttribute("fId", fieldIdParam);
                request.setAttribute("sId", slotIdParam);
                request.setAttribute("bDate", dateParam);
                request.setAttribute("total", priceParam); 
                
                request.getRequestDispatcher("/payment.jsp").forward(request, response);
                return;
            }

            if (paymentMethod == null || paymentMethod.trim().isEmpty()) {
                paymentMethod = "CASH";
            }

            // Kiểm tra lịch trùng thời gian thực trước khi chốt đơn ca
            if (!bookingDAO.isSlotAvailable(fieldId, bookingDate, slotId)) {
                response.sendRedirect(request.getContextPath() + "/booking?action=list&msg=slot_taken");
                return;
            }

            // Khởi tạo thực thể Booking hoàn chỉnh
            Booking newBooking = new Booking();
            newBooking.setUserId(user.getUserId());
            newBooking.setFieldId(fieldId);
            newBooking.setSlotId(slotId);
            newBooking.setBookingDate(bookingDate);
            newBooking.setTotalPrice(submittedPrice);
            
            // Tích lũy thêm điểm thưởng mới dựa trên hóa đơn thực tế
            int pointsEarned = (int) (submittedPrice / 10000);
            newBooking.setPointsEarned(pointsEarned);

            // 3. ĐỒNG BỘ TRANSACTION
            if (bookingDAO.insertBookingWithPaymentAndPoints(newBooking, paymentMethod)) {
                int points = user.getRewardPoints();
                user.setRewardPoints(points + pointsEarned);
                request.getSession().setAttribute("currentUser", user);
                
                response.sendRedirect(request.getContextPath() + "/booking?action=list&msg=success");
            } else {
                response.sendRedirect(request.getContextPath() + "/booking?action=list&msg=system_error");
            }
        } catch (IllegalArgumentException e) {
            e.printStackTrace();
            response.sendRedirect(request.getContextPath() + "/booking?action=list&msg=system_error");
        }
    }

    /**
     * XỬ LÝ THAY ĐỔI LỊCH KHUNG GIỜ CA ĐẤU MỚI
     */
    private void handleUpdateBooking(HttpServletRequest request, HttpServletResponse response) 
            throws IOException {
        try {
            int bookingId = Integer.parseInt(request.getParameter("bookingId"));
            int newSlotId = Integer.parseInt(request.getParameter("newSlotId"));
            java.sql.Date newDate = java.sql.Date.valueOf(request.getParameter("newBookingDate"));

            if (bookingDAO.updateBookingSchedule(bookingId, newDate, newSlotId)) {
                response.sendRedirect(request.getContextPath() + "/booking?action=list&msg=update_success");
            } else {
                response.sendRedirect(request.getContextPath() + "/booking?action=list&msg=system_error");
            }
        } catch (Exception e) {
            e.printStackTrace();
            response.sendRedirect(request.getContextPath() + "/booking?action=list&msg=system_error");
        }
    }

    /**
     * XỬ LÝ HỦY ĐƠN ĐẶT SÂN AN TOÀN
     */
    private void handleCancelBooking(HttpServletRequest request, HttpServletResponse response) 
            throws IOException {
        try {
            int bookingId = Integer.parseInt(request.getParameter("bookingId"));
            
            if (bookingDAO.updateBookingStatus(bookingId, "CANCELLED")) {
                response.sendRedirect(request.getContextPath() + "/booking?action=list&msg=cancel_success");
            } else {
                response.sendRedirect(request.getContextPath() + "/booking?action=list&msg=system_error");
            }
        } catch (Exception e) {
            e.printStackTrace();
            response.sendRedirect(request.getContextPath() + "/booking?action=list&msg=system_error");
        }
    }
}