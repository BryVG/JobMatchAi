package com.jobmatch.api.notification;

import com.jobmatch.api.common.exception.ResourceNotFoundException;
import com.jobmatch.api.matching.MatchResult;
import com.jobmatch.api.matching.MatchResultRepository;
import com.jobmatch.api.user.User;
import com.jobmatch.api.user.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final UserRepository userRepository;
    private final MatchResultRepository matchResultRepository;

    @Autowired
    public NotificationService(NotificationRepository notificationRepository,
                               UserRepository userRepository,
                               MatchResultRepository matchResultRepository) {
        this.notificationRepository = notificationRepository;
        this.userRepository = userRepository;
        this.matchResultRepository = matchResultRepository;
    }

    @Transactional
    public NotificationResponseDTO createNotification(NotificationRequestDTO dto) {
        User user = userRepository.findById(dto.getUserId())
                .orElseThrow(() -> new ResourceNotFoundException("Usuário não encontrado com ID: " + dto.getUserId()));
        MatchResult matchResult = matchResultRepository.findById(dto.getMatchResultId())
                .orElseThrow(() -> new ResourceNotFoundException("Match não encontrado com ID: " + dto.getMatchResultId()));

        Notification notification = new Notification();
        notification.setUser(user);
        notification.setMatchResult(matchResult);
        notification.setType(dto.getType());
        notification.setStatus(NotificationStatus.PENDING);

        Notification saved = notificationRepository.save(notification);
        return toDto(saved);
    }

    public List<NotificationResponseDTO> listByUserId(UUID userId) {
        if (!userRepository.existsById(userId)) {
            throw new ResourceNotFoundException("Usuário não encontrado com ID: " + userId);
        }
        List<Notification> notifications = notificationRepository.findByUserId(userId);
        
        return notifications.stream().map(this::toDto).toList();
    }

    private NotificationResponseDTO toDto(Notification notification) {
        return new NotificationResponseDTO(
                notification.getId(),
                notification.getUser().getId(),
                notification.getMatchResult().getId(),
                notification.getType(),
                notification.getStatus(),
                notification.getSentAt(),
                notification.getCreatedAt()
        );
    }
}