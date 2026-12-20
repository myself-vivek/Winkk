package com.e2ee.winkk.common.dto.request;

import java.io.InputStream;

public record StorageUploadRequest(
        String key,
        InputStream inputStream,
        long contentLength,
        String contentType
) {
}
