package com.jobmatch.api.monitored;

import com.jobmatch.api.common.exception.ConflictException;
import com.jobmatch.api.common.exception.ResourceNotFoundException;
import com.jobmatch.api.user.User;
import com.jobmatch.api.user.UserRepository;
import com.jobmatch.api.source.JobSource;
import com.jobmatch.api.source.JobSourceRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class UserMonitoredSourceService {

    private final UserMonitoredSourceRepository monitoredRepository;
    private final UserRepository userRepository;
    private final JobSourceRepository jobSourceRepository;

    public UserMonitoredSourceService(UserMonitoredSourceRepository monitoredRepository,
                                      UserRepository userRepository,
                                      JobSourceRepository jobSourceRepository) {
        this.monitoredRepository = monitoredRepository;
        this.userRepository = userRepository;
        this.jobSourceRepository = jobSourceRepository;
    }

    @Transactional
    public UserMonitoredSource registerMonitor(UUID userId, UUID sourceId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Usuário não encontrado com ID: " + userId));
        JobSource source = jobSourceRepository.findById(sourceId)
                .orElseThrow(() -> new ResourceNotFoundException("Fonte não encontrada com ID: " + sourceId));

        if (monitoredRepository.existsByUserIdAndSourceId(userId, sourceId)) {
            throw new ConflictException("Usuário já monitora esta fonte");
        }

        UserMonitoredSource monitored = new UserMonitoredSource();
        monitored.setUser(user);
        monitored.setSource(source);
        return monitoredRepository.save(monitored);
    }

    public List<UserMonitoredSource> listByUserId(UUID userId) {
        return monitoredRepository.findByUserId(userId);
    }
}