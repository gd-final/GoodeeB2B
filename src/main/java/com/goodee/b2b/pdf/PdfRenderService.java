package com.goodee.b2b.pdf;

import com.openhtmltopdf.outputdevice.helper.BaseRendererBuilder;
import com.openhtmltopdf.pdfboxout.PdfRendererBuilder;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;

@Service
@Slf4j
public class PdfRenderService {

    public byte[] render(String html) {
        try (
                ByteArrayOutputStream os = new ByteArrayOutputStream();
                InputStream regularFont = new ClassPathResource("fonts/NanumGothic.ttf").getInputStream();
                InputStream boldFont = new ClassPathResource("fonts/NanumGothicBold.ttf").getInputStream()
        ) {
            PdfRendererBuilder builder = new PdfRendererBuilder();

            builder.useFastMode();
            builder.withHtmlContent(html, null);

            builder.useFont(
                    () -> regularFont,
                    "NanumGothic",
                    400,
                    BaseRendererBuilder.FontStyle.NORMAL,
                    true
            );

            builder.useFont(
                    () -> boldFont,
                    "NanumGothic",
                    700,
                    BaseRendererBuilder.FontStyle.NORMAL,
                    true
            );

            builder.toStream(os);
            builder.run();
            return os.toByteArray();
        } catch (Exception e) {
            log.error("PDF 생성 실패", e);
            throw new IllegalStateException("PDF 생성 실패", e);
        }
    }
}
