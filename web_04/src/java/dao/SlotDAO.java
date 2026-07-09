package dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import model.TimeSlot; // Khóa chặt lỗi "cannot find symbol" bằng cách import thực thể model
import utils.DBConnection;

/**
 * LỚP TRUY XUẤT DỮ LIỆU KHUNG GIỜ CỐ ĐỊNH (SLOT DATA ACCESS OBJECT)
 * Tiêu chuẩn: Kiến trúc JDBC Try-with-resources tự động đóng kết nối, chống rò rỉ RAM
 */
public class SlotDAO {

    /**
     * TRUY VẤN TOÀN BỘ 8 KHUNG GIỜ HOẠT ĐỘNG TRONG CƠ SỞ DỮ LIỆU
     * Tự động sắp xếp ngăn nắp theo giờ bắt đầu tăng dần (ORDER BY start_time ASC)
     */
    public List<TimeSlot> findAll() {
        List<TimeSlot> list = new ArrayList<>();
        String sql = "SELECT slot_id, DATE_FORMAT(start_time, '%H:%i') AS start, "
                   + "DATE_FORMAT(end_time, '%H:%i') AS end FROM time_slots ORDER BY start_time ASC";
        
        // Khối Try-with-resources tự động giải phóng kết nối ngay khi kết thúc truy vấn
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            
            while (rs.next()) {
                TimeSlot slot = new TimeSlot();
                slot.setSlotId(rs.getInt("slot_id"));
                slot.setStartTime(rs.getString("start"));
                slot.setEndTime(rs.getString("end"));
                list.add(slot);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }
}