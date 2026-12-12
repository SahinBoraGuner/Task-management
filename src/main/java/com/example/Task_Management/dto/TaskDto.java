package com.example.Task_Management.dto;


import com.example.Task_Management.entity.TaskStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;


@Data
@Builder
@NoArgsConstructor   // needed by Jackson and by existing "new TaskDto()" calls
@AllArgsConstructor  // needed by @Builder when a no-args constructor is present
public class TaskDto {

    /**
     * Holds the id of the task
     */
    private int id;

    private int userId;

    private String userName;

    private String title;

    private String description;

    private Date dueDate;

    private TaskStatus status;

}
