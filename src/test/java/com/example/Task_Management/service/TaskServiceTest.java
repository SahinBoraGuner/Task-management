package com.example.Task_Management.service;

import com.example.Task_Management.dto.TaskDto;
import com.example.Task_Management.entity.Task;
import com.example.Task_Management.entity.TaskStatus;
import com.example.Task_Management.entity.User;
import com.example.Task_Management.entity.UserType;
import com.example.Task_Management.repository.TaskRepo;
import com.example.Task_Management.repository.UserRepo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Date;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;


@ExtendWith(MockitoExtension.class)
class TaskServiceTest {

    @Mock
    private TaskRepo taskRepo;

    @Mock
    private UserRepo userRepo;

    @InjectMocks
    private TaskService taskService;

    private User user;
    private Task task;
    private Date dueDate;

    @BeforeEach
    void setUp() {
        dueDate = new Date();
        user = new User(1, "Bora", "bora@example.com", UserType.USER);
        task = new Task(10, "Old title", "old desc", dueDate, TaskStatus.PENDING, user);
    }

    @Test
    void findTaskById_returnsTask_whenItExists() {
        // given
        when(taskRepo.findById(Integer.valueOf(10)))
                .thenReturn(Optional.of(task));

        // when
        Task result = taskService.findTaskById(10);

        // then
        assertSame(task, result);
    }

    @Test
    void findTaskById_throwsException_whenTaskDoesNotExist() {
        // given
        when(taskRepo.findById(Integer.valueOf(99)))
                .thenReturn(Optional.empty());

        // when
        RuntimeException ex = assertThrows(RuntimeException.class, () -> taskService.findTaskById(99));

        // then
        assertEquals("Aradığınız görev bulunamadı.", ex.getMessage());
    }

    @Test
    void findAllTasks_returnsAllTasksFromRepository() {
        // given
        when(taskRepo.findAll())
                .thenReturn(List.of(task));

        // when
        List<Task> result = taskService.findAllTasks();

        // then
        assertEquals(1, result.size());
        assertSame(task, result.get(0));
    }

    @Test
    void findAllTasksByDescription_addsWildcardForPrefixSearch() {
        // given
        when(taskRepo.findTaskByDescription("old%"))
                .thenReturn(List.of(task));

        // when
        List<Task> result = taskService.findAllTasksByDescription("old");

        // then
        assertEquals(List.of(task), result);
        verify(taskRepo)
                .findTaskByDescription("old%");
    }

    @Test
    void findAllTasksByTitle_addsWildcardForPrefixSearch() {
        // given
        when(taskRepo.findTaskByTitle("Old%"))
                .thenReturn(List.of(task));

        // when
        List<Task> result = taskService.findAllTasksByTitle("Old");

        // then
        assertEquals(List.of(task), result);
        verify(taskRepo)
                .findTaskByTitle("Old%");
    }

    @Test
    void addTask_copiesDtoFieldsLinksUserAndSaves() {
        // given
        when(userRepo.findById(1))
                .thenReturn(user);
        TaskDto taskDto = TaskDto.builder()
                .userId(1)
                .title("New task")
                .description("new desc")
                .dueDate(dueDate)
                .status(TaskStatus.IN_PROGRESS)
                .build();

        // when
        Task result = taskService.addTask(taskDto);

        // then
        ArgumentCaptor<Task> saved = ArgumentCaptor.forClass(Task.class);
        verify(taskRepo).save(saved.capture());
        assertSame(result, saved.getValue());
        assertEquals("New task", result.getTitle());
        assertEquals("new desc", result.getDescription());
        assertEquals(dueDate, result.getDueDate());
        assertEquals(TaskStatus.IN_PROGRESS, result.getStatus());
        assertSame(user, result.getUser());
    }

    @Test
    void deleteTaskById_deletesThroughRepository() {
        // given
        int taskId = 10;

        // when
        taskService.deleteTaskById(taskId);

        // then
        verify(taskRepo)
                .deleteById(taskId);
    }

    @Test
    void updateTask_updatesFieldsAndSaves_whenTaskExists() {
        // given
        when(taskRepo.findById(10))
                .thenReturn(task);
        TaskDto taskDto = TaskDto.builder()
                .id(10)
                .title("New title")
                .description("new desc")
                .dueDate(dueDate)
                .status(TaskStatus.COMPLETED)
                .build();

        // when
        Task result = taskService.updateTask(taskDto);

        // then
        verify(taskRepo).save(task);
        assertEquals("New title", result.getTitle());
        assertEquals("new desc", result.getDescription());
        assertEquals(TaskStatus.COMPLETED, result.getStatus());
        assertSame(user, result.getUser());
    }

    @Test
    void updateTask_doesNotSave_whenTaskDoesNotExist() {
        // given
        when(taskRepo.findById(99))
                .thenReturn(null);
        TaskDto taskDto = TaskDto.builder()
                .id(99)
                .title("x")
                .build();

        // when
        assertThrows(NullPointerException.class, () -> taskService.updateTask(taskDto));

        // then
        verify(taskRepo, never())
                .save(any());
    }
}
