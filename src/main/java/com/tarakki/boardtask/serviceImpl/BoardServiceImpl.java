package com.tarakki.boardtask.serviceImpl;

import com.tarakki.boardtask.dto.BoardDTO;
import com.tarakki.boardtask.dto.BoardUpdateDTO;
import com.tarakki.boardtask.entity.Board;
import com.tarakki.boardtask.entity.BoardMember;
import com.tarakki.boardtask.client.OrgMemberClient;
import com.tarakki.boardtask.enums.BoardRole;
import com.tarakki.boardtask.exception.BoardNotFoundException;
import com.tarakki.boardtask.exception.OrgMemberNotFoundException;
import com.tarakki.boardtask.exception.OrgServiceUnavailableException;
import com.tarakki.common.entity.Organization;
import com.tarakki.common.entity.Role;
import com.tarakki.common.exceptionHandling.OrganizationNotFoundException;
import com.tarakki.common.exceptionHandling.RoleNotFoundException;
import com.tarakki.common.security.CurrentMember;
import com.tarakki.boardtask.repository.BoardMemberRepository;
import com.tarakki.boardtask.repository.BoardRepository;
import com.tarakki.boardtask.repository.OrganizationRepository;
import com.tarakki.boardtask.repository.RoleRepository;
import com.tarakki.boardtask.service.BoardService;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.modelmapper.ModelMapper;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class BoardServiceImpl implements BoardService {

    private final BoardRepository boardRepository;
    private final OrganizationRepository organizationRepository;
    private final BoardMemberRepository boardMemberRepository;
    private final RoleRepository roleRepository;
    private final OrgMemberClient orgMemberClient;
    private final ModelMapper modelMapper;

    @Override
    @Transactional
    public BoardDTO createBoard(BoardDTO boardDTO) {
        boardDTO.setCreatedBy(CurrentMember.require());

        if (!isMemberInOrganization(boardDTO.getOrgId(), boardDTO.getCreatedBy())) {
            throw new OrgMemberNotFoundException(boardDTO.getCreatedBy(), boardDTO.getOrgId());
        }

        Organization organization = organizationRepository.findById(boardDTO.getOrgId())
                .orElseThrow(() -> new OrganizationNotFoundException(boardDTO.getOrgId()));

        Board board = modelMapper.map(boardDTO, Board.class);
        Board savedBoard = boardRepository.save(board);

        Role boardAdminRole = roleRepository.findByRoleName(BoardRole.BOARD_ADMIN.name())
                .orElseThrow(() -> new RoleNotFoundException(BoardRole.BOARD_ADMIN.name()));

        BoardMember ownerMember = BoardMember.builder()
                .boardId(savedBoard.getBoardId())
                .memberId(organization.getOwnerId())
                .role(boardAdminRole)
                .build();
        boardMemberRepository.save(ownerMember);

        return modelMapper.map(savedBoard, BoardDTO.class);
    }

    @Override
    @Transactional
    public void deleteBoard(Long boardId) {
        if (boardRepository.deleteBoardById(boardId) == 0) {
            throw new BoardNotFoundException(boardId);
        }
    }

    @Override
    public List<BoardDTO> getBoardsByOrganization(Long orgId) {

        if (!organizationRepository.existsById(orgId)) {
            throw new OrganizationNotFoundException(orgId);
        }

        List<Board> boards = boardRepository.findByOrgId(orgId);
        return boards.stream()
                .map(board -> modelMapper.map(board, BoardDTO.class))
                .toList();
    }

    @Override
    public BoardDTO getBoardById(Long boardId) {
        Board board = boardRepository.findById(boardId)
                .orElseThrow(() -> new BoardNotFoundException(boardId));
        return modelMapper.map(board, BoardDTO.class);
    }

    @Override
    @Transactional
    public BoardDTO patchBoardById(Long boardId, BoardUpdateDTO boardUpdateDTO) {
        Board board = boardRepository.findById(boardId)
                .orElseThrow(() -> new BoardNotFoundException(boardId));

        modelMapper.map(boardUpdateDTO, board);

        Board updatedBoard = boardRepository.save(board);
        return modelMapper.map(updatedBoard, BoardDTO.class);
    }

    private boolean isMemberInOrganization(Long orgId, UUID memberId) {
        try {
            return orgMemberClient.isMemberInOrganization(orgId, memberId);
        } catch (RestClientException exception) {
            throw new OrgServiceUnavailableException(orgId);
        }
    }
}
