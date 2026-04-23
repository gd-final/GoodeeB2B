package com.goodee.b2b.chat;

public enum ReportType {
    FRAUD("사기/허위 거래"),
    ABUSE("욕설/비방"),
    SPAM("스팸/광고"),
    PERSONAL_INFO("개인정보 요구"),
    ETC("기타");

    private final String description;

    ReportType(String description) {
        this.description = description;
    }

    public String getDescription() {
        return description;
    }
}
