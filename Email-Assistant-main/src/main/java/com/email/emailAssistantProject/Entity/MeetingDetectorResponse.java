package com.email.emailAssistantProject.Entity;

import lombok.Getter;
import lombok.Setter;

import java.util.List;

    @Getter
    @Setter
    public class MeetingDetectorResponse {
        private boolean meeting_detected;
        private String meeting_date;
        private String meeting_time;
        private String agenda;
        private List<String> participants;
        private String calendar_event_title;
        private String reminder_suggestion;
    }
