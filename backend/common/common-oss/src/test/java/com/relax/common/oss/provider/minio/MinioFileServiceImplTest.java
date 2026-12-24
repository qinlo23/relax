package com.relax.common.oss.provider.minio;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.relax.common.oss.StorageProperties;
import io.minio.*;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

class MinioFileServiceImplTest {
    @Test
    void uploadAndDeleteUseRequestedBucketAndKey() throws Exception {
        MinioClient client = mock(MinioClient.class);
        var service = new MinioFileServiceImpl(client, new StorageProperties());
        String key = service.upload(new MockMultipartFile("file", "photo.png", "image/png", new byte[] {1}), "images");
        assertTrue(key.matches("\\d{4}/\\d{2}/\\d{2}/[a-f0-9-]+\\.png"));
        verify(client)
                .putObject(argThat(
                        args -> args.bucket().equals("images") && args.object().equals(key)));
        service.delete("images", key);
        verify(client)
                .removeObject(argThat(
                        args -> args.bucket().equals("images") && args.object().equals(key)));
    }

    @Test
    void signingUsesRequestedExpiryAndWrapsFailures() throws Exception {
        MinioClient client = mock(MinioClient.class);
        var service = new MinioFileServiceImpl(client, new StorageProperties());
        when(client.getPresignedObjectUrl(any())).thenReturn("signed");
        assertEquals("signed", service.getUrl("images", "key"));
        verify(client).getPresignedObjectUrl(argThat(args -> args.expiry() == 3600));
        service.getUrl("images", "key", 604800);
        verify(client).getPresignedObjectUrl(argThat(args -> args.expiry() == 604800));
        when(client.getPresignedObjectUrl(any())).thenThrow(new RuntimeException("failure"));
        assertThrows(RuntimeException.class, () -> service.getUrl("images", "key"));
    }
}
