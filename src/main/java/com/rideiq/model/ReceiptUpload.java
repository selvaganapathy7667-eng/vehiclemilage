package com.rideiq.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

public class ReceiptUpload {
    private Long receiptId;
    private Long userId;
    private Long recordId;
    private String fileName;
    private String imagePath;
    private String fileHash;
    private String extractedText;
    private String extractedStation;
    private LocalDate extractedDate;
    private BigDecimal extractedQuantity;
    private BigDecimal extractedPrice;
    private BigDecimal extractedTotal;
    private String scanStatus;
    private Instant uploadedAt;

    public Long getReceiptId() { return receiptId; }
    public void setReceiptId(Long receiptId) { this.receiptId = receiptId; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public Long getRecordId() { return recordId; }
    public void setRecordId(Long recordId) { this.recordId = recordId; }
    public String getFileName() { return fileName; }
    public void setFileName(String fileName) { this.fileName = fileName; }
    public String getImagePath() { return imagePath; }
    public void setImagePath(String imagePath) { this.imagePath = imagePath; }
    public String getFileHash() { return fileHash; }
    public void setFileHash(String fileHash) { this.fileHash = fileHash; }
    public String getExtractedText() { return extractedText; }
    public void setExtractedText(String extractedText) { this.extractedText = extractedText; }
    public String getExtractedStation() { return extractedStation; }
    public void setExtractedStation(String extractedStation) { this.extractedStation = extractedStation; }
    public LocalDate getExtractedDate() { return extractedDate; }
    public void setExtractedDate(LocalDate extractedDate) { this.extractedDate = extractedDate; }
    public BigDecimal getExtractedQuantity() { return extractedQuantity; }
    public void setExtractedQuantity(BigDecimal extractedQuantity) { this.extractedQuantity = extractedQuantity; }
    public BigDecimal getExtractedPrice() { return extractedPrice; }
    public void setExtractedPrice(BigDecimal extractedPrice) { this.extractedPrice = extractedPrice; }
    public BigDecimal getExtractedTotal() { return extractedTotal; }
    public void setExtractedTotal(BigDecimal extractedTotal) { this.extractedTotal = extractedTotal; }
    public String getScanStatus() { return scanStatus; }
    public void setScanStatus(String scanStatus) { this.scanStatus = scanStatus; }
    public Instant getUploadedAt() { return uploadedAt; }
    public void setUploadedAt(Instant uploadedAt) { this.uploadedAt = uploadedAt; }
}
