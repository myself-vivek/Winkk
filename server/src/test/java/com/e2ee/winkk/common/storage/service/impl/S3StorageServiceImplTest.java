package com.e2ee.winkk.common.storage.service.impl;

import com.e2ee.winkk.common.config.S3Config;
import com.e2ee.winkk.common.dto.request.StorageUploadRequest;
import com.e2ee.winkk.common.dto.response.StorageUploadResult;
import com.e2ee.winkk.common.storage.dto.StorageMetadata;
import com.e2ee.winkk.common.storage.service.S3StorageService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;

@SpringJUnitConfig
@Import({S3Config.class, S3StorageServiceImpl.class})
@TestPropertySource(properties = {
        "aws.s3.region=us-east-1",
        "aws.s3.bucket=winkk-storage",
        "aws.s3.endpoint=http://localhost:4566",
        "aws.s3.access-key=test",
        "aws.s3.secret-key=test"
})
class S3StorageServiceImplTest {

    @Autowired
    private S3StorageService s3StorageService;

    @Test
    void upload() {
        String key = "test/upload-test.txt";
        String content = "Hello World! Hello winkk ";

        StorageUploadRequest request = new StorageUploadRequest(
                key,
                new ByteArrayInputStream(content.getBytes(StandardCharsets.UTF_8)),
                content.getBytes(StandardCharsets.UTF_8).length,
                "text/plain"
        );

        StorageUploadResult result = s3StorageService.upload(request);

        assertNotNull(result);
        assertEquals(key, request.key());
        assertTrue(s3StorageService.exists(key));
    }

    @Test
    void delete() {
        String key = "test/delete-test.txt";
        String content = "Delete me!";

        StorageUploadRequest request = new StorageUploadRequest(
                key,
                new ByteArrayInputStream(content.getBytes(StandardCharsets.UTF_8)),
                content.getBytes(StandardCharsets.UTF_8).length,
                "text/plain"
        );

        s3StorageService.upload(request);

        assertTrue(s3StorageService.exists(key));
        s3StorageService.delete(key);
        assertFalse(s3StorageService.exists(key));


    }

    @Test
    void exists() {
        String key = "test/exists-test.txt";
        String content = "Hello World! Hello winkk ";
        StorageUploadRequest request = new StorageUploadRequest(
                key,
                new ByteArrayInputStream(content.getBytes(StandardCharsets.UTF_8)),
                content.getBytes(StandardCharsets.UTF_8).length,
                "text/plain"
        );

        s3StorageService.upload(request);
        assertTrue(s3StorageService.exists(key));

        assertFalse(s3StorageService.exists("test/nonexists-test.txt"));

        s3StorageService.delete(key);
    }

    @Test
    void getMetadata() {
        String key = "test/get-metadata-test.txt";
        String content = "Hello World! Hello winkk ";

        byte[] data = content.getBytes(StandardCharsets.UTF_8);

        StorageUploadRequest request = new StorageUploadRequest(
                key,
                new ByteArrayInputStream(data),
                data.length,
                "text/plain"
        );

        s3StorageService.upload(request);

        StorageMetadata metadata = s3StorageService.getMetadata(key).orElseThrow();

        assertEquals(key, metadata.key());
        assertEquals(data.length, metadata.contentLength());

        s3StorageService.delete(key);
    }

    @Test
    void getObject() throws IOException {
        String key = "test/get-object-test.txt";
        String content = "Hello World! Hello winkk ";
        byte[] data = content.getBytes(StandardCharsets.UTF_8);

        StorageUploadRequest request = new StorageUploadRequest(
                key,
                new ByteArrayInputStream(data),
                data.length,
                "text/plain"
        );

        s3StorageService.upload(request);

        try(InputStream inputStream = s3StorageService.getObject(key).orElseThrow()){

            String downloadingContent = new String(
                    inputStream.readAllBytes(),
                    StandardCharsets.UTF_8
            );
            assertEquals(content, downloadingContent);
        }
        s3StorageService.delete(key);
    }
}