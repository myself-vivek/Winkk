package com.e2ee.winkk.common.storage.service.impl;

import com.e2ee.winkk.common.storage.dto.StorageMetadata;
import com.e2ee.winkk.common.dto.request.StorageUploadRequest;
import com.e2ee.winkk.common.dto.response.StorageUploadResult;
import com.e2ee.winkk.common.storage.service.S3StorageService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.core.ResponseInputStream;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.*;

import java.io.InputStream;
import java.util.Optional;


@Service
@RequiredArgsConstructor
@Slf4j
public class S3StorageServiceImpl implements S3StorageService {

    private final S3Client s3Client;

    @Value("${aws.s3.bucket}")
    private String bucket;

    @Override
    public StorageUploadResult upload(StorageUploadRequest request) {
        if (
                        request == null ||
                        request.key() == null || request.key().isBlank() ||
                        request.inputStream() == null ||
                        request.contentLength() < 0 ||
                        request.contentType() == null ||
                        request.contentType().isBlank()
        ){
            log.error("Invalid request {}", request);
            throw  new IllegalArgumentException("Invalid upload request");
        }

        PutObjectRequest putObjectRequest = PutObjectRequest.builder()
                .bucket(bucket)
                .key(request.key())
                .contentType(request.contentType())
                .build();

        PutObjectResponse response = s3Client.putObject(
                putObjectRequest,
                RequestBody.fromInputStream(
                        request.inputStream(), request.contentLength()
                )
        );

        log.debug("File uploaded {}", response.checksumSHA1());

        return new StorageUploadResult(
                request.key(),
                request.contentLength(),
                request.contentType()
        );
    }

    @Override
    public void delete(String key) {
        validateKey(key);

        DeleteObjectRequest request = DeleteObjectRequest.builder()
                .bucket(bucket)
                .key(key)
                .build();

        s3Client.deleteObject(request);
    }

    @Override
    public boolean exists(String key) {
        validateKey(key);

        try{
            s3Client.headObject(
                    HeadObjectRequest.builder()
                            .bucket(bucket)
                            .key(key)
                            .build()
            );
            return true;
        } catch (S3Exception e){
            if(e.statusCode() == 404){
                return false;
            }
            throw e;
        }
    }

    @Override
    public Optional<StorageMetadata> getMetadata(String key) {
        validateKey(key);

        try{
            HeadObjectResponse response = s3Client.headObject(
                    HeadObjectRequest.builder()
                            .bucket(bucket)
                            .key(key)
                            .build()
            );
            return Optional.of(
                    new StorageMetadata(
                            key,
                            response.contentLength(),
                            response.contentType(),
                            response.eTag(),
                            response.lastModified()
                    )
            );
        } catch (S3Exception e){
            if(e.statusCode() == 404){
                return Optional.empty();
            }
            throw e;
        }
    }

    @Override
    public Optional<InputStream> getObject(String key) {
        validateKey(key);

        try {
            ResponseInputStream<GetObjectResponse> response = s3Client.getObject(
                    GetObjectRequest.builder()
                            .bucket(bucket)
                            .key(key)
                            .build()
            );

            return Optional.of(response);
        } catch (S3Exception e){
            if(e.statusCode() == 404){
                return Optional.empty();
            }
            throw e;
        }
    }

    private void validateKey(String key){
        if(key == null || key.isBlank()){
            throw  new IllegalArgumentException("Storage key cannot be Empty or null");
        }
    }
}
