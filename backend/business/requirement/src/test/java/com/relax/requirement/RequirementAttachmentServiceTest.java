package com.relax.requirement;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.relax.common.oss.service.FileStorageService;
import com.relax.requirement.domain.entity.RequirementAttachmentDO;
import com.relax.requirement.mapper.RequirementAttachmentMapper;
import com.relax.requirement.service.*;
import io.minio.*;
import org.junit.jupiter.api.*;
import org.springframework.mock.web.MockMultipartFile;

class RequirementAttachmentServiceTest {
    FileStorageService storage;
    MinioClient minio;
    RequirementAttachmentMapper files;
    RequirementService requirements;
    RequirementAttachmentService service;

    @BeforeEach
    void setup() {
        storage = mock(FileStorageService.class);
        minio = mock(MinioClient.class);
        files = mock(RequirementAttachmentMapper.class);
        requirements = mock(RequirementService.class);
        service = new RequirementAttachmentService(storage, minio, files, requirements);
    }

    @Test
    void rejectsExecutableOrSpoofedImageBeforeUploading() {
        assertThrows(
                RequirementException.class,
                () -> service.upload(
                        new MockMultipartFile("file", "image.png", "image/png", "not an image".getBytes()), false));
        assertThrows(
                RequirementException.class,
                () -> service.upload(
                        new MockMultipartFile("file", "script.html", "text/html", "<script/>".getBytes()), false));
        verifyNoInteractions(minio, storage, files);
    }

    @Test
    void rejectsPublicBucketWithoutUploading() throws Exception {
        when(minio.bucketExists(any())).thenReturn(true);
        when(minio.getBucketPolicy(any())).thenReturn("{public-policy}");
        var error = assertThrows(
                RequirementException.class,
                () -> service.upload(
                        new MockMultipartFile("file", "text.txt", "text/plain", "text".getBytes()), false));
        assertEquals(503, error.getStatus());
        verifyNoInteractions(storage, files);
    }

    @Test
    void checksRequirementAccessBeforeLookingUpFile() {
        doThrow(new RequirementException(403, "无权访问")).when(requirements).readable(1L, false);
        assertThrows(RequirementException.class, () -> service.download(1L, 2L, false));
        verifyNoInteractions(files, minio, storage);
    }

    @Test
    void fileFromAnotherRequirementCannotBeDownloaded() {
        var file = new RequirementAttachmentDO();
        file.setRequirementId(9L);
        when(files.selectById(2L)).thenReturn(file);
        assertEquals(
                404,
                assertThrows(RequirementException.class, () -> service.download(1L, 2L, false))
                        .getStatus());
        verifyNoInteractions(minio, storage);
    }

    @Test
    void readOnlyAdministratorCannotUploadThroughManagementEndpoint() {
        var authentication = new org.springframework.security.authentication.UsernamePasswordAuthenticationToken(
                "reader",
                null,
                java.util.List.of(
                        new org.springframework.security.core.authority.SimpleGrantedAuthority("admin:access"),
                        new org.springframework.security.core.authority.SimpleGrantedAuthority("requirement:read")));
        org.springframework.security.core.context.SecurityContextHolder.getContext()
                .setAuthentication(authentication);
        try {
            assertEquals(
                    403,
                    assertThrows(
                                    RequirementException.class,
                                    () -> service.upload(
                                            new MockMultipartFile("file", "test.txt", "text/plain", "test".getBytes()),
                                            true))
                            .getStatus());
            verifyNoInteractions(minio, storage, files);
        } finally {
            org.springframework.security.core.context.SecurityContextHolder.clearContext();
        }
    }
}
