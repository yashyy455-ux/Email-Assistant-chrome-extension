package com.email.emailAssistantProject.Service;

import com.email.emailAssistantProject.Entity.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.api.client.googleapis.javanet.GoogleNetHttpTransport;
import com.google.api.client.json.gson.GsonFactory;
import com.google.api.client.util.DateTime;
import com.google.api.services.calendar.Calendar;
import com.google.api.services.calendar.model.Event;
import com.google.api.services.calendar.model.EventDateTime;
import com.google.api.services.calendar.model.EventReminder;
import com.google.auth.http.HttpCredentialsAdapter;
import com.google.auth.oauth2.AccessToken;
import com.google.auth.oauth2.GoogleCredentials;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;

import java.util.Arrays;

@Service
public class EmailService {

    private final ChatClient chatClient;

    public EmailService(ChatClient chatClient) {
        this.chatClient = chatClient;
    }

    public String generateEmail(EmailRequest emailRequest) {
        return chatClient.prompt()
                .user(buildPrompt(emailRequest))
                .call()
                .content();

    }


    public EmailSummaryResponse summarizeEmail(EmailRequest emailRequest) throws Exception {

        String aiResponse = chatClient.prompt()
                .user(buildSummarizePrompt(emailRequest))
                .call()
                .content();

        ObjectMapper objectMapper = new ObjectMapper();
        return objectMapper.readValue(aiResponse, EmailSummaryResponse.class);
    }


    private String buildPrompt(EmailRequest emailRequest) {
        StringBuilder prompt = new StringBuilder();

        prompt.append("Generate a professional email reply for the following email content. ")
                .append("Only return the email body once, no extra explanation, no repetition. ")
                .append("Do not repeat the email body. ");

        if (emailRequest.getTone() != null && !emailRequest.getTone().isEmpty()) {
            prompt.append("Use a ").append(emailRequest.getTone()).append(" tone. ");
        }

        if (emailRequest.getLanguage() != null && !emailRequest.getLanguage().isEmpty()) {
            prompt.append("Reply strictly in ").append(emailRequest.getLanguage()).append(" language only. ");
        }

        if (emailRequest.getLength() != null && !emailRequest.getLength().isEmpty()) {
            switch (emailRequest.getLength().toLowerCase()) {
                case "shortest":
                    prompt.append("Reply in maximum 2-3 sentences only. Be extremely brief and direct. ");
                    break;
                case "short":
                    prompt.append("Reply in maximum 4-5 sentences only. ");
                    break;
                case "medium":
                    prompt.append("Reply in 1-2 paragraphs. ");
                    break;
                case "long":
                    prompt.append("Reply in detail with multiple paragraphs. ");
                    break;
                default:
                    prompt.append("Keep the reply concise. ");
            }
        }

        prompt.append("\nOriginal email: ").append(emailRequest.getEmail());
        return prompt.toString();
    }

    private String buildSummarizePrompt(EmailRequest emailRequest) {
        return "Summarize the following email in 2-3 lines. " +
                "Extract action items as plain strings without numbering or bullet points. " +
                "Return ONLY this exact JSON, no extra text, no markdown, no numbering: " +
                "{\"summary\": \"string\", \"action_items\": [\"string\", \"string\"], \"priority\": \"high/medium/low\", \"deadline_mentioned\": \"yes/no\"}" +
                "\n\nEmail: " + emailRequest.getEmail();
    }


    public EmailThreadResponse analyzeThread(ThreadRequest request) throws Exception {

        // Build conversation string from all emails
        StringBuilder thread = new StringBuilder();
        for (ThreadEmail email : request.getEmails()) {
            thread.append("From: ").append(email.getSender()).append("\n");
            thread.append("Message: ").append(email.getContent()).append("\n\n");
        }

        String prompt = "Analyze the following email thread carefully. " +
                "Return ONLY this exact JSON, no extra text, no markdown: " +
                "{\"thread_summary\": \"string\", " +
                "\"next_action_owner\": \"string\", " +
                "\"unresolved_issues\": [\"string\"], " +
                "\"relationship_tone\": \"string\", " +
                "\"urgency_level\": \"high/medium/low\", " +
                "\"suggested_next_step\": \"string\"}" +
                "\n\nEmail Thread:\n" + thread.toString();

        String aiResponse = chatClient.prompt()
                .system("You are an expert email thread analyst. Always respond in valid JSON only.")
                .user(prompt)
                .call()
                .content();

        aiResponse = aiResponse.trim()
                .replace("```json", "")
                .replace("```", "")
                .trim();

        return new ObjectMapper().readValue(aiResponse, EmailThreadResponse.class);
    }


    public MeetingDetectorResponse detectMeeting(MeetingRequest request) throws Exception {

        String prompt = "Analyze the following email and detect if a meeting is being requested or scheduled. " +
                "Extract all meeting details if present. " +
                "Return ONLY this exact JSON, no extra text, no markdown: " +
                "{" +
                "\"meeting_detected\": true/false, " +
                "\"meeting_date\": \"yyyy-MM-dd or null\", " +
                "\"meeting_time\": \"HH:mm or null\", " +
                "\"agenda\": \"meeting agenda or null\", " +
                "\"participants\": [\"email or name\"], " +
                "\"calendar_event_title\": \"suggested title for calendar event\", " +
                "\"reminder_suggestion\": \"when to set reminder\"" +
                "}" +
                "\n\nEmail: " + request.getEmail();

        String aiResponse = chatClient.prompt()
                .system("You are an expert meeting detector. Analyze emails and extract meeting details accurately. Always respond in valid JSON only.")
                .user(prompt)
                .call()
                .content();

        aiResponse = aiResponse.trim()
                .replace("```json", "")
                .replace("```", "")
                .trim();

        MeetingDetectorResponse meetingData = new ObjectMapper()
                .readValue(aiResponse, MeetingDetectorResponse.class);

        // ✅ if meeting detected and token present → add to calendar
        if (meetingData.isMeeting_detected()
                && request.getAccessToken() != null
                && !request.getAccessToken().isEmpty()) {
            addToCalendar(request, meetingData);
        }

        return meetingData;
    }

    public void addToCalendar(MeetingRequest request, MeetingDetectorResponse meetingData) throws Exception {

        GoogleCredentials credentials = GoogleCredentials.create(
                new AccessToken(request.getAccessToken(), null)
        );

        Calendar calendarService = new Calendar.Builder(
                GoogleNetHttpTransport.newTrustedTransport(),
                GsonFactory.getDefaultInstance(),
                new HttpCredentialsAdapter(credentials))
                .setApplicationName("Email Assistant")
                .build();

        // Create event
        Event event = new Event()
                .setSummary(meetingData.getCalendar_event_title())
                .setDescription(meetingData.getAgenda());

        // Set start time
        DateTime startDateTime = new DateTime(
                meetingData.getMeeting_date() + "T" + meetingData.getMeeting_time() + ":00+05:30"
        );
        EventDateTime start = new EventDateTime()
                .setDateTime(startDateTime)
                .setTimeZone("Asia/Kolkata");
        event.setStart(start);

        // Set end time (1 hour after start)
        DateTime endDateTime = new DateTime(
                meetingData.getMeeting_date() + "T" + meetingData.getMeeting_time() + ":00+05:30"
        );
        EventDateTime end = new EventDateTime()
                .setDateTime(endDateTime)
                .setTimeZone("Asia/Kolkata");
        event.setEnd(end);

        // Set reminder — 30 minutes before
        EventReminder emailReminder = new EventReminder()
                .setMethod("email")
                .setMinutes(30);
        EventReminder popupReminder = new EventReminder()
                .setMethod("popup")
                .setMinutes(30);

        Event.Reminders reminders = new Event.Reminders()
                .setUseDefault(false)
                .setOverrides(Arrays.asList(emailReminder, popupReminder));
        event.setReminders(reminders);

        // Insert event
        calendarService.events().insert("primary", event).execute();
    }
}