package com.sairaj.document.orchestrator.model;

public enum ReportFileType {
    PDF("pdf", "application/pdf"),
    XLSX("xlsx", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");

    private final String value;
    private final String contentType;

    ReportFileType(String value, String contentType) {
        this.value = value;
        this.contentType = contentType;
    }

    public String getValue() {
        return value;
    }

    public String getContentType() {
        return contentType;
    }

    public static ReportFileType from(String value) {
        if (value == null) {
            throw new IllegalArgumentException("'fileType' is required");
        }
        for (ReportFileType type : values()) {
            if (type.value.equalsIgnoreCase(value)) {
                return type;
            }
        }
        throw new IllegalArgumentException("Invalid Filetype");
    }
}
