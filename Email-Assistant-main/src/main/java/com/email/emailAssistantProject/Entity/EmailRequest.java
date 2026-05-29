package com.email.emailAssistantProject.Entity;

import lombok.Data;

@Data
public class EmailRequest {
    String email;
    String tone;
    String language;
    String length;
}
