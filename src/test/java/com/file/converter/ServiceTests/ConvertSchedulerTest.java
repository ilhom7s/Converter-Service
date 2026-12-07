package com.file.converter.ServiceTests;

import com.file.converter.constants.Constants;
import com.file.converter.entity.InboxMessage;
import com.file.converter.entity.OutBoxMessage;
import com.file.converter.exceptions.FailedException;
import com.file.converter.repository.ConsumerInboxRepository;
import com.file.converter.repository.OutBoxMessageRepository;
import com.file.converter.services.FileService;
import com.file.converter.services.scheduler.ConvertScheduler;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.test.util.ReflectionTestUtils;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.any;

@ExtendWith(MockitoExtension.class)
public class ConvertSchedulerTest {
    @Mock
    private FileService fileService;
    @Mock
    private ConsumerInboxRepository consumerInboxRepository;
    @Mock
    private OutBoxMessageRepository outBoxMessageRepository;
    @Mock
    private KafkaTemplate<String,String>kafkaTemplate;
    @InjectMocks
    private ConvertScheduler convertScheduler;

    @Test
    void handleEventToConvertTest(){

        var inboxMessage = createInbox();
        when(consumerInboxRepository.findByProceedFalseAndRetryCountLessThan(Constants.MAX_RETRY_CONSUMER,Constants.PAGEABLE))
                .thenReturn(List.of(inboxMessage));
        convertScheduler.handleEventToConvert();
        verify(consumerInboxRepository,times(1)).save(any(InboxMessage.class));
        verify(consumerInboxRepository,times(1)).findByProceedFalseAndRetryCountLessThan(Constants.MAX_RETRY_CONSUMER,Constants.PAGEABLE);
    }
    @Test
    void handleEventToConvertTestThrowsFailed(){
        var inboxMessage = createInbox();
        when(consumerInboxRepository.findByProceedFalseAndRetryCountLessThan(Constants.MAX_RETRY_CONSUMER,Constants.PAGEABLE))
                .thenReturn(List.of(inboxMessage));
        FailedException exception = new FailedException(null,null);
        doThrow(exception).when(fileService).convertFile("java.txt","uuid-7");
        convertScheduler.handleEventToConvert();
        verify(consumerInboxRepository,times(1)).findByProceedFalseAndRetryCountLessThan(Constants.MAX_RETRY_CONSUMER,Constants.PAGEABLE);
        verify(fileService,times(1)).convertFile("java.txt","uuid7");
        ArgumentCaptor<InboxMessage> argumentCaptor = ArgumentCaptor.forClass(InboxMessage.class);
        verify(consumerInboxRepository,times(1)).save(argumentCaptor.capture());
        assertEquals(1,argumentCaptor.getValue().getRetryCount());
    }
    @Test
    void handleEventToSendSuccess(){
        ReflectionTestUtils.setField(convertScheduler,"convertSuccessTopic","convert-success-event");
        var outBoxMessage = createOutBox();
        when(outBoxMessageRepository.findBySentFalseAndRetryCountLessThan(Constants.MAX_RETRY_CONSUMER,Constants.PAGEABLE))
                .thenReturn(List.of(outBoxMessage));
        when(kafkaTemplate.send(any(String.class),any(String.class),any(String.class))).thenReturn(CompletableFuture.completedFuture(null));
        convertScheduler.handleEventToSend();
        ArgumentCaptor<OutBoxMessage> captor = ArgumentCaptor.forClass(OutBoxMessage.class);
        verify(outBoxMessageRepository,times(1)).save(captor.capture());
        assertTrue(captor.getValue().isSent());
    }
    @Test
    void handleEventToSendFailed(){
        ReflectionTestUtils.setField(convertScheduler,"convertSuccessTopic","convert-success-event");
        var outBoxMessage = createOutBox();
        when(outBoxMessageRepository.findBySentFalseAndRetryCountLessThan(Constants.MAX_RETRY_CONSUMER,Constants.PAGEABLE))
                .thenReturn(List.of(outBoxMessage));
        when(kafkaTemplate.send(any(String.class),any(String.class),any(String.class))).thenReturn(CompletableFuture.failedFuture(new RuntimeException()));
        convertScheduler.handleEventToSend();
        ArgumentCaptor<OutBoxMessage> captor = ArgumentCaptor.forClass(OutBoxMessage.class);
        verify(outBoxMessageRepository,times(1)).save(captor.capture());
        verify(outBoxMessageRepository,times(1)).findBySentFalseAndRetryCountLessThan(Constants.MAX_RETRY_CONSUMER,Constants.PAGEABLE);
        verify(kafkaTemplate,times(1)).send(any(String.class),any(String.class),any(String.class));
        assertEquals(false,captor.getValue().isSent());
        assertEquals(1,captor.getValue().getRetryCount());


    }

    private InboxMessage createInbox(){
        InboxMessage inboxMessage = new InboxMessage();
        inboxMessage.setPayLoad("java.txt");
        inboxMessage.setMessageId("create-topic");
        inboxMessage.setTopic("convert-topic");
        return inboxMessage;
    }
    private OutBoxMessage createOutBox(){
        OutBoxMessage outBoxMessage = new OutBoxMessage();
        outBoxMessage.setUserId(1L);
        outBoxMessage.setPayLoad("java.pdf");
        return outBoxMessage;

    }
}
