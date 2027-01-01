package com.e2ee.winkk.common.storage.service;

import com.e2ee.winkk.common.storage.dto.StorageMetadata;
import com.e2ee.winkk.common.dto.request.StorageUploadRequest;
import com.e2ee.winkk.common.dto.response.StorageUploadResult;

import java.io.InputStream;
import java.util.Optional;

public interface S3StorageService {

    StorageUploadResult upload(StorageUploadRequest request);

    void delete(String key);

    boolean exists(String key);

    Optional<StorageMetadata> getMetadata(String key);

    Optional<InputStream> getObject(String key);
}
