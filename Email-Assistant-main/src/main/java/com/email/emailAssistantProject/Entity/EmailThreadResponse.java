package com.email.emailAssistantProject.Entity;

import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
public class EmailThreadResponse {


        private String thread_summary;
        private String next_action_owner;
        private List<String> unresolved_issues;
        private String relationship_tone;
        private String urgency_level;
        private String suggested_next_step;

        // getters setters
    }

