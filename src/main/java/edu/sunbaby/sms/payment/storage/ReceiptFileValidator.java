package edu.sunbaby.sms.payment.storage;

import edu.sunbaby.sms.payment.exception.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

/**
 * Validates uploaded payment receipt files using size limits and magic-byte inspection
 * for JPEG, PNG, and PDF formats.
 */
@Component
public class ReceiptFileValidator {

    public static final long MAX_FILE_SIZE_BYTES = 5L * 1024 * 1024; // 5 MB

    public ValidatedReceiptFile validate(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "EMPTY_FILE", "Receipt file must not be empty.");
        }
        if (file.getSize() > MAX_FILE_SIZE_BYTES) {
            throw new ApiException(HttpStatus.PAYLOAD_TOO_LARGE, "FILE_TOO_LARGE", "Receipt file exceeds 5 MB limit.");
        }

        byte[] bytes;
        try {
            bytes = file.getBytes();
        } catch (IOException ex) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "FILE_READ_ERROR", "Unable to read uploaded receipt file.");
        }

        if (isJpeg(bytes)) {
            return new ValidatedReceiptFile(bytes, "image/jpeg", "jpg");
        }
        if (isPng(bytes)) {
            return new ValidatedReceiptFile(bytes, "image/png", "png");
        }
        if (isPdf(bytes)) {
            return new ValidatedReceiptFile(bytes, "application/pdf", "pdf");
        }

        throw new ApiException(
                HttpStatus.UNPROCESSABLE_CONTENT,
                "INVALID_RECEIPT_FILE",
                "Only JPEG, PNG, or PDF receipt files are allowed."
        );
    }

    private boolean isJpeg(byte[] b) {
        return b.length >= 3 && (b[0] & 0xFF) == 0xFF && (b[1] & 0xFF) == 0xD8 && (b[2] & 0xFF) == 0xFF;
    }

    private boolean isPng(byte[] b) {
        return b.length >= 8
                && (b[0] & 0xFF) == 0x89
                && b[1] == 0x50 && b[2] == 0x4E && b[3] == 0x47
                && b[4] == 0x0D && b[5] == 0x0A && b[6] == 0x1A && b[7] == 0x0A;
    }

    private boolean isPdf(byte[] b) {
        return b.length >= 4 && b[0] == 0x25 && b[1] == 0x50 && b[2] == 0x44 && b[3] == 0x46; // %PDF
    }

    public record ValidatedReceiptFile(byte[] bytes, String contentType, String extension) {}
}
