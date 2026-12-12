package com.example.Task_Management;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class HealthEndpointTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void healthEndpointReturnsUp() throws Exception {
        mockMvc.perform(get("/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
    }

    @Test
    void getAllTasksReturnsOk() throws Exception {
        mockMvc.perform(get("/tasks/all"))
                .andExpect(status().isOk());
    }

    @Test
    void unknownTaskIdReturnsErrorJson() throws Exception {
        mockMvc.perform(get("/tasks/999999"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.path").value("/tasks/999999"));
    }
}
