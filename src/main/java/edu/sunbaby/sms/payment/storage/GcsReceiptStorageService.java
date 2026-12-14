package edu.sunbaby.sms.payment.storage;

import com.google.cloud.storage.BlobId;
import com.google.cloud.storage.BlobInfo;
import com.google.cloud.storage.Storage;
import com.google.cloud.storage.StorageOptions;
import edu.sunbaby.sms.payment.config.GcsProperties;
import org.springframework.stereotype.Service;

import java.net.URL;
import java.util.concurrent.TimeUnit;

/**
 * Google Cloud Storage implementation using Application Default Credentials (ADC).
 * Never stores or exposes static service account keys in code.
 */
@Service
public class GcsReceiptStorageService implements ReceiptStorageService {

    private final GcsProperties gcsProperties;
    private volatile Storage storage;

    public GcsReceiptStorageService(GcsProperties gcsProperties) {
        this.gcsProperties = gcsProperties;
    }

    @Override
    public String uploadReceipt(String objectPath, byte[] bytes, String contentType) {
        BlobInfo blobInfo = BlobInfo.newBuilder(BlobId.of(gcsProperties.bucket(), objectPath))
                .setContentType(contentType)
                .build();
        getStorage().create(blobInfo, bytes);
        return gcsProperties.bucket();
    }

    @Override
    public URL generateSignedDownloadUrl(String bucket, String objectPath, long ttlMinutes) {
        BlobInfo blobInfo = BlobInfo.newBuilder(BlobId.of(bucket, objectPath)).build();
        return getStorage().signUrl(
                blobInfo,
                ttlMinutes,
                TimeUnit.MINUTES,
                Storage.SignUrlOption.withV4Signature()
        );
    }

    @Override
    public void deleteObject(String bucket, String objectPath) {
        getStorage().delete(BlobId.of(bucket, objectPath));
    }

    private Storage getStorage() {
        if (storage == null) {
            synchronized (this) {
                if (storage == null) {
                    storage = StorageOptions.getDefaultInstance().getService();
                }
            }
        }
        return storage;
    }
}
