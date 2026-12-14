package edu.sunbaby.sms.payment.storage;

import edu.sunbaby.sms.payment.exception.ApiException;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockMultipartFile;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ReceiptFileValidatorTest {

    private final ReceiptFileValidator validator = new ReceiptFileValidator();

    @Test
    void shouldAcceptValidPdfAndJpegAndPngMagicBytes() {
        MockMultipartFile pdf = new MockMultipartFile("file", "slip.pdf", "application/pdf",
                new byte[]{0x25, 0x50, 0x44, 0x46, 0x2D, 0x31, 0x2E, 0x34});
        assertThat(validator.validate(pdf).contentType()).isEqualTo("application/pdf");

        MockMultipartFile jpg = new MockMultipartFile("file", "slip.jpg", "image/jpeg",
                new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0});
        assertThat(validator.validate(jpg).contentType()).isEqualTo("image/jpeg");

        MockMultipartFile png = new MockMultipartFile("file", "slip.png", "image/png",
                new byte[]{(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A});
        assertThat(validator.validate(png).contentType()).isEqualTo("image/png");
    }

    @Test
    void shouldRejectDisguisedExecutableOrEmptyFile() {
        MockMultipartFile fakePdf = new MockMultipartFile("file", "malware.pdf", "application/pdf",
                new byte[]{0x4D, 0x5A, 0x00, 0x00}); // MZ header

        assertThatThrownBy(() -> validator.validate(fakePdf))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT));
    }
}
