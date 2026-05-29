package com.email.emailAssistantProject.Entity;

import lombok.Getter;
import lombok.Setter;

import java.util.List;
@Getter
@Setter
public class EmailSummaryResponse {

    private String summary;
    private List<String> action_items;
    private String priority;
    private String deadline_mentioned;
}