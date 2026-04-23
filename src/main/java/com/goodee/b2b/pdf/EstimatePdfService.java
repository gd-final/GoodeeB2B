package com.goodee.b2b.pdf;

import com.goodee.b2b.pdf.PdfRenderService;
import com.goodee.b2b.pdf.PdfTemplateService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Map;

@Service
@RequiredArgsConstructor
public class EstimatePdfService {

    private final PdfTemplateService pdfTemplateService;
    private final PdfRenderService pdfRenderService;
    private final EstimatePdfMapper estimatePdfMapper;

    public byte[] createPdf(EstimatePageLoadRequestDto request) {
        EstimatePdfDto dto = estimatePdfMapper.toPdfDto(request);
        String html = pdfTemplateService.render(
                "pdf/estimate-pageload",
                Map.of("estimate", dto)
        );

        return pdfRenderService.render(html);
    }
}
