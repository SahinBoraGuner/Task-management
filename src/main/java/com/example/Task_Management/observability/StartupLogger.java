package com.example.Task_Management.observability;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * Logs the student name/ID when the application is ready, so it is visible in Loki/Grafana.
 */
@Slf4j
@Component
public class StartupLogger {

    @Value("${app.student.name}")
    private String studentName;

    @Value("${app.student.id}")
    private String studentId;

    @EventListener(ApplicationReadyEvent.class)
    public void onReady() {
        if ("unknown".equals(studentName) || "unknown".equals(studentId)) {
            log.warn("STUDENT_NAME / STUDENT_ID environment variables are not set");
        }
        log.info("Task Management API is ready. Student: {} ({})", studentName, studentId);
    }
}
