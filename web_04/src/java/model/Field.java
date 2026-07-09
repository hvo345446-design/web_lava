package model;

import java.io.Serializable;

/**
 * ĐỐI TƯỢNG MÔ HÌNH SÂN ĐẤU (FIELD MODEL)
 * Tiêu chuẩn: Serializable, đóng gói thực thể phân tầng dữ liệu
 * Tuân thủ cấu trúc phân tầng nghiệp vụ GEM: J2EE Booking Field Master
 */
public class Field implements Serializable {
    private int fieldId;
    private int categoryId;
    private String fieldName;
    private double pricePerSlot;
    private String status;
    private String description;
    
    // 🟩 BỔ SUNG QUYẾT ĐỊNH: Thuộc tính mở rộng để hứng dữ liệu tên loại bộ môn từ câu lệnh SQL JOIN
    // Giúp trang hiển thị tự động nhận diện bộ môn mới (Cầu Lông, Pickleball, Bóng Đá...)
    private String categoryName; 

    public Field() {}

    // --- GETTER & SETTER CHO FIELD ID ---
    public int getFieldId() { return fieldId; }
    public void setFieldId(int fieldId) { this.fieldId = fieldId; }

    // --- GETTER & SETTER CHO CATEGORY ID ---
    public int getCategoryId() { return categoryId; }
    public void setCategoryId(int categoryId) { this.categoryId = categoryId; }

    // --- GETTER & SETTER CHO FIELD NAME ---
    public String getFieldName() { return fieldName; }
    public void setFieldName(String fieldName) { this.fieldName = fieldName; }

    // --- GETTER & SETTER CHO PRICE PER SLOT ---
    public double getPricePerSlot() { return pricePerSlot; }
    public void setPricePerSlot(double pricePerSlot) { this.pricePerSlot = pricePerSlot; }

    // --- GETTER & SETTER CHO STATUS ---
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    // --- GETTER & SETTER CHO DESCRIPTION ---
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    // 🟩 BỔ SUNG: BỘ GETTER / SETTER CHO BIẾN MỞ RỘNG ĐỂ DỨT ĐIỂM LỖI GẠCH ĐỎ TRÊN IMAGE_C48120.PNG
    public String getCategoryName() { return categoryName; }
    public void setCategoryName(String categoryName) { this.categoryName = categoryName; }
}