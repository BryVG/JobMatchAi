package com.jobmatch.api.monitored;

import com.jobmatch.api.common.exception.ConflictException;
import com.jobmatch.api.source.JobSource;
import com.jobmatch.api.source.JobSourceRepository;
import com.jobmatch.api.source.JobSourceStatus;
import com.jobmatch.api.source.SourceType;
import com.jobmatch.api.user.User;
import com.jobmatch.api.user.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
class UserMonitoredSourceServiceConflictTest {

    @Autowired
    private UserMonitoredSourceService monitoredService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private JobSourceRepository jobSourceRepository;

    @Test
    void deveLancarConflictExceptionQuandoMonitoramentoJaExiste() {
        User userEntity = new User();
        userEntity.setName("Usuário Monitor");
        userEntity.setEmail("monitor@test.com");
        User savedUser = userRepository.save(userEntity);

        JobSource sourceEntity = new JobSource();
        sourceEntity.setName("Fonte Teste");
        sourceEntity.setBaseUrl("https://fonte.test.com");
        sourceEntity.setSourceType(SourceType.JOB_BOARD);
        sourceEntity.setStatus(JobSourceStatus.ACTIVE);
        JobSource savedSource = jobSourceRepository.save(sourceEntity);

        // Primeiro monitoramento
        monitoredService.registerMonitor(savedUser.getId(), savedSource.getId());

        // Segundo monitoramento com mesmo par deve lançar ConflictException
        ConflictException exception = assertThrows(ConflictException.class, () ->
                monitoredService.registerMonitor(savedUser.getId(), savedSource.getId()));

        assertTrue(exception.getMessage().contains("já monitora esta fonte"));
    }
}