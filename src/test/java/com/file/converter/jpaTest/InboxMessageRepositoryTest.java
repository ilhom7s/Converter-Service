package com.file.converter.jpaTest;

import com.file.converter.constants.Constants;
import com.file.converter.entity.InboxMessage;
import com.file.converter.repository.ConsumerInboxRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import java.util.List;
import static org.junit.jupiter.api.Assertions.assertEquals;

@DataJpaTest
@Testcontainers
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
public class InboxMessageRepositoryTest {
    @Autowired
    private ConsumerInboxRepository inboxMessageRepository;
    @Container
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:16");

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry){
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
        registry.add("spring.jpa.hibernate.ddl-auto", () -> "create-drop");
    }

    @Test
    void findProceedFalse(){
        InboxMessage inboxMessage = new InboxMessage();
        inboxMessage.setTopic("convert-topic");
        inboxMessage.setMessageId("parttion-1-topic-convert");
        inboxMessage.setPayLoad("file.pdf");
        inboxMessageRepository.save(inboxMessage);
        assertEquals(List.of(inboxMessage),inboxMessageRepository.findByProceedFalseAndRetryCountLessThan(Constants.MAX_RETRY_CONSUMER,Constants.PAGEABLE));
    }
    @Test
    void existByMessageId(){
        InboxMessage inboxMessage = new InboxMessage();
        inboxMessage.setTopic("convert-topic");
        inboxMessage.setMessageId("parttion-1-topic-convert");
        inboxMessage.setPayLoad("file.pdf");
        inboxMessageRepository.save(inboxMessage);
        assertEquals(true,inboxMessageRepository.existsByMessageId(("parttion-1-topic-convert")));
    }
}
