package com.file.converter.ServiceTests;

import com.file.converter.exceptions.FailedException;
import com.file.converter.services.MinioService;
import io.minio.MinioClient;
import io.minio.GetObjectArgs;
import io.minio.PutObjectArgs;
import io.minio.GetObjectResponse;
import io.minio.errors.ErrorResponseException;
import io.minio.messages.ErrorResponse;
import okhttp3.Headers;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.mock;


@ExtendWith(MockitoExtension.class)
public class MinioServiceTest {
    @Mock
    private MinioClient minioClient;
    @InjectMocks
    private MinioService minioService;
    @Test
    void downloadFile() throws Exception{
        ReflectionTestUtils.setField(minioService, "minioBucket", "test-bucket");
        byte[] content = {1, 2, 3};
        GetObjectResponse response = new GetObjectResponse(
                Headers.of(), "test-bucket", null, "file.txt", new ByteArrayInputStream(content));
        when(minioClient.getObject(any(GetObjectArgs.class))).thenReturn(response);
        byte[] result = minioService.downloadFile("file.txt");
        assertArrayEquals(content,result);
    }
    @Test
    void downloadFileThrowsIllegalArgumentException()throws Exception{
        ReflectionTestUtils.setField(minioService, "minioBucket", "test-bucket");
        ErrorResponse errorResponse = mock(ErrorResponse.class);
        when(errorResponse.code()).thenReturn("NoSuchKey");
        ErrorResponseException exception = new ErrorResponseException(errorResponse,null,null);
        when(minioClient.getObject(any(GetObjectArgs.class))).thenThrow(exception);
        assertThatThrownBy(()->minioService.downloadFile("java.txt")).isInstanceOf(IllegalArgumentException.class);
        verify(minioClient,times(1)).getObject(any(GetObjectArgs.class));
    }
    @Test
    void uploadFileThrowsException() throws Exception{
        ReflectionTestUtils.setField(minioService, "minioBucket", "test-bucket");
        byte[] content = "content".getBytes(StandardCharsets.UTF_8);
        ErrorResponse errorResponse = mock(ErrorResponse.class);
        when(errorResponse.code()).thenReturn("Hello");
        ErrorResponseException exception = new ErrorResponseException(errorResponse,null,null);
        when(minioClient.putObject(any(PutObjectArgs.class))).thenThrow(exception);
        assertThatThrownBy(()->minioService.uploadFile("java.pdf",content)).isInstanceOf(FailedException.class);
        verify(minioClient,times(1)).putObject(any(PutObjectArgs.class));

    }
    @Test
    void uploadFileSuccess() throws Exception{
        ReflectionTestUtils.setField(minioService, "minioBucket", "test-bucket");
        byte[] content = "content".getBytes(StandardCharsets.UTF_8);
        minioService.uploadFile("java.pdf",content);
        ArgumentCaptor<PutObjectArgs> argumentCaptor = ArgumentCaptor.forClass(PutObjectArgs.class);
        verify(minioClient,times(1)).putObject(argumentCaptor.capture());
        PutObjectArgs args = argumentCaptor.getValue();
        assertEquals("java.pdf",args.object());
        assertEquals("test-bucket",args.bucket());
        assertArrayEquals(content,args.stream().readAllBytes());
    }

}
