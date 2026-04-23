package com.goodee.b2b.delivery.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.dataformat.xml.annotation.JacksonXmlElementWrapper;
import com.fasterxml.jackson.dataformat.xml.annotation.JacksonXmlProperty;
import com.fasterxml.jackson.dataformat.xml.annotation.JacksonXmlRootElement;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;


@JacksonXmlRootElement(localName = "response") // XML의 루트 요소 이름
@JsonIgnoreProperties(ignoreUnknown = true) // = XmlConfig,  클래스 단위에서도 안전 정치
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PostTrackingResponseDto {

    @JacksonXmlProperty(localName = "header") // xml의 태그 이름과 java 필드 매핑
    private Header header;

    @JacksonXmlProperty(localName = "trackInfo")
    private TrackInfo trackInfo;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Header {
        private String requestRegiNo;   // 요청 등기번호
        private String responseTime;    // 응답 시간
        private String successYN;       // 성공 여부
        private String errorMessage;    // 에러 메시지
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class TrackInfo {
        private String regiNo;          // 등기번호
        private String senderName;      // 보낸 사람
        private String senderData;      // 보낸 날짜
        private String receiveName;     // 받는 사람
        private String receiveDate;     // 받은 날짜
        private String trackState;      // 배달 상태
        private String expressType;     // 서비스 종류 (EMS 등)

        @JacksonXmlElementWrapper(useWrapping = false) // detaileTrackList의 바깥 태그 제거
        @JacksonXmlProperty(localName = "detaileTrackList") // 리스트의 각 요소가 detaileTrackList 태그로 매핑되도록 설정
        private List<DetaileTrackList> detaileTrackList; // detaileTrackList가 반복되는 경우, List로 매핑
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class DetaileTrackList {
        private String sortNo;
        private String date;
        private String time;

        @JacksonXmlProperty(localName = "statue")
        private String status;

        private String location;
        private String remark;
    }

}