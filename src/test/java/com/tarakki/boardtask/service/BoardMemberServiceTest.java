package com.tarakki.boardtask.service;

import com.tarakki.boardtask.client.OrgMemberClient;
import com.tarakki.boardtask.dto.BoardMemberDTO;
import com.tarakki.boardtask.dto.BoardMemberRequestDTO;
import com.tarakki.boardtask.dto.BoardMemberUpdateDTO;
import com.tarakki.boardtask.entity.Board;
import com.tarakki.boardtask.entity.BoardMember;
import com.tarakki.boardtask.enums.BoardRole;
import com.tarakki.boardtask.exception.BoardMemberExistsException;
import com.tarakki.boardtask.exception.BoardMemberNotFoundException;
import com.tarakki.boardtask.exception.BoardNotFoundException;
import com.tarakki.boardtask.exception.LastBoardAdminException;
import com.tarakki.boardtask.exception.OrgMemberNotFoundException;
import com.tarakki.boardtask.exception.OrgServiceUnavailableException;
import com.tarakki.boardtask.repository.BoardMemberRepository;
import com.tarakki.boardtask.repository.BoardRepository;
import com.tarakki.boardtask.repository.RoleRepository;
import com.tarakki.common.dto.OrgMemberDTO;
import com.tarakki.common.entity.Role;
import com.tarakki.common.exceptionHandling.OrganizationNotFoundException;
import com.tarakki.common.exceptionHandling.RoleNotFoundException;
import com.tarakki.boardtask.serviceImpl.BoardMemberServiceImpl;
import com.tarakki.boardtask.util.BoardMemberTestDataFactory;
import com.tarakki.boardtask.util.BoardTestDataFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.modelmapper.ModelMapper;
import org.springframework.web.client.RestClientException;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class BoardMemberServiceTest {

    @Mock
    private BoardMemberRepository boardMemberRepository;

    @Mock
    private BoardRepository boardRepository;

    @Mock
    private RoleRepository roleRepository;

    @Mock
    private OrgMemberClient orgMemberClient;

    @Mock
    private ModelMapper modelMapper;

    @InjectMocks
    private BoardMemberServiceImpl boardMemberService;

    @Captor
    private ArgumentCaptor<BoardMemberDTO> boardMemberDtoCaptor;

    private Board board;
    private BoardMember boardMemberEntity;
    private BoardMemberDTO boardMemberDTO;
    private OrgMemberDTO orgMemberDTO;
    private BoardMemberRequestDTO boardMemberRequestDTO;
    private Long boardId;
    private Long invalidBoardId;
    private Long boardMemberId;
    private Long invalidBoardMemberId;
    private Long orgId;
    private Long orgMemberId;
    private Long invalidOrgMemberId;
    private UUID memberId;

    @BeforeEach
    void setUp() {
        board = BoardTestDataFactory.createBoardEntity();
        boardMemberEntity = BoardMemberTestDataFactory.createBoardMemberEntity();
        boardMemberDTO = BoardMemberTestDataFactory.createBoardMemberDto();
        orgMemberDTO = BoardMemberTestDataFactory.createOrgMemberDto();
        boardMemberRequestDTO = BoardMemberTestDataFactory.createBoardMemberRequestDto();
        boardId = BoardMemberTestDataFactory.BOARD_ID;
        invalidBoardId = BoardMemberTestDataFactory.INVALID_BOARD_ID;
        boardMemberId = BoardMemberTestDataFactory.BOARD_MEMBER_ID;
        invalidBoardMemberId = BoardMemberTestDataFactory.INVALID_BOARD_MEMBER_ID;
        orgId = BoardMemberTestDataFactory.ORG_ID;
        orgMemberId = BoardMemberTestDataFactory.ORG_MEMBER_ID;
        invalidOrgMemberId = BoardMemberTestDataFactory.INVALID_ORG_MEMBER_ID;
        memberId = BoardMemberTestDataFactory.MEMBER_ID;
    }

    @Test
    void addMemberToBoard_shouldAddOrgMemberToBoard() {

        when(boardRepository.findById(boardId))
                .thenReturn(Optional.of(board));

        when(orgMemberClient.findOrgMemberById(orgId, orgMemberId))
                .thenReturn(Optional.of(orgMemberDTO));

        when(boardMemberRepository.existsByBoardIdAndMemberId(boardId, memberId))
                .thenReturn(false);

        when(modelMapper.map(any(BoardMemberRequestDTO.class), eq(BoardMemberDTO.class)))
                .thenReturn(BoardMemberTestDataFactory.createBoardMemberDto());

        when(modelMapper.map(any(BoardMemberDTO.class), eq(BoardMember.class)))
                .thenReturn(boardMemberEntity);

        when(roleRepository.findByRoleName(BoardRole.BOARD_MEMBER.name()))
                .thenReturn(Optional.of(BoardMemberTestDataFactory.createRole(BoardRole.BOARD_MEMBER)));

        when(boardMemberRepository.save(any(BoardMember.class)))
                .thenReturn(boardMemberEntity);

        when(modelMapper.map(any(BoardMember.class), eq(BoardMemberDTO.class)))
                .thenReturn(boardMemberDTO);

        BoardMemberDTO result = boardMemberService.addMemberToBoard(boardId, orgMemberId, boardMemberRequestDTO);

        assertNotNull(result);
        assertEquals(boardMemberDTO.getBoardId(), result.getBoardId());
        assertEquals(boardMemberDTO.getMemberId(), result.getMemberId());
        assertEquals(boardMemberDTO.getRole(), result.getRole());

        verify(boardRepository).findById(boardId);
        verify(orgMemberClient).findOrgMemberById(orgId, orgMemberId);
        verify(boardMemberRepository).existsByBoardIdAndMemberId(boardId, memberId);
        verify(modelMapper).map(eq(boardMemberRequestDTO), eq(BoardMemberDTO.class));
        verify(modelMapper).map(boardMemberDtoCaptor.capture(), eq(BoardMember.class));
        verify(roleRepository).findByRoleName(BoardRole.BOARD_MEMBER.name());
        verify(boardMemberRepository).save(any(BoardMember.class));
        verify(modelMapper).map(any(BoardMember.class), eq(BoardMemberDTO.class));

        BoardMemberDTO mappedBoardMember = boardMemberDtoCaptor.getValue();
        assertEquals(boardId, mappedBoardMember.getBoardId());
        assertEquals(memberId, mappedBoardMember.getMemberId());
        assertEquals(BoardRole.BOARD_MEMBER, mappedBoardMember.getRole());
    }

    @Test
    void addMemberToBoard_shouldThrowBoardNotFoundExceptionWhenBoardIdDoesNotExist() {

        when(boardRepository.findById(invalidBoardId))
                .thenReturn(Optional.empty());

        BoardNotFoundException exception = assertThrows(BoardNotFoundException.class,
                () -> boardMemberService.addMemberToBoard(invalidBoardId, orgMemberId, boardMemberRequestDTO)
        );

        assertEquals("Board not found with id: " + invalidBoardId, exception.getMessage());

        verify(boardRepository).findById(invalidBoardId);
        verify(orgMemberClient, never()).findOrgMemberById(anyLong(), anyLong());
        verify(boardMemberRepository, never()).existsByBoardIdAndMemberId(anyLong(), any(UUID.class));
        verify(boardMemberRepository, never()).save(any(BoardMember.class));
        verify(modelMapper, never()).map(any(), any());
    }

    @Test
    void addMemberToBoard_shouldThrowOrgMemberNotFoundExceptionWhenOrgMemberIsNotInBoardOrganization() {

        when(boardRepository.findById(boardId))
                .thenReturn(Optional.of(board));

        when(orgMemberClient.findOrgMemberById(orgId, invalidOrgMemberId))
                .thenReturn(Optional.empty());

        OrgMemberNotFoundException exception = assertThrows(OrgMemberNotFoundException.class,
                () -> boardMemberService.addMemberToBoard(boardId, invalidOrgMemberId, boardMemberRequestDTO)
        );

        assertEquals("Org member " + invalidOrgMemberId + " not found in organization " + orgId,
                exception.getMessage());

        verify(boardRepository).findById(boardId);
        verify(orgMemberClient).findOrgMemberById(orgId, invalidOrgMemberId);
        verify(boardMemberRepository, never()).existsByBoardIdAndMemberId(anyLong(), any(UUID.class));
        verify(boardMemberRepository, never()).save(any(BoardMember.class));
        verify(modelMapper, never()).map(any(), any());
    }

    @Test
    void addMemberToBoard_shouldThrowOrganizationNotFoundExceptionWhenOrganizationDoesNotExist() {

        when(boardRepository.findById(boardId))
                .thenReturn(Optional.of(board));

        when(orgMemberClient.findOrgMemberById(orgId, orgMemberId))
                .thenThrow(new OrganizationNotFoundException(orgId));

        OrganizationNotFoundException exception = assertThrows(OrganizationNotFoundException.class,
                () -> boardMemberService.addMemberToBoard(boardId, orgMemberId, boardMemberRequestDTO)
        );

        assertEquals("Organization with id " + orgId + " not found", exception.getMessage());

        verify(boardRepository).findById(boardId);
        verify(orgMemberClient).findOrgMemberById(orgId, orgMemberId);
        verify(boardMemberRepository, never()).existsByBoardIdAndMemberId(anyLong(), any(UUID.class));
        verify(boardMemberRepository, never()).save(any(BoardMember.class));
        verify(modelMapper, never()).map(any(), any());
    }

    @Test
    void addMemberToBoard_shouldThrowBoardMemberExistsExceptionWhenMemberIsAlreadyOnBoard() {

        when(boardRepository.findById(boardId))
                .thenReturn(Optional.of(board));

        when(orgMemberClient.findOrgMemberById(orgId, orgMemberId))
                .thenReturn(Optional.of(orgMemberDTO));

        when(boardMemberRepository.existsByBoardIdAndMemberId(boardId, memberId))
                .thenReturn(true);

        BoardMemberExistsException exception = assertThrows(BoardMemberExistsException.class,
                () -> boardMemberService.addMemberToBoard(boardId, orgMemberId, boardMemberRequestDTO)
        );

        assertEquals("Member " + memberId + " is already a member of board " + boardId,
                exception.getMessage());

        verify(boardRepository).findById(boardId);
        verify(orgMemberClient).findOrgMemberById(orgId, orgMemberId);
        verify(boardMemberRepository).existsByBoardIdAndMemberId(boardId, memberId);
        verify(boardMemberRepository, never()).save(any(BoardMember.class));
        verify(modelMapper, never()).map(any(), any());
    }

    @Test
    void addMemberToBoard_shouldThrowOrgServiceUnavailableExceptionWhenOrganizationServiceIsUnreachable() {

        when(boardRepository.findById(boardId))
                .thenReturn(Optional.of(board));

        when(orgMemberClient.findOrgMemberById(orgId, orgMemberId))
                .thenThrow(new RestClientException("Connection refused"));

        OrgServiceUnavailableException exception = assertThrows(OrgServiceUnavailableException.class,
                () -> boardMemberService.addMemberToBoard(boardId, orgMemberId, boardMemberRequestDTO)
        );

        assertEquals("Unable to reach organization service to look up members of organization " + orgId,
                exception.getMessage());

        verify(boardRepository).findById(boardId);
        verify(orgMemberClient).findOrgMemberById(orgId, orgMemberId);
        verify(boardMemberRepository, never()).existsByBoardIdAndMemberId(anyLong(), any(UUID.class));
        verify(boardMemberRepository, never()).save(any(BoardMember.class));
        verify(modelMapper, never()).map(any(), any());
    }

    @Test
    void getBoardMemberById_shouldReturnBoardMemberWhenExists() {
        when(boardRepository.findById(boardId))
                .thenReturn(Optional.of(board));

        when(boardMemberRepository.findById(boardMemberId))
                .thenReturn(Optional.of(boardMemberEntity));

        when(modelMapper.map(any(BoardMember.class), eq(BoardMemberDTO.class)))
                .thenReturn(boardMemberDTO);

        BoardMemberDTO result = boardMemberService.getBoardMemberById(boardId, boardMemberId);

        assertNotNull(result);
        assertEquals(boardMemberDTO.getBoardMemberId(), result.getBoardMemberId());
        assertEquals(boardMemberDTO.getBoardId(), result.getBoardId());
        assertEquals(boardMemberDTO.getMemberId(), result.getMemberId());
        assertEquals(boardMemberDTO.getRole(), result.getRole());

        verify(boardRepository).findById(boardId);
        verify(boardMemberRepository).findById(boardMemberId);
        verify(modelMapper).map(boardMemberEntity, BoardMemberDTO.class);
    }

    @Test
    void getBoardMemberById_shouldThrowBoardNotFoundExceptionWhenBoardIdDoesNotExist() {
        when(boardRepository.findById(invalidBoardId))
                .thenReturn(Optional.empty());

        BoardNotFoundException exception = assertThrows(BoardNotFoundException.class,
                () -> boardMemberService.getBoardMemberById(invalidBoardId, boardMemberId)
        );

        assertEquals("Board not found with id: " + invalidBoardId, exception.getMessage());

        verify(boardRepository).findById(invalidBoardId);
        verify(boardMemberRepository, never()).findById(anyLong());
        verify(modelMapper, never()).map(any(), any());
    }

    @Test
    void getBoardMemberById_shouldThrowBoardMemberNotFoundExceptionWhenBoardMemberDoesNotExist() {
        when(boardRepository.findById(boardId))
                .thenReturn(Optional.of(board));

        when(boardMemberRepository.findById(invalidBoardMemberId))
                .thenReturn(Optional.empty());

        BoardMemberNotFoundException exception = assertThrows(BoardMemberNotFoundException.class,
                () -> boardMemberService.getBoardMemberById(boardId, invalidBoardMemberId)
        );

        assertEquals("Board member not found with id: " + invalidBoardMemberId, exception.getMessage());

        verify(boardRepository).findById(boardId);
        verify(boardMemberRepository).findById(invalidBoardMemberId);
        verify(modelMapper, never()).map(any(), any());
    }

    @Test
    void getBoardMemberById_shouldThrowBoardMemberNotFoundExceptionWhenBoardMemberDoesNotBelongToBoard() {
        BoardMember memberFromDifferentBoard = BoardMemberTestDataFactory.createBoardMemberEntity();
        memberFromDifferentBoard.setBoardId(999L);

        when(boardRepository.findById(boardId))
                .thenReturn(Optional.of(board));

        when(boardMemberRepository.findById(boardMemberId))
                .thenReturn(Optional.of(memberFromDifferentBoard));

        BoardMemberNotFoundException exception = assertThrows(BoardMemberNotFoundException.class,
                () -> boardMemberService.getBoardMemberById(boardId, boardMemberId)
        );

        assertEquals("Board member not found with id: " + boardMemberId, exception.getMessage());

        verify(boardRepository).findById(boardId);
        verify(boardMemberRepository).findById(boardMemberId);
        verify(modelMapper, never()).map(any(), any());
    }

    @Test
    void getBoardMembersByBoardId_shouldReturnListOfBoardMembersWhenBoardExists() {
        when(boardRepository.findById(boardId))
                .thenReturn(Optional.of(board));

        when(boardMemberRepository.findByBoardId(boardId))
                .thenReturn(List.of(boardMemberEntity));

        when(modelMapper.map(any(BoardMember.class), eq(BoardMemberDTO.class)))
                .thenReturn(boardMemberDTO);

        List<BoardMemberDTO> result = boardMemberService.getBoardMembersByBoardId(boardId);

        assertNotNull(result);
        assertEquals(1, result.size());
        assertEquals(boardMemberDTO.getBoardMemberId(), result.get(0).getBoardMemberId());
        assertEquals(boardMemberDTO.getBoardId(), result.get(0).getBoardId());
        assertEquals(boardMemberDTO.getMemberId(), result.get(0).getMemberId());
        assertEquals(boardMemberDTO.getRole(), result.get(0).getRole());

        verify(boardRepository).findById(boardId);
        verify(boardMemberRepository).findByBoardId(boardId);
        verify(modelMapper).map(boardMemberEntity, BoardMemberDTO.class);
    }

    @Test
    void getBoardMembersByBoardId_shouldReturnEmptyListWhenBoardHasNoMembers() {
        when(boardRepository.findById(boardId))
                .thenReturn(Optional.of(board));

        when(boardMemberRepository.findByBoardId(boardId))
                .thenReturn(List.of());

        List<BoardMemberDTO> result = boardMemberService.getBoardMembersByBoardId(boardId);

        assertNotNull(result);
        assertTrue(result.isEmpty());

        verify(boardRepository).findById(boardId);
        verify(boardMemberRepository).findByBoardId(boardId);
        verify(modelMapper, never()).map(any(), any());
    }

    @Test
    void getBoardMembersByBoardId_shouldThrowBoardNotFoundExceptionWhenBoardDoesNotExist() {
        when(boardRepository.findById(invalidBoardId))
                .thenReturn(Optional.empty());

        BoardNotFoundException exception = assertThrows(BoardNotFoundException.class,
                () -> boardMemberService.getBoardMembersByBoardId(invalidBoardId)
        );

        assertEquals("Board not found with id: " + invalidBoardId, exception.getMessage());

        verify(boardRepository).findById(invalidBoardId);
        verify(boardMemberRepository, never()).findByBoardId(anyLong());
        verify(modelMapper, never()).map(any(), any());
    }

    @Test
    void patchBoardMemberById_shouldUpdateAndReturnBoardMemberWhenExists() {
        BoardMemberUpdateDTO updateDto = BoardMemberTestDataFactory.createBoardMemberUpdateDto();
        BoardMemberDTO patchedDto = BoardMemberTestDataFactory.createBoardMemberDto();
        patchedDto.setRole(updateDto.getRole());
        Role adminRole = BoardMemberTestDataFactory.createRole(updateDto.getRole());

        when(boardRepository.findById(boardId))
                .thenReturn(Optional.of(board));
        when(boardMemberRepository.findById(boardMemberId))
                .thenReturn(Optional.of(boardMemberEntity));
        when(roleRepository.findByRoleName(updateDto.getRole().name()))
                .thenReturn(Optional.of(adminRole));
        when(boardMemberRepository.save(any(BoardMember.class)))
                .thenReturn(boardMemberEntity);
        when(modelMapper.map(boardMemberEntity, BoardMemberDTO.class))
                .thenReturn(patchedDto);

        BoardMemberDTO result = boardMemberService.patchBoardMemberById(boardId, boardMemberId, updateDto);

        assertNotNull(result);
        assertEquals(updateDto.getRole(), result.getRole());
        assertEquals(adminRole.getRoleName(), boardMemberEntity.getRole().getRoleName());

        verify(boardRepository).findById(boardId);
        verify(boardMemberRepository).findById(boardMemberId);
        verify(roleRepository).findByRoleName(updateDto.getRole().name());
        verify(boardMemberRepository).save(boardMemberEntity);
        verify(modelMapper).map(boardMemberEntity, BoardMemberDTO.class);
    }

    @Test
    void patchBoardMemberById_shouldThrowRoleNotFoundExceptionWhenRoleDoesNotExist() {
        BoardMemberUpdateDTO updateDto = BoardMemberTestDataFactory.createBoardMemberUpdateDto();

        when(boardRepository.findById(boardId))
                .thenReturn(Optional.of(board));
        when(boardMemberRepository.findById(boardMemberId))
                .thenReturn(Optional.of(boardMemberEntity));
        when(roleRepository.findByRoleName(updateDto.getRole().name()))
                .thenReturn(Optional.empty());

        RoleNotFoundException exception = assertThrows(RoleNotFoundException.class,
                () -> boardMemberService.patchBoardMemberById(boardId, boardMemberId, updateDto));

        assertEquals("Role not found: " + updateDto.getRole().name(), exception.getMessage());
        verify(boardMemberRepository, never()).save(any());
    }

    @Test
    void patchBoardMemberById_shouldThrowBoardNotFoundExceptionWhenBoardIdDoesNotExist() {
        BoardMemberUpdateDTO updateDto = BoardMemberTestDataFactory.createBoardMemberUpdateDto();

        when(boardRepository.findById(invalidBoardId))
                .thenReturn(Optional.empty());

        BoardNotFoundException exception = assertThrows(BoardNotFoundException.class,
                () -> boardMemberService.patchBoardMemberById(invalidBoardId, boardMemberId, updateDto)
        );

        assertEquals("Board not found with id: " + invalidBoardId, exception.getMessage());

        verify(boardRepository).findById(invalidBoardId);
        verify(boardMemberRepository, never()).findById(anyLong());
        verify(boardMemberRepository, never()).save(any());
        verify(modelMapper, never()).map(any(), any());
    }

    @Test
    void patchBoardMemberById_shouldThrowBoardMemberNotFoundExceptionWhenBoardMemberDoesNotExist() {
        BoardMemberUpdateDTO updateDto = BoardMemberTestDataFactory.createBoardMemberUpdateDto();

        when(boardRepository.findById(boardId))
                .thenReturn(Optional.of(board));
        when(boardMemberRepository.findById(invalidBoardMemberId))
                .thenReturn(Optional.empty());

        BoardMemberNotFoundException exception = assertThrows(BoardMemberNotFoundException.class,
                () -> boardMemberService.patchBoardMemberById(boardId, invalidBoardMemberId, updateDto)
        );

        assertEquals("Board member not found with id: " + invalidBoardMemberId, exception.getMessage());

        verify(boardRepository).findById(boardId);
        verify(boardMemberRepository).findById(invalidBoardMemberId);
        verify(boardMemberRepository, never()).save(any());
        verify(modelMapper, never()).map(any(), any());
    }

    @Test
    void patchBoardMemberById_shouldThrowBoardMemberNotFoundExceptionWhenBoardMemberDoesNotBelongToBoard() {
        BoardMemberUpdateDTO updateDto = BoardMemberTestDataFactory.createBoardMemberUpdateDto();
        BoardMember memberFromDifferentBoard = BoardMemberTestDataFactory.createBoardMemberEntity();
        memberFromDifferentBoard.setBoardId(999L);

        when(boardRepository.findById(boardId))
                .thenReturn(Optional.of(board));
        when(boardMemberRepository.findById(boardMemberId))
                .thenReturn(Optional.of(memberFromDifferentBoard));

        BoardMemberNotFoundException exception = assertThrows(BoardMemberNotFoundException.class,
                () -> boardMemberService.patchBoardMemberById(boardId, boardMemberId, updateDto)
        );

        assertEquals("Board member not found with id: " + boardMemberId, exception.getMessage());

        verify(boardRepository).findById(boardId);
        verify(boardMemberRepository).findById(boardMemberId);
        verify(boardMemberRepository, never()).save(any());
        verify(modelMapper, never()).map(any(), any());
    }

    @Test
    void deleteBoardMember_shouldDeleteBoardMemberWhenRoleIsMember() {
        when(boardRepository.findById(boardId))
                .thenReturn(Optional.of(board));
        when(boardMemberRepository.findById(boardMemberId))
                .thenReturn(Optional.of(boardMemberEntity));

        boardMemberService.deleteBoardMember(boardId, boardMemberId);

        verify(boardRepository).findById(boardId);
        verify(boardMemberRepository).findById(boardMemberId);
        verify(boardMemberRepository, never()).countByBoardIdAndRole_RoleName(anyLong(), any());
        verify(boardMemberRepository).delete(boardMemberEntity);
    }

    @Test
    void deleteBoardMember_shouldDeleteBoardAdminWhenAnotherAdminExists() {
        BoardMember boardAdmin = BoardMemberTestDataFactory.createBoardAdminEntity();

        when(boardRepository.findById(boardId))
                .thenReturn(Optional.of(board));
        when(boardMemberRepository.findById(boardMemberId))
                .thenReturn(Optional.of(boardAdmin));
        when(boardMemberRepository.countByBoardIdAndRole_RoleName(boardId, BoardRole.BOARD_ADMIN.name()))
                .thenReturn(2L);

        boardMemberService.deleteBoardMember(boardId, boardMemberId);

        verify(boardRepository).findById(boardId);
        verify(boardMemberRepository).findById(boardMemberId);
        verify(boardMemberRepository).countByBoardIdAndRole_RoleName(boardId, BoardRole.BOARD_ADMIN.name());
        verify(boardMemberRepository).delete(boardAdmin);
    }

    @Test
    void deleteBoardMember_shouldThrowLastBoardAdminExceptionWhenMemberIsLastAdmin() {
        BoardMember boardAdmin = BoardMemberTestDataFactory.createBoardAdminEntity();

        when(boardRepository.findById(boardId))
                .thenReturn(Optional.of(board));
        when(boardMemberRepository.findById(boardMemberId))
                .thenReturn(Optional.of(boardAdmin));
        when(boardMemberRepository.countByBoardIdAndRole_RoleName(boardId, BoardRole.BOARD_ADMIN.name()))
                .thenReturn(1L);

        LastBoardAdminException exception = assertThrows(LastBoardAdminException.class,
                () -> boardMemberService.deleteBoardMember(boardId, boardMemberId)
        );

        assertEquals("Cannot remove the last admin of board with id: " + boardId, exception.getMessage());

        verify(boardRepository).findById(boardId);
        verify(boardMemberRepository).findById(boardMemberId);
        verify(boardMemberRepository).countByBoardIdAndRole_RoleName(boardId, BoardRole.BOARD_ADMIN.name());
        verify(boardMemberRepository, never()).delete(any());
    }

    @Test
    void deleteBoardMember_shouldThrowBoardNotFoundExceptionWhenBoardIdDoesNotExist() {
        when(boardRepository.findById(invalidBoardId))
                .thenReturn(Optional.empty());

        BoardNotFoundException exception = assertThrows(BoardNotFoundException.class,
                () -> boardMemberService.deleteBoardMember(invalidBoardId, boardMemberId)
        );

        assertEquals("Board not found with id: " + invalidBoardId, exception.getMessage());

        verify(boardRepository).findById(invalidBoardId);
        verify(boardMemberRepository, never()).findById(anyLong());
        verify(boardMemberRepository, never()).countByBoardIdAndRole_RoleName(anyLong(), any());
        verify(boardMemberRepository, never()).delete(any());
    }

    @Test
    void deleteBoardMember_shouldThrowBoardMemberNotFoundExceptionWhenBoardMemberDoesNotExist() {
        when(boardRepository.findById(boardId))
                .thenReturn(Optional.of(board));
        when(boardMemberRepository.findById(invalidBoardMemberId))
                .thenReturn(Optional.empty());

        BoardMemberNotFoundException exception = assertThrows(BoardMemberNotFoundException.class,
                () -> boardMemberService.deleteBoardMember(boardId, invalidBoardMemberId)
        );

        assertEquals("Board member not found with id: " + invalidBoardMemberId, exception.getMessage());

        verify(boardRepository).findById(boardId);
        verify(boardMemberRepository).findById(invalidBoardMemberId);
        verify(boardMemberRepository, never()).countByBoardIdAndRole_RoleName(anyLong(), any());
        verify(boardMemberRepository, never()).delete(any());
    }

    @Test
    void deleteBoardMember_shouldThrowBoardMemberNotFoundExceptionWhenBoardMemberDoesNotBelongToBoard() {
        BoardMember memberFromDifferentBoard = BoardMemberTestDataFactory.createBoardMemberEntity();
        memberFromDifferentBoard.setBoardId(999L);

        when(boardRepository.findById(boardId))
                .thenReturn(Optional.of(board));
        when(boardMemberRepository.findById(boardMemberId))
                .thenReturn(Optional.of(memberFromDifferentBoard));

        BoardMemberNotFoundException exception = assertThrows(BoardMemberNotFoundException.class,
                () -> boardMemberService.deleteBoardMember(boardId, boardMemberId)
        );

        assertEquals("Board member not found with id: " + boardMemberId, exception.getMessage());

        verify(boardRepository).findById(boardId);
        verify(boardMemberRepository).findById(boardMemberId);
        verify(boardMemberRepository, never()).countByBoardIdAndRole_RoleName(anyLong(), any());
        verify(boardMemberRepository, never()).delete(any());
    }
}
