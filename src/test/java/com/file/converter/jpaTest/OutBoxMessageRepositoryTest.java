package com.file.converter.jpaTest;

import com.file.converter.constants.Constants;
import com.file.converter.entity.OutBoxMessage;
import com.file.converter.repository.OutBoxMessageRepository;
import org.junit.jupiter.api.Test;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.junit.jupiter.Container;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import java.util.List;
import static org.junit.jupiter.api.Assertions.assertEquals;

@Testcontainers
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
public class OutBoxMessageRepositoryTest {
    @Container
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:16");

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
        registry.add("spring.jpa.hibernate.ddl-auto", () -> "create-drop");
    }

    @Autowired
    private OutBoxMessageRepository outBoxMessageRepository;

    @Test
    void findNotSent(){
        OutBoxMessage outBoxMessage = new OutBoxMessage();
        outBoxMessage.setUserId(1L);
        outBoxMessage.setPlayLoad("File.pdf");
        outBoxMessageRepository.save(outBoxMessage);
        assertEquals(List.of(outBoxMessage),outBoxMessageRepository.findBySentFalseAndRetryCountLessThan(Constants.MAX_RETRY_CONSUMER, Constants.PAGEABLE));
    }


}
