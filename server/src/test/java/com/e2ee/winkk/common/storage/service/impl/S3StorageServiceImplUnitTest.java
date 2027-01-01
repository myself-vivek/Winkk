package com.e2ee.winkk.common.storage.service.impl;

import com.e2ee.winkk.common.dto.request.StorageUploadRequest;
import com.e2ee.winkk.common.dto.response.StorageUploadResult;
import com.e2ee.winkk.common.storage.dto.StorageMetadata;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;
import software.amazon.awssdk.core.ResponseInputStream;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.*;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.time.Instant;
import java.util.Optional;

import static org.mockito.Mockito.*;
import static org.junit.jupiter.api.Assertions.*;



@ExtendWith(MockitoExtension.class)
public class S3StorageServiceImplUnitTest {

    @Mock
    private S3Client s3Client;

    @InjectMocks
    private S3StorageServiceImpl s3StorageServiceImpl;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(s3StorageServiceImpl, "bucket", "winkk-storage");
    }

    @Test
    void upload_shouldThrowIllegalArgumentException_whenRequestIsNull(){


        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> s3StorageServiceImpl.upload(null)
        );

        assertEquals("Invalid upload request", exception.getMessage());

        verifyNoInteractions(s3Client);
    }

    @Test
    void upload_shouldThrowIllegalArgumentException_whenKeyIsNull(){

        byte[] data = {1,2,3,4};

        StorageUploadRequest request = new StorageUploadRequest(
                null,
                new ByteArrayInputStream(data),
                data.length,
                "text/plain"
        );

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> s3StorageServiceImpl.upload(request)
        );

        assertEquals("Invalid upload request", exception.getMessage());

        verifyNoInteractions(s3Client);
    }

    @Test
    void upload_shouldThrowIllegalArgumentException_whenKeyIsBlank(){

        byte[] data = {1,2,3,4};

        StorageUploadRequest request = new StorageUploadRequest(
                "   ",
                new ByteArrayInputStream(data),
                data.length,
                "text/plain"
        );

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> s3StorageServiceImpl.upload(request)
        );

        assertEquals("Invalid upload request", exception.getMessage());

        verifyNoInteractions(s3Client);
    }

    @Test
    void upload_shouldThrowIllegalArgumentException_whenInputStreamIsNull(){

        StorageUploadRequest request = new StorageUploadRequest(
                "test/image/jpg",
                null,
                100L,
                "image/jpg"
        );

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> s3StorageServiceImpl.upload(request)
        );

        assertEquals("Invalid upload request", exception.getMessage());

        verifyNoInteractions(s3Client);
    }

    @Test
    void upload_shouldThrowIllegalArgumentException_whenContentLengthIsNegative(){

        byte[] data = {1,2,3,4};

        StorageUploadRequest request = new StorageUploadRequest(
                "test/image.jpg",
                new ByteArrayInputStream(data),
                -1L,
                "image/jpg"
        );

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> s3StorageServiceImpl.upload(request)
        );

        assertEquals("Invalid upload request", exception.getMessage());

        verifyNoInteractions(s3Client);
    }

    @Test
    void upload_shouldThrowIllegalArgumentException_whenContentTypeIsNull(){
        byte[] data = {1,2,3,4};

        StorageUploadRequest request = new StorageUploadRequest(
                "test/image.jpg",
                new ByteArrayInputStream(data),
                100L,
                null
        );

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> s3StorageServiceImpl.upload(request)
        );

        assertEquals("Invalid upload request", exception.getMessage());

        verifyNoInteractions(s3Client);
    }

    @Test
    void upload_shouldThrowIllegalArgumentException_whenContentTypeIsBlank(){

        byte[] data = {1,2,3,4};

        StorageUploadRequest request = new StorageUploadRequest(
                "test/image.jpg",
                new ByteArrayInputStream(data),
                data.length,
                "    "
        );

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> s3StorageServiceImpl.upload(request)
        );

        assertEquals("Invalid upload request", exception.getMessage());

        verifyNoInteractions(s3Client);
    }

    @Test
    void upload_shouldReturnStorageUploadResult_whenUploadIsSuccessful() {

        String key = "profile/users/test-user/image.jpg";
        byte[] data = {1, 2, 3, 4, 5};

        StorageUploadRequest request = new StorageUploadRequest(
                key,
                new ByteArrayInputStream(data),
                data.length,
                "image/jpeg"
        );

        when(s3Client.putObject(
                any(PutObjectRequest.class),
                any(RequestBody.class)
        )).thenReturn(PutObjectResponse.builder().build());

        StorageUploadResult result = s3StorageServiceImpl.upload(request);

        assertNotNull(result);
        assertEquals(key, result.key());
        assertEquals(data.length, result.contentLength());
        assertEquals("image/jpeg", result.contentType());


        ArgumentCaptor<PutObjectRequest> requestCaptor = ArgumentCaptor.forClass(PutObjectRequest.class);

        verify(s3Client).putObject(requestCaptor.capture(), any(RequestBody.class));

        PutObjectRequest putObjectRequest = requestCaptor.getValue();

        assertEquals("winkk-storage", putObjectRequest.bucket());
        assertEquals(key, putObjectRequest.key());
        assertEquals("image/jpeg", putObjectRequest.contentType());

    }

    @Test
    void delete_shouldThrowException_whenKeyIsNull(){

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> s3StorageServiceImpl.delete(null)
        );

        assertEquals(
                "Storage key cannot be Empty or null",
                exception.getMessage()
        );

        verifyNoInteractions(s3Client);
    }

    @Test
    void delete_shouldThrowException_whenKeyIsBlank(){

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> s3StorageServiceImpl.delete("   ")
        );

        assertEquals(
                "Storage key cannot be Empty or null",
                exception.getMessage()
        );

        verifyNoInteractions(s3Client);
    }

    @Test
    void delete_shouldDeleteObject_whenKeyIsValid(){

        String key = "profile/users/test-user/image.jpg";

        s3StorageServiceImpl.delete(key);

        ArgumentCaptor<DeleteObjectRequest> requestCaptor =
                ArgumentCaptor.forClass(DeleteObjectRequest.class);

        verify(s3Client).deleteObject(requestCaptor.capture());

        DeleteObjectRequest deleteObjectRequest = requestCaptor.getValue();

        assertEquals("winkk-storage", deleteObjectRequest.bucket());
        assertEquals(key, deleteObjectRequest.key());
    }

    @Test
    void exists_shouldReturnTrue_whenObjectExists(){

        String key = "profile/users/test-user/image.jpg";

        when(s3Client.headObject(any(HeadObjectRequest.class)))
                .thenReturn(HeadObjectResponse.builder().build());

        boolean result = s3StorageServiceImpl.exists(key);

        assertTrue(result);

        ArgumentCaptor<HeadObjectRequest> requestCaptor =
                ArgumentCaptor.forClass(HeadObjectRequest.class);

        verify(s3Client).headObject(requestCaptor.capture());

        HeadObjectRequest request = requestCaptor.getValue();

        assertEquals("winkk-storage", request.bucket());

        assertEquals(key, request.key());
    }

    @Test
    void exists_shouldReturnFalse_whenObjectDoesNotExist(){

        String key = "profile/users/test-user/image.jpg";

        S3Exception s3Exception = mock(S3Exception.class);

        when(s3Exception.statusCode()).thenReturn(404);

        when(s3Client.headObject(any(HeadObjectRequest.class)))
                .thenThrow(s3Exception);

        boolean result = s3StorageServiceImpl.exists(key);

        assertFalse(result);
        verify(s3Client).headObject(any(HeadObjectRequest.class));
    }

    @Test
    void exists_shouldThrowS3Exception_whenUnexpectedS3ErrorOccurs(){

        String key = "profile/users/test-user/image.jpg";

        S3Exception s3Exception = mock(S3Exception.class);

        when(s3Exception.statusCode()).thenReturn(500);

        when(s3Client.headObject(any(HeadObjectRequest.class))).thenThrow(s3Exception);

        S3Exception exception = assertThrows(
                S3Exception.class,
                () -> s3StorageServiceImpl.exists(key)
        );

        assertSame(s3Exception, exception);
        verify(s3Client).headObject(any(HeadObjectRequest.class));
    }

    @Test
    void getMetadata_shouldReturnMetadata_whenObjectExists(){

        String key = "profile/users/test-user/image.jpg";

        Instant lastModified = Instant.parse("2026-12-22T10:00:00Z");

        HeadObjectResponse headResponse = HeadObjectResponse.builder()
                .contentLength(1024L)
                .contentType("image/jpeg")
                .eTag("test-etag")
                .lastModified(lastModified)
                .build();

        when(s3Client.headObject(any(HeadObjectRequest.class))).thenReturn(headResponse);

        StorageMetadata metadata = s3StorageServiceImpl.getMetadata(key).orElseThrow();

        assertEquals(key, metadata.key());
        assertEquals(1024L, metadata.contentLength());
        assertEquals("image/jpeg", metadata.contentType());
        assertEquals("test-etag", metadata.eTag());
        assertEquals(lastModified, metadata.lastModified());

        ArgumentCaptor<HeadObjectRequest> requestCaptor =
                ArgumentCaptor.forClass(HeadObjectRequest.class);

        verify(s3Client).headObject(requestCaptor.capture());

        HeadObjectRequest request = requestCaptor.getValue();

        assertEquals("winkk-storage", request.bucket());
        assertEquals(key, request.key());
    }

    @Test
    void getMetadata_shouldReturnEmpty_whenObjectDoesNotExist(){
        String key = "profile/users/test-user/image.jpg";

        S3Exception s3Exception = mock(S3Exception.class);

        when(s3Exception.statusCode()).thenReturn(404);

        when(s3Client.headObject(any(HeadObjectRequest.class))).thenThrow(s3Exception);

        Optional<StorageMetadata> result = s3StorageServiceImpl.getMetadata(key);

        assertTrue(result.isEmpty());

        verify(s3Client).headObject(any(HeadObjectRequest.class));
    }

    @Test
    void getMetadata_shouldThrowS3Exception_whenUnexpectedS3ErrorOccurs(){
        String key = "profile/users/test-user/image.jpg";

        S3Exception s3Exception = mock(S3Exception.class);

        when(s3Exception.statusCode()).thenReturn(500);

        when(s3Client.headObject(any(HeadObjectRequest.class))).thenThrow(s3Exception);

        S3Exception exception = assertThrows(
                S3Exception.class,
                () -> s3StorageServiceImpl.getMetadata(key)
        );

        assertSame(s3Exception, exception);

        verify(s3Client).headObject(any(HeadObjectRequest.class));
    }

    @Test
    void getObject_shouldReturnInputStream_whenObjectExists(){
        String key = "profile/users/test-user/image.jpg";

        @SuppressWarnings("unchecked")
        ResponseInputStream<GetObjectResponse> response = mock(ResponseInputStream.class);

        when(s3Client.getObject(any(GetObjectRequest.class))).thenReturn(response);

        InputStream result = s3StorageServiceImpl.getObject(key).orElseThrow();

        assertSame(response, result);

        ArgumentCaptor<GetObjectRequest> requestCaptor =
                ArgumentCaptor.forClass(GetObjectRequest.class);

        verify(s3Client).getObject(requestCaptor.capture());

        GetObjectRequest request = requestCaptor.getValue();

        assertEquals("winkk-storage", request.bucket());
        assertEquals(key, request.key());
    }

    @Test
    void getObject_shouldReturnEmpty_whenObjectDoesNotExist(){
        String key = "profile/users/test-user/image.jpg";

        S3Exception s3Exception = mock(S3Exception.class);

        when(s3Exception.statusCode()).thenReturn(404);

        when(s3Client.getObject(any(GetObjectRequest.class))).thenThrow(s3Exception);

        Optional<InputStream> result = s3StorageServiceImpl.getObject(key);

        assertTrue(result.isEmpty());
        verify(s3Client).getObject(any(GetObjectRequest.class));
    }

    @Test
    void getObject_shouldThrowS3Exception_whenUnexpectedS3ErrorOccurs(){
        String key = "profile/users/test-user/image.jpg";

        S3Exception s3Exception = mock(S3Exception.class);

        when(s3Exception.statusCode()).thenReturn(500);

        when(s3Client.getObject(any(GetObjectRequest.class))).thenThrow(s3Exception);

        S3Exception exception = assertThrows(
                S3Exception.class,
                () -> s3StorageServiceImpl.getObject(key)
        );

        assertSame(s3Exception, exception);

        verify(s3Client).getObject(any(GetObjectRequest.class));
    }
}
