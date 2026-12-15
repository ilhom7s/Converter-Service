package com.file.converter.ServiceTests;

import com.file.converter.entity.OutBoxMessage;
import com.file.converter.repository.OutBoxMessageRepository;
import com.file.converter.services.Converter;
import com.file.converter.services.FileService;
import com.file.converter.services.MinioService;
import org.apache.tika.Tika;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import java.nio.charset.StandardCharsets;
import java.util.List;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.eq;

@ExtendWith(MockitoExtension.class)
public class FileServiceTest {
    @Mock
    private MinioService minioService;
    @Mock
    private Converter converters;
    @Mock
    private OutBoxMessageRepository outBoxMessageRepository;
    @Mock
    private Tika tika;
    private FileService fileService;
    private byte[] content;
    @BeforeEach
    void setUp(){
        fileService = new FileService(minioService,List.of(converters),outBoxMessageRepository,tika);
        content = "content".getBytes(StandardCharsets.UTF_8);
    }

    @Test
    void convertFile(){
        byte[] convertedPdf = "content".getBytes(StandardCharsets.UTF_8);
        when(tika.detect(content,"java.txt")).thenReturn("text/plain");
        when(minioService.downloadFile("java.txt")).thenReturn(content);
        when(converters.supportsFile("text/plain")).thenReturn(true);
        when(converters.convert(content)).thenReturn(convertedPdf);
        fileService.convertFile("java.txt","uuid-7");
        verify(minioService,times(1)).uploadFile(any(String.class),eq(convertedPdf));
        ArgumentCaptor<OutBoxMessage> captor = ArgumentCaptor.forClass(OutBoxMessage.class);
        verify(outBoxMessageRepository,times(1)).save(captor.capture());
        assertThat(captor.getValue().getPublishAt()).isNotNull();

    }
    @Test
    void throwExceptionNotConvertType(){
        String fileName = "java.svg";
        when(minioService.downloadFile(fileName)).thenReturn(content);
        when(tika.detect(content,fileName)).thenReturn("application/svg");
        assertThatThrownBy(()->fileService.convertFile(fileName,"uuid7")).isInstanceOf(IllegalArgumentException.class);
        verify(converters,times(1)).supportsFile(any(String.class));
        verify(converters,never()).convert(content);
    }
    @Test
    void dbErrorWhileSavingFile(){
        String fileToConvertName = "java.txt";
        byte[] converted = "converted".getBytes(StandardCharsets.UTF_8);
        when(minioService.downloadFile(fileToConvertName)).thenReturn(content);
        when(tika.detect(content,fileToConvertName)).thenReturn("text/plain");
        when(converters.supportsFile("text/plain")).thenReturn(true);
        when(converters.convert(content)).thenReturn(converted);
        RuntimeException dbError = new RuntimeException();
        when(outBoxMessageRepository.save(any(OutBoxMessage.class))).thenThrow(dbError);
        assertThatThrownBy(()->fileService.convertFile(fileToConvertName,"uuid-7")).isInstanceOf(RuntimeException.class);
        verify(minioService,times(1)).removeFile(any(String.class));
    }
}
