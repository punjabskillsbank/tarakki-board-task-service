package com.tarakki.boardtask.controller;

import com.tarakki.boardtask.dto.TaskDTO;
import com.tarakki.boardtask.dto.TaskUpdateDTO;
import com.tarakki.boardtask.enums.BoardPermission;
import com.tarakki.boardtask.service.TaskService;
import com.tarakki.boardtask.entity.Task;
import com.tarakki.common.audit.annotation.Auditable;
import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/{boardId}/task")
@AllArgsConstructor
public class TaskController {
    private final TaskService taskService;

    @PreAuthorize("@access.hasBoardPermission(#boardId, '" + BoardPermission.Names.CAN_CREATE_TASK + "')")
    @PostMapping
    public ResponseEntity<TaskDTO> createTaskByBoardId(@Valid @RequestBody TaskDTO taskDTO, @PathVariable Long boardId) {
        TaskDTO result = taskService.createTaskByBoardId(taskDTO, boardId);
        return new ResponseEntity<>(result, HttpStatus.CREATED);
    }

    @PreAuthorize("@access.hasBoardPermission(#boardId, '" + BoardPermission.Names.CAN_READ_TASK + "')")
    @GetMapping
    public ResponseEntity<List<TaskDTO>> getTasksByBoardId(@PathVariable Long boardId) {
        List<TaskDTO> result = taskService.getTasksByBoardId(boardId);
        return new ResponseEntity<>(result, HttpStatus.OK);
    }

    @PreAuthorize("@access.hasBoardPermission(#boardId, '" + BoardPermission.Names.CAN_UPDATE_TASK + "')")
    @Auditable(eventName = "TASK_UPDATED", entityName = "TASK", entityClass = Task.class, entityIdArgSpel = "#taskId")
    @PatchMapping("/{taskId}")
    public ResponseEntity<TaskDTO> patchTaskById(
            @PathVariable Long boardId,
            @PathVariable Long taskId,
            @Valid @RequestBody TaskUpdateDTO taskUpdateDTO) {

        TaskDTO updatedTask = taskService.patchTaskById(boardId, taskId, taskUpdateDTO);
        return ResponseEntity.ok(updatedTask);
    }

    @PreAuthorize("@access.hasBoardPermission(#boardId, '" + BoardPermission.Names.CAN_DELETE_TASK + "')")
    @Auditable(eventName = "TASK_DELETED", entityName = "TASK", entityClass = Task.class, entityIdArgSpel = "#taskId")
    @DeleteMapping("/{taskId}")
    public ResponseEntity<String> deleteTaskById(@PathVariable Long boardId, @PathVariable Long taskId) {

        taskService.deleteTaskById(boardId, taskId);

        return ResponseEntity.noContent().build();
    }

    @PreAuthorize("@access.hasBoardPermission(#boardId, '" + BoardPermission.Names.CAN_READ_TASK + "')")
    @GetMapping("/{taskId}")
    public ResponseEntity<TaskDTO> getTaskById(
            @PathVariable Long boardId,
            @PathVariable Long taskId) {
        TaskDTO taskDTO = taskService.getTaskById(boardId, taskId);
        return ResponseEntity.ok(taskDTO);
    }

}
