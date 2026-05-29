package com.email.emailAssistantProject.Controller;

import com.email.emailAssistantProject.Entity.*;
import com.email.emailAssistantProject.Service.EmailService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/email")
@CrossOrigin("*")
public class EmailController {

    @Autowired
    EmailService emailService;

    @PostMapping("/reply")
    public ResponseEntity<String> sendEmail(@RequestBody EmailRequest emailRequest) {
        String response = emailService.generateEmail(emailRequest);
        return ResponseEntity.ok(response);
    }


    @PostMapping("/summarize")
    public ResponseEntity<EmailSummaryResponse> summarizeEmail(@RequestBody EmailRequest request) throws Exception {
        EmailSummaryResponse response = emailService.summarizeEmail(request);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/analyzethread")
    public ResponseEntity<EmailThreadResponse> analyzeThread(@RequestBody ThreadRequest request) throws Exception {
        EmailThreadResponse response = emailService.analyzeThread(request);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/detect-meeting")
    public ResponseEntity<MeetingDetectorResponse> detectMeeting(@RequestBody MeetingRequest request) throws Exception {
        MeetingDetectorResponse response = emailService.detectMeeting(request);
        return ResponseEntity.ok(response);
    }
}


