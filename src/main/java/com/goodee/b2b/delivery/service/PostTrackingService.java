// service/PostTrackingService.java
package com.goodee.b2b.delivery.service;

import com.fasterxml.jackson.dataformat.xml.XmlMapper;
import com.goodee.b2b.delivery.dto.DeliveryMapDto;
import com.goodee.b2b.delivery.dto.PostTrackingResponseDto;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

@Service
@RequiredArgsConstructor
@Slf4j
public class PostTrackingService {

    private final XmlMapper xmlMapper;
    private final RestTemplate restTemplate;

    @Value("${Delivery_API_KEY}")
    private String SERVICE_KEY;

    private static final String API_URL =
            "http://openapi.epost.go.kr/trace/retrieveLongitudinalCombinedService" +
                    "/retrieveLongitudinalCombinedService/getLongitudinalCombinedList";

    public PostTrackingResponseDto track(String rgist) throws Exception {
        String url = UriComponentsBuilder.fromHttpUrl(API_URL)
                .queryParam("ServiceKey", SERVICE_KEY)
                .queryParam("rgist", rgist)
                .build(false)
                .toUriString();

        String xml = restTemplate.getForObject(url, String.class);

        PostTrackingResponseDto response = xmlMapper.readValue(xml, PostTrackingResponseDto.class);
        log.info("파싱 결과 : {}", response);

        PostTrackingResponseDto.Header header = response.getHeader();
        if (header == null || !"Y".equals(header.getSuccessYN())) {
            String errorMsg = header != null ? header.getErrorMessage() : "알 수 없는 오류";
            log.warn("운송장 실패 rgist: {}, {}", rgist, errorMsg);
            throw new IllegalArgumentException(errorMsg);
        }

        return response;
    }

    // getMapTestData → getMapData로 rename
    public DeliveryMapDto getMapData(String rgist, String receiverAddress) throws Exception {
        PostTrackingResponseDto dto = track(rgist);

        if (dto == null || dto.getTrackInfo() == null) {
            throw new IllegalArgumentException("배송 조회 결과가 없습니다.");
        }

        String currentLocationText = null;
        String statusText = null;

        if (dto.getTrackInfo().getDetaileTrackList() != null
                && !dto.getTrackInfo().getDetaileTrackList().isEmpty()) {

            int lastIndex = dto.getTrackInfo().getDetaileTrackList().size() - 1;
            var last = dto.getTrackInfo().getDetaileTrackList().get(lastIndex);

            currentLocationText = last.getLocation();
            statusText = last.getStatus();
        }

        if (currentLocationText == null || currentLocationText.isBlank()) {
            currentLocationText = "위치 정보 없음";
        }

        if (statusText == null || statusText.isBlank()) {
            statusText = dto.getTrackInfo().getTrackState();
        }

        return new DeliveryMapDto(rgist, currentLocationText, statusText, receiverAddress);
    }
}