package com.e2ee.winkk.common.dto.response;

public record StorageUploadResult(
        String key,
        long contentLength,
        String contentType
) {
}
