package com.jobmatch.api.job;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class JobSearchFilterDTO {

    private String title;
    private String company;
    private String location;
    private WorkMode workMode;
}