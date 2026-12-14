package edu.sunbaby.sms.payment.storage;

import java.net.URL;

public interface ReceiptStorageService {
    String uploadReceipt(String objectPath, byte[] bytes, String contentType);
    URL generateSignedDownloadUrl(String bucket, String objectPath, long ttlMinutes);
    void deleteObject(String bucket, String objectPath);
}
