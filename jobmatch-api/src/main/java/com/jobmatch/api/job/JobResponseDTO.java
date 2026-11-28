
package com.jobmatch.api.job;

import java.time.LocalDateTime;
import java.util.UUID;

import lombok.Data;
import lombok.Builder;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class JobResponseDTO {

    private UUID id;
    private String title;
    private String company;
    private String description;
    private String location;
    private WorkMode workMode;
    private String applicationUrl;
    private UUID sourceId;
    private String sourceName;
    private String externalId;
    private LocalDateTime publishedAt;
    private LocalDateTime createdAt;
}
