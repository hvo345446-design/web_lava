package dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException; // Đã bổ sung import thành công - Hết lỗi gạch đỏ!
import java.util.ArrayList;
import java.util.List;
import model.Category;
import utils.DBConnection;

/**
 * LỚP TRUY XUẤT DỮ LIỆU DANH MỤC BỘ MÔN (CATEGORY DATA ACCESS OBJECT)
 * Tiêu chuẩn: Kiến trúc JDBC Try-with-resources tối ưu hiệu năng và an toàn Connection Pool
 */
public class CategoryDAO {

    /**
     * LẤY TOÀN BỘ DANH SÁCH BỘ MÔN THỂ THAO TRONG CƠ SỞ DỮ LIỆU
     * Phục vụ cho thanh Menu lọc (Cầu Lông, Pickleball, Bóng Đá) tại trang chủ
     */
    public List<Category> findAll() {
        List<Category> list = new ArrayList<>();
        String sql = "SELECT * FROM categories ORDER BY category_id ASC";
        
        // Cơ chế Try-with-resources tự động đóng Connection, PreparedStatement và ResultSet an toàn
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            
            while (rs.next()) {
                Category c = new Category();
                c.setCategoryId(rs.getInt("category_id"));
                c.setCategoryName(rs.getString("category_name"));
                c.setDescription(rs.getString("description"));
                list.add(c);
            }
        } catch (SQLException e) { 
            e.printStackTrace();
        }
        return list;
    }
}