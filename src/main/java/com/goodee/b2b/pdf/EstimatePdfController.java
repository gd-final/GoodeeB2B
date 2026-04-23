package com.goodee.b2b.pdf;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;

import java.nio.charset.StandardCharsets;

@RestController
@RequiredArgsConstructor
public class EstimatePdfController {

    private final EstimatePdfService estimatePdfService;

    @PostMapping("/api/estimate/pageload/pdf")
    public ResponseEntity<byte[]> downloadEstimatePdf(@RequestBody EstimatePageLoadRequestDto request) {
        byte[] pdf = estimatePdfService.createPdf(request);

        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment()
                                .filename("estimate-preview.pdf", StandardCharsets.UTF_8)
                                .build()
                                .toString()
                )
                .body(pdf);
    }
}
