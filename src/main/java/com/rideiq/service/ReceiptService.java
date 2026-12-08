package com.rideiq.service;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.rideiq.config.RideIqProperties;
import com.rideiq.dao.FuelRecordDao;
import com.rideiq.dao.ReceiptUploadDao;
import com.rideiq.exception.BadRequestException;
import com.rideiq.model.ReceiptUpload;
import com.rideiq.validation.InputSanitizer;

/**
 * Handles secure receipt image storage, SHA-256 duplicate detection,
 * and structured extraction parsing from Tesseract.js OCR output.
 */
@Service
public class ReceiptService {

    private static final long MAX_FILE_BYTES = 5L * 1024 * 1024; // 5 MB
    private static final Set<String> ALLOWED_CONTENT_TYPES = Set.of("image/jpeg", "image/jpg", "image/png");

    private final ReceiptUploadDao receiptUploadDao;
    private final FuelRecordDao fuelRecordDao;
    private final Path uploadRoot;

    public ReceiptService(ReceiptUploadDao receiptUploadDao, FuelRecordDao fuelRecordDao, RideIqProperties properties) {
        this.receiptUploadDao = receiptUploadDao;
        this.fuelRecordDao = fuelRecordDao;
        this.uploadRoot = Paths.get(properties.getUploadDir()).toAbsolutePath().normalize();
    }

    public List<ReceiptUpload> listRecent(Long userId) {
        return receiptUploadDao.findByUserId(userId);
    }

    @Transactional
    public Map<String, Object> processUploadAndParse(
            Long userId,
            MultipartFile file,
            Long vehicleId,
            String extractedText,
            String stationOverride,
            LocalDate dateOverride,
            BigDecimal qtyOverride,
            BigDecimal priceOverride,
            BigDecimal totalOverride) {

        if (file == null || file.isEmpty()) {
            throw new BadRequestException("Please select a JPG or PNG receipt image.");
        }
        if (file.getSize() > MAX_FILE_BYTES) {
            throw new BadRequestException("Receipt image exceeds the 5 MB size limit.");
        }
        String contentType = file.getContentType() != null ? file.getContentType().toLowerCase() : "";
        if (!ALLOWED_CONTENT_TYPES.contains(contentType)) {
            throw new BadRequestException("Only JPG and PNG receipt images are allowed.");
        }

        byte[] bytes;
        try {
            bytes = file.getBytes();
        } catch (IOException e) {
            throw new BadRequestException("Unable to read uploaded receipt file.");
        }

        String ext = detectMagicImageType(bytes);
        if (ext == null) {
            throw new BadRequestException("Invalid image file content. Upload a genuine JPG or PNG image.");
        }

        String hash = sha256(bytes);
        boolean duplicateFile = receiptUploadDao.existsByUserAndHash(userId, hash);

        ParsedFields parsed = parseReceiptText(extractedText);
        String station = stationOverride != null && !stationOverride.isBlank()
                ? InputSanitizer.cleanAndCap(stationOverride, 120) : parsed.station();
        LocalDate date = dateOverride != null ? dateOverride : parsed.date();
        BigDecimal qty = qtyOverride != null ? qtyOverride : parsed.quantity();
        BigDecimal price = priceOverride != null ? priceOverride : parsed.pricePerUnit();
        BigDecimal total = totalOverride != null ? totalOverride : parsed.totalAmount();

        boolean possibleFuelRecordDuplicate = vehicleId != null && date != null && total != null
                && fuelRecordDao.existsPossibleDuplicate(userId, vehicleId, date, total);

        String storedPath = storeSafely(userId, ext, bytes);

        ReceiptUpload entity = new ReceiptUpload();
        entity.setUserId(userId);
        entity.setFileName(InputSanitizer.cleanAndCap(file.getOriginalFilename(), 255));
        entity.setImagePath(storedPath);
        entity.setFileHash(hash);
        entity.setExtractedText(InputSanitizer.cleanAndCap(extractedText, 4000));
        entity.setExtractedStation(station);
        entity.setExtractedDate(date);
        entity.setExtractedQuantity(qty);
        entity.setExtractedPrice(price);
        entity.setExtractedTotal(total);
        entity.setScanStatus("PENDING_CONFIRMATION");

        ReceiptUpload saved = receiptUploadDao.create(entity);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("receipt", saved);
        result.put("duplicateReceiptWarning", duplicateFile || possibleFuelRecordDuplicate);
        result.put("duplicateReason", duplicateFile
                ? "This exact receipt image was uploaded previously."
                : (possibleFuelRecordDuplicate ? "A fuel record with a matching date and amount already exists for this vehicle." : null));
        result.put("parsedFuelType", parsed.fuelType());
        result.put("requiresUserConfirmation", true);
        return result;
    }

    public ParsedFields parseReceiptText(String rawText) {
        if (rawText == null || rawText.isBlank()) {
            return new ParsedFields(null, null, null, null, null, null);
        }
        String upper = rawText.toUpperCase();

        // Station detection
        String station = null;
        if (upper.contains("INDIAN OIL") || upper.contains("INDIANOIL") || upper.contains("IOCL")) station = "IndianOil";
        else if (upper.contains("BHARAT PETROLEUM") || upper.contains("BPCL")) station = "Bharat Petroleum";
        else if (upper.contains("HINDUSTAN PETROLEUM") || upper.contains("HPCL")) station = "HP Petrol";
        else if (upper.contains("SHELL")) station = "Shell";
        else if (upper.contains("RELIANCE") || upper.contains("JIO-BP")) station = "Jio-bp";
        else if (upper.contains("NAYARA")) station = "Nayara Energy";
        else {
            String[] lines = rawText.split("\\R");
            for (String line : lines) {
                String clean = InputSanitizer.cleanText(line);
                if (clean != null && clean.length() >= 4 && clean.length() <= 60 && !clean.matches("^[0-9.,:\\s/-]+$")) {
                    station = clean;
                    break;
                }
            }
        }

        // Fuel type
        String fuelType = null;
        if (upper.contains("DIESEL") || upper.contains("HSD")) fuelType = "DIESEL";
        else if (upper.contains("CNG")) fuelType = "CNG";
        else if (upper.contains("PETROL") || upper.contains("XP95") || upper.contains("POWER") || upper.contains("MS")) fuelType = "PETROL";

        // Date parsing (dd/MM/yyyy, dd-MM-yyyy, yyyy-MM-dd)
        LocalDate parsedDate = extractDate(rawText);

        // Quantity, Rate, Amount
        BigDecimal qty = extractNumberAfterLabel(rawText, "(?:QTY|QUANTITY|VOL|VOLUME|LITRES?|LTRS?|KG)\\s*[:=]?\\s*([0-9]+(?:\\.[0-9]{1,3})?)");
        BigDecimal rate = extractNumberAfterLabel(rawText, "(?:RATE|PRICE|RSP|UNIT\\s*PRICE)\\s*[:=]?\\s*(?:RS\\.?|INR|₹)?\\s*([0-9]+(?:\\.[0-9]{1,2})?)");
        BigDecimal total = extractNumberAfterLabel(rawText, "(?:TOTAL|AMOUNT|AMT|NET\\s*AMT|SALE)\\s*[:=]?\\s*(?:RS\\.?|INR|₹)?\\s*([0-9]+(?:\\.[0-9]{1,2})?)");

        if (total == null && qty != null && rate != null) {
            total = qty.multiply(rate).setScale(2, java.math.RoundingMode.HALF_UP);
        }

        return new ParsedFields(station, parsedDate, fuelType, qty, rate, total);
    }

    private LocalDate extractDate(String text) {
        List<Pattern> patterns = List.of(
                Pattern.compile("\\b(\\d{4}-\\d{2}-\\d{2})\\b"),
                Pattern.compile("\\b(\\d{2}/\\d{2}/\\d{4})\\b"),
                Pattern.compile("\\b(\\d{2}-\\d{2}-\\d{4})\\b")
        );
        List<DateTimeFormatter> fmts = List.of(
                DateTimeFormatter.ofPattern("yyyy-MM-dd"),
                DateTimeFormatter.ofPattern("dd/MM/yyyy"),
                DateTimeFormatter.ofPattern("dd-MM-yyyy")
        );
        for (int i = 0; i < patterns.size(); i++) {
            Matcher m = patterns.get(i).matcher(text);
            if (m.find()) {
                try {
                    return LocalDate.parse(m.group(1), fmts.get(i));
                } catch (Exception ignored) {
                }
            }
        }
        return null;
    }

    private BigDecimal extractNumberAfterLabel(String text, String regex) {
        Matcher m = Pattern.compile(regex, Pattern.CASE_INSENSITIVE).matcher(text);
        if (m.find()) {
            try {
                return new BigDecimal(m.group(1));
            } catch (NumberFormatException ignored) {
            }
        }
        return null;
    }

    private String storeSafely(Long userId, String ext, byte[] bytes) {
        try {
            Path userDir = uploadRoot.resolve("user-" + userId).normalize();
            if (!userDir.startsWith(uploadRoot)) {
                throw new BadRequestException("Invalid upload path.");
            }
            Files.createDirectories(userDir);
            String fileName = UUID.randomUUID() + "." + ext;
            Path dest = userDir.resolve(fileName).normalize();
            Files.write(dest, bytes);
            return "user-" + userId + "/" + fileName;
        } catch (IOException e) {
            throw new BadRequestException("Could not save receipt image.");
        }
    }

    private String detectMagicImageType(byte[] bytes) {
        if (bytes.length < 8) return null;
        // PNG: 89 50 4E 47
        if ((bytes[0] & 0xFF) == 0x89 && bytes[1] == 0x50 && bytes[2] == 0x4E && bytes[3] == 0x47) {
            return "png";
        }
        // JPEG: FF D8 FF
        if ((bytes[0] & 0xFF) == 0xFF && (bytes[1] & 0xFF) == 0xD8 && (bytes[2] & 0xFF) == 0xFF) {
            return "jpg";
        }
        return null;
    }

    private String sha256(byte[] bytes) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(md.digest(bytes));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    public record ParsedFields(
            String station,
            LocalDate date,
            String fuelType,
            BigDecimal quantity,
            BigDecimal pricePerUnit,
            BigDecimal totalAmount
    ) {}
}
