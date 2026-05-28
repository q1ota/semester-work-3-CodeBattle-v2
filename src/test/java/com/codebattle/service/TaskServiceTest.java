package com.codebattle.service;

import com.codebattle.entity.Task;
import com.codebattle.entity.User;
import com.codebattle.entity.enums.Difficulty;
import com.codebattle.exception.NotFoundException;
import com.codebattle.repository.TaskRepository;
import com.codebattle.repository.TestCaseRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TaskServiceTest {

    @Mock TaskRepository taskRepo;
    @Mock TestCaseRepository testCaseRepo;
    @Mock ObjectMapper objectMapper;
    @InjectMocks TaskService taskService;

    private User author() {
        return User.builder().id(1L).username("admin").build();
    }

    @Test
    void findAll_returnsList() {
        Task t1 = Task.builder().id(1L).title("A").build();
        Task t2 = Task.builder().id(2L).title("B").build();
        when(taskRepo.findAll()).thenReturn(List.of(t1, t2));

        List<Task> result = taskService.findAll();

        assertThat(result).hasSize(2);
    }

    @Test
    void findAllWithTests_delegatesToRepo() {
        when(taskRepo.findAllWithTests()).thenReturn(List.of());

        taskService.findAllWithTests();

        verify(taskRepo).findAllWithTests();
    }

    @Test
    void findById_existing_returnsTask() {
        Task task = Task.builder().id(1L).title("Sum").build();
        when(taskRepo.findById(1L)).thenReturn(Optional.of(task));

        Task result = taskService.findById(1L);

        assertThat(result.getTitle()).isEqualTo("Sum");
    }

    @Test
    void findById_missing_throws() {
        when(taskRepo.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> taskService.findById(99L))
            .isInstanceOf(NotFoundException.class);
    }

    @Test
    void delete_callsRepository() {
        doNothing().when(taskRepo).deleteById(1L);

        taskService.delete(1L);

        verify(taskRepo).deleteById(1L);
    }

    @Test
    void create_noFile_savesTaskWithoutTests() throws Exception {
        Task saved = Task.builder().id(1L).title("Sum").difficulty(Difficulty.EASY)
            .timeLimit(3).memoryLimit(256).createdBy(author()).build();
        when(taskRepo.save(any(Task.class))).thenReturn(saved);

        Task result = taskService.create("Sum", "Add two numbers", "EASY", 3, 256, author(), null);

        assertThat(result.getId()).isEqualTo(1L);
        verify(testCaseRepo, never()).save(any());
    }

    @Test
    void update_noFile_updatesFields() throws Exception {
        Task existing = Task.builder().id(1L).title("Old").description("Old desc")
            .difficulty(Difficulty.EASY).timeLimit(3).memoryLimit(256).build();
        when(taskRepo.findById(1L)).thenReturn(Optional.of(existing));
        when(taskRepo.save(any(Task.class))).thenReturn(existing);

        Task result = taskService.update(1L, "New", "New desc", "HARD", 5, 512, null);

        assertThat(result.getTitle()).isEqualTo("New");
        assertThat(result.getDifficulty()).isEqualTo(Difficulty.HARD);
        assertThat(result.getTimeLimit()).isEqualTo(5);
    }

    @Test
    void searchTasks_delegatesToRepo() {
        Task t = Task.builder().id(1L).title("Sum").difficulty(Difficulty.EASY).build();
        when(taskRepo.searchTasks(Difficulty.EASY, "sum")).thenReturn(List.of(t));

        List<Task> result = taskService.searchTasks(Difficulty.EASY, "sum");

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getTitle()).isEqualTo("Sum");
        verify(taskRepo).searchTasks(Difficulty.EASY, "sum");
    }

    @Test
    void searchTasks_nullParams_delegatesToRepo() {
        when(taskRepo.searchTasks(null, null)).thenReturn(List.of());

        List<Task> result = taskService.searchTasks(null, null);

        assertThat(result).isEmpty();
    }
}
