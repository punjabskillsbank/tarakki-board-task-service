package com.tarakki.boardtask.controller;

import com.tarakki.boardtask.dto.BoardDTO;
import com.tarakki.boardtask.dto.BoardUpdateDTO;
import com.tarakki.boardtask.enums.BoardPermission;
import com.tarakki.boardtask.service.BoardService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import com.tarakki.common.audit.annotation.Auditable;
import com.tarakki.boardtask.entity.Board;

import java.util.List;

@RestController
@RequestMapping("/api/boards")
@RequiredArgsConstructor
public class BoardController {

    private final BoardService boardService;

    @PreAuthorize("@access.hasOrgPermission(#boardDTO?.orgId, '" + BoardPermission.Names.CAN_CREATE_BOARD + "')")
    @PostMapping
    public ResponseEntity<BoardDTO> createBoard(@Valid @RequestBody BoardDTO boardDTO) {

        BoardDTO result = boardService.createBoard(boardDTO);
        return new ResponseEntity<>(result, HttpStatus.CREATED);
    }

    @PreAuthorize("@access.hasBoardPermission(#boardId, '" + BoardPermission.Names.CAN_DELETE_BOARD + "')")
    @Auditable(eventName = "BOARD_DELETED", entityName = "BOARD", entityClass = Board.class, entityIdArgSpel = "#boardId")
    @DeleteMapping("/{boardId}")
    public ResponseEntity<Void> deleteBoard(@PathVariable Long boardId) {
        boardService.deleteBoard(boardId);
        return ResponseEntity.noContent().build();
    }
    
    @PreAuthorize("@access.hasOrgPermission(#orgId, '" + BoardPermission.Names.CAN_LIST_BOARD + "')")
    @GetMapping("/organization/{orgId}")
    public ResponseEntity<List<BoardDTO>> getBoardsByOrganization(@PathVariable Long orgId) {

        List<BoardDTO> result = boardService.getBoardsByOrganization(orgId);
        return new ResponseEntity<>(result, HttpStatus.OK);
    }

    @PreAuthorize("@access.hasBoardPermission(#boardId, '" + BoardPermission.Names.CAN_READ_BOARD + "')")
    @GetMapping("/{boardId}")
    public ResponseEntity<BoardDTO> getBoardById(@PathVariable("boardId") Long boardId) {
        BoardDTO boardDTO = boardService.getBoardById(boardId);
        return ResponseEntity.ok(boardDTO);
    }

    @PreAuthorize("@access.hasBoardPermission(#boardId, '" + BoardPermission.Names.CAN_UPDATE_BOARD + "')")
    @Auditable(eventName = "BOARD_UPDATED", entityName = "BOARD", entityClass = Board.class, entityIdArgSpel = "#boardId")
    @PatchMapping("/{boardId}")
    public ResponseEntity<BoardDTO> patchBoardById(
            @PathVariable Long boardId,
            @RequestBody BoardUpdateDTO boardUpdateDTO) {
        BoardDTO updatedBoard = boardService.patchBoardById(boardId, boardUpdateDTO);
        return ResponseEntity.ok(updatedBoard);
    }
}
