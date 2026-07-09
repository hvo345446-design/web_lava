package dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import model.Field;
import utils.DBConnection;

/**
 * LỚP TRUY XUẤT DỮ LIỆU SÂN THỂ THAO (FIELD DATA ACCESS OBJECT)
 * Tiêu chuẩn: Kiến trúc J2EE thuần, Chống SQL Injection, Hỗ trợ phân hệ Khách & Quản trị
 * Tuân thủ cấu trúc phân tầng nghiệp vụ J2EE Booking Field Master
 */
public class FieldDAO {

    /**
     * TRUY VẤN SÂN ĐẤU THEO ID KHÓA CHÍNH
     * Khớp nối luồng xử lý chốt chặn bảo mật Server-side của BookingController
     */
    public Field getFieldById(int fieldId) {
        String sql = "SELECT f.*, c.category_name FROM fields f "
                   + "INNER JOIN categories c ON f.category_id = c.category_id "
                   + "WHERE f.field_id = ?";
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = DBConnection.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setInt(1, fieldId);
            rs = ps.executeQuery();
            if (rs.next()) {
                Field f = new Field();
                f.setFieldId(rs.getInt("field_id"));
                f.setCategoryId(rs.getInt("category_id"));
                f.setFieldName(rs.getString("field_name"));
                f.setPricePerSlot(rs.getDouble("price_per_slot"));
                f.setStatus(rs.getString("status"));
                f.setDescription(rs.getString("description"));
                f.setCategoryName(rs.getString("category_name"));
                return f;
            }
        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            closeResources(conn, ps, rs);
        }
        return null;
    }

    /**
     * LẤY DANH SÁCH ID SÂN ĐẤU THEO TRẠNG THÁI HỆ THỐNG
     * Phục vụ trực tiếp phân hệ AJAX thời gian thực quét trạng thái 'MAINTENANCE'
     */
    public List<Integer> getFieldIdsByStatus(String status) {
        List<Integer> list = new ArrayList<>();
        String sql = "SELECT field_id FROM fields WHERE status = ?";
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = DBConnection.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setString(1, status);
            rs = ps.executeQuery();
            while (rs.next()) {
                list.add(rs.getInt("field_id"));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            closeResources(conn, ps, rs);
        }
        return list;
    }

    /**
     * CẬP NHẬT TRẠNG THÁI VẬN HÀNH NHANH (PHÂN HỆ ADMIN)
     */
    public boolean updateStatus(int fieldId, String status) {
        String sql = "UPDATE fields SET status = ? WHERE field_id = ?";
        Connection conn = null;
        PreparedStatement ps = null;
        try {
            conn = DBConnection.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setString(1, status);
            ps.setInt(2, fieldId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            closeResources(conn, ps, null);
        }
        return false;
    }

    /**
     * PHÂN HỆ KHÁCH HÀNG: Lấy toàn bộ danh sách sân đang sẵn sàng hoạt động
     */
    public List<Field> findAllAvailable() {
        List<Field> list = new ArrayList<>();
        String sql = "SELECT f.*, c.category_name FROM fields f "
                   + "INNER JOIN categories c ON f.category_id = c.category_id "
                   + "WHERE f.status = 'AVAILABLE' ORDER BY f.field_id DESC";
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        
        try {
            conn = DBConnection.getConnection();
            ps = conn.prepareStatement(sql);
            rs = ps.executeQuery();
            while (rs.next()) {
                Field f = new Field();
                f.setFieldId(rs.getInt("field_id"));
                f.setCategoryId(rs.getInt("category_id"));
                f.setFieldName(rs.getString("field_name"));
                f.setPricePerSlot(rs.getDouble("price_per_slot"));
                f.setStatus(rs.getString("status"));
                f.setDescription(rs.getString("description"));
                f.setCategoryName(rs.getString("category_name")); 
                list.add(f);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            closeResources(conn, ps, rs);
        }
        return list;
    }

    /**
     * Lọc danh sách sân khả dụng theo danh mục bộ môn (categoryId)
     */
    public List<Field> findAvailableByCategoryId(int categoryId) {
        List<Field> list = new ArrayList<>();
        String sql = "SELECT f.*, c.category_name FROM fields f "
                   + "INNER JOIN categories c ON f.category_id = c.category_id "
                   + "WHERE f.status = 'AVAILABLE' AND f.category_id = ? "
                   + "ORDER BY f.field_id DESC";
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        
        try {
            conn = DBConnection.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setInt(1, categoryId); 
            rs = ps.executeQuery();
            while (rs.next()) {
                Field f = new Field();
                f.setFieldId(rs.getInt("field_id"));
                f.setCategoryId(rs.getInt("category_id"));
                f.setFieldName(rs.getString("field_name"));
                f.setPricePerSlot(rs.getDouble("price_per_slot"));
                f.setStatus(rs.getString("status"));
                f.setDescription(rs.getString("description"));
                f.setCategoryName(rs.getString("category_name")); 
                list.add(f);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            closeResources(conn, ps, rs);
        }
        return list;
    }

    /**
     * 🟩 BỔ SUNG: LẤY TẤT CẢ CÁC SÂN THEO CATEGORY ID (BAO GỒM CẢ SÂN BẢO TRÌ)
     * Giải quyết triệt để lỗi không tìm thấy hàm tại HomeController
     */
    public List<Field> findAllByCategoryId(int categoryId) {
        List<Field> list = new ArrayList<>();
        String sql = "SELECT f.*, c.category_name FROM fields f "
                   + "INNER JOIN categories c ON f.category_id = c.category_id "
                   + "WHERE f.category_id = ? "
                   + "ORDER BY f.field_id DESC";
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        
        try {
            conn = DBConnection.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setInt(1, categoryId);
            rs = ps.executeQuery();
            while (rs.next()) {
                Field f = new Field();
                f.setFieldId(rs.getInt("field_id"));
                f.setCategoryId(rs.getInt("category_id"));
                f.setFieldName(rs.getString("field_name"));
                f.setPricePerSlot(rs.getDouble("price_per_slot"));
                f.setStatus(rs.getString("status"));
                f.setDescription(rs.getString("description"));
                f.setCategoryName(rs.getString("category_name"));
                list.add(f);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            closeResources(conn, ps, rs);
        }
        return list;
    }

    /**
     * PHÂN HỆ ADMIN VÀ ĐẶT LỊCH ĐA TẦNG: Lấy TẤT CẢ các sân đấu phục vụ quản lý chuyên sâu
     */
    public List<Field> findAll() {
        List<Field> list = new ArrayList<>();
        String sql = "SELECT f.*, c.category_name FROM fields f "
                   + "INNER JOIN categories c ON f.category_id = c.category_id "
                   + "ORDER BY f.field_id DESC";
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        
        try {
            conn = DBConnection.getConnection();
            ps = conn.prepareStatement(sql);
            rs = ps.executeQuery();
            while (rs.next()) {
                Field f = new Field();
                f.setFieldId(rs.getInt("field_id"));
                f.setCategoryId(rs.getInt("category_id"));
                f.setFieldName(rs.getString("field_name"));
                f.setPricePerSlot(rs.getDouble("price_per_slot"));
                f.setStatus(rs.getString("status"));
                f.setDescription(rs.getString("description"));
                f.setCategoryName(rs.getString("category_name"));
                list.add(f);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            closeResources(conn, ps, rs);
        }
        return list;
    }

    /**
     * PHÂN HỆ ADMIN: Thêm mới một sân thể thao vào hệ thống CSDL
     */
    public boolean insert(Field field) {
        String sql = "INSERT INTO fields (category_id, field_name, price_per_slot, status, description) VALUES (?, ?, ?, ?, ?)";
        Connection conn = null;
        PreparedStatement ps = null;
        
        try {
            conn = DBConnection.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setInt(1, field.getCategoryId());
            ps.setString(2, field.getFieldName());
            ps.setDouble(3, field.getPricePerSlot());
            ps.setString(4, field.getStatus());
            ps.setString(5, field.getDescription());
            
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            closeResources(conn, ps, null);
        }
        return false;
    }

    /**
     * PHÂN HỆ ADMIN: Xóa cứng dữ liệu sân đấu khỏi hệ thống bẫy lỗi ràng buộc toàn vẹn
     */
    public boolean delete(int fieldId) throws SQLException {
        String sql = "DELETE FROM fields WHERE field_id = ?";
        Connection conn = null;
        PreparedStatement ps = null;
        try {
            conn = DBConnection.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setInt(1, fieldId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw e; 
        } finally {
            closeResources(conn, ps, null);
        }
    }

    /**
     * HÀM ĐÓNG TÀI NGUYÊN TẬP TRUNG TOÀN CỤC CHỐNG RÒ RỈ KẾT NỐI
     */
    private void closeResources(Connection conn, PreparedStatement ps, ResultSet rs) {
        try { if (rs != null) rs.close(); } catch (SQLException e) { e.printStackTrace(); }
        try { if (ps != null) ps.close(); } catch (SQLException e) { e.printStackTrace(); }
        try { if (conn != null) conn.close(); } catch (SQLException e) { e.printStackTrace(); }
    }
}