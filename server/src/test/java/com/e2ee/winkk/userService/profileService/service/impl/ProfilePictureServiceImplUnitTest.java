package com.e2ee.winkk.userService.profileService.service.impl;

import com.e2ee.winkk.common.dto.request.StorageUploadRequest;
import com.e2ee.winkk.common.storage.service.S3StorageService;
import org.apache.tika.Tika;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProfilePictureServiceImplUnitTest {

    @Mock
    private S3StorageService s3StorageService;

    @Mock
    private Tika tika;

    @InjectMocks
    private ProfilePictureServiceImpl profilePictureService;

    @Test
    void uploadProfilePicture_shouldThrowException_whenUserIdIsNull() {

        MultipartFile file = mock(MultipartFile.class);

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> profilePictureService.uploadProfilePicture(null, file)
        );

        assertEquals("userId is required", exception.getMessage());

        verifyNoInteractions(file);
        verifyNoInteractions(tika, s3StorageService);
    }

    @Test
    void uploadProfilePicture_shouldThrowException_whenFileIsNull(){

        UUID  userId = UUID.randomUUID();

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> profilePictureService.uploadProfilePicture(userId, null)
        );

        assertEquals("Please select an image", exception.getMessage());

        verifyNoInteractions(tika, s3StorageService);
    }

    @Test
    void uploadProfilePicture_shouldThrowException_whenFileIsEmpty(){

        UUID  userId = UUID.randomUUID();

        MultipartFile file = mock(MultipartFile.class);

        when(file.isEmpty()).thenReturn(true);

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> profilePictureService.uploadProfilePicture(userId, file)
        );

        assertEquals("Please select an image", exception.getMessage());

        verify(file).isEmpty();
        verifyNoInteractions(tika, s3StorageService);
    }

    @Test
    void uploadProfilePicture_shouldThrowException_whenFileExceedsMaxSize(){

        UUID  userId = UUID.randomUUID();

        MultipartFile file = mock(MultipartFile.class);

        when(file.isEmpty()).thenReturn(false);
        when(file.getSize()).thenReturn(10 * 1024 * 1024L + 1);

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> profilePictureService.uploadProfilePicture(userId, file)
        );

        assertEquals("Profile picture cannot exceed 10 MB", exception.getMessage());

        verify(file).getSize();
        verifyNoInteractions(tika, s3StorageService);
    }

    @Test
    void uploadProfilePicture_shouldThrowException_whenImageTypeIsUnsupported() throws IOException {

        UUID  userId = UUID.randomUUID();

        byte[] imageBytes = {1, 2, 3, 4};

        MultipartFile file = mock(MultipartFile.class);

        when(file.isEmpty()).thenReturn(false);
        when(file.getSize()).thenReturn(100L);
        when(file.getBytes()).thenReturn(imageBytes);

        when(tika.detect(imageBytes)).thenReturn("application/pdf");

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> profilePictureService.uploadProfilePicture(userId, file)
        );

        assertEquals("Only JPEG, PNG and WEBP extensions are allowed", exception.getMessage());

        verify(file).getBytes();
        verify(tika).detect(imageBytes);
        verifyNoInteractions(s3StorageService);
    }

    @Test
    void uploadProfilePicture_shouldUploadImage_whenImageIsJPEG() throws IOException {

        UUID  userId = UUID.randomUUID();
        byte[] imageBytes = {1, 2, 3, 4};
        MultipartFile file = mock(MultipartFile.class);

        when(file.isEmpty()).thenReturn(false);
        when(file.getSize()).thenReturn(100L);
        when(file.getBytes()).thenReturn(imageBytes);

        when(tika.detect(imageBytes)).thenReturn("image/jpeg");

        String key = profilePictureService.uploadProfilePicture(userId, file);

        assertNotNull(key);
        assertTrue(key.startsWith("profile/users/"+userId+"/"));
        assertTrue(key.endsWith(".jpg"));

        ArgumentCaptor<StorageUploadRequest> captor = ArgumentCaptor.forClass(StorageUploadRequest.class);

        verify(s3StorageService).upload(captor.capture());

        StorageUploadRequest request = captor.getValue();

        assertEquals(key, request.key());
        assertEquals(imageBytes.length, request.contentLength());
        assertEquals("image/jpeg", request.contentType());
    }

    @Test
    void uploadProfilePicture_shouldUploadImage_whenImageIsPNG() throws IOException {

        UUID  userId = UUID.randomUUID();
        byte[] imageBytes = {1, 2, 3, 4};
        MultipartFile file = mock(MultipartFile.class);

        when(file.isEmpty()).thenReturn(false);
        when(file.getSize()).thenReturn(100L);
        when(file.getBytes()).thenReturn(imageBytes);

        when(tika.detect(imageBytes)).thenReturn("image/png");

        String key = profilePictureService.uploadProfilePicture(userId, file);

        assertNotNull(key);
        assertTrue(key.startsWith("profile/users/"+userId+"/"));
        assertTrue(key.endsWith(".png"));

        ArgumentCaptor<StorageUploadRequest> captor = ArgumentCaptor.forClass(StorageUploadRequest.class);

        verify(s3StorageService).upload(captor.capture());

        StorageUploadRequest uploadRequest = captor.getValue();

        assertEquals(key, uploadRequest.key());
        assertEquals(imageBytes.length, uploadRequest.contentLength());
        assertEquals("image/png", uploadRequest.contentType());

    }

    @Test
    void uploadProfilePicture_shouldUploadImage_whenImageIsWebP() throws IOException {
        UUID  userId = UUID.randomUUID();
        byte[] imageBytes = {1, 2, 3, 4};
        MultipartFile file = mock(MultipartFile.class);

        when(file.isEmpty()).thenReturn(false);
        when(file.getSize()).thenReturn(100L);
        when(file.getBytes()).thenReturn(imageBytes);

        when(tika.detect(imageBytes)).thenReturn("image/webp");

        String key = profilePictureService.uploadProfilePicture(userId, file);

        assertNotNull(key);
        assertTrue(key.startsWith("profile/users/"+userId+"/"));
        assertTrue(key.endsWith(".webp"));

        ArgumentCaptor<StorageUploadRequest> captor = ArgumentCaptor.forClass(StorageUploadRequest.class);

        verify(s3StorageService).upload(captor.capture());

        StorageUploadRequest uploadRequest = captor.getValue();

        assertEquals(key, uploadRequest.key());
        assertEquals(imageBytes.length, uploadRequest.contentLength());
        assertEquals("image/webp", uploadRequest.contentType());
    }

    @Test
    void uploadProfilePicture_shouldThrowIllegalStateException_whenFileReadingFails()
            throws IOException {

        UUID  userId = UUID.randomUUID();

        MultipartFile file = mock(MultipartFile.class);

        IOException ioException = new IOException("File reading failed");


        when(file.isEmpty()).thenReturn(false);
        when(file.getSize()).thenReturn(100L);
        when(file.getBytes()).thenThrow(ioException);

        UncheckedIOException exception = assertThrows(
                UncheckedIOException.class,
                () -> profilePictureService.uploadProfilePicture(userId, file)
        );

        assertEquals("Unable to read profile picture", exception.getMessage());
        assertSame(ioException, exception.getCause());

        verify(file).getBytes();
        verifyNoInteractions(tika, s3StorageService);
    }
}