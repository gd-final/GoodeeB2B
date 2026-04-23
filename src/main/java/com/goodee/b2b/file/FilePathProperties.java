package com.goodee.b2b.file;


import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

import java.util.Map;

@Configuration
@ConfigurationProperties(prefix = "file.upload")
// application.properties에서 설정한 file.upload .이하의 값들만 가져올려고 prefix 설정
@Data

// 바인딩
public class FilePathProperties {
    private Map<String, String> domains;
    // properties에서 설정한 file.upload.domains.notice=/upload/notice
    // notice 가 Map의 Key값 value는 /upload/notice 형태로 보관

    //properties에서 파일 설정 값 바인딩
    private long maxFileSize;
    private long maxRequestSize;


    // 미리 지정된 domainType을 매개변수로 호출하면 properties에 Key값 형태로 맞춰서
    // value값(저장경로) 리턴
    public String getDomainPath(String domainType) {
        return domains.get(domainType.toLowerCase());
    }
}
