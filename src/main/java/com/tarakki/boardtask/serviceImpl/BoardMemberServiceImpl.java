package com.tarakki.boardtask.serviceImpl;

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
import com.tarakki.boardtask.service.BoardMemberService;
import com.tarakki.common.config.MapperConfig;
import com.tarakki.common.dto.OrgMemberDTO;
import jakarta.transaction.Transactional;
import lombok.AllArgsConstructor;
import org.modelmapper.ModelMapper;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;

import java.util.List;
import java.util.UUID;

@Service
@AllArgsConstructor
public class BoardMemberServiceImpl implements BoardMemberService {

    private final BoardMemberRepository boardMemberRepository;
    private final BoardRepository boardRepository;
    private final OrgMemberClient orgMemberClient;
    private final ModelMapper modelMapper;

    @Override
    @Transactional
    public BoardMemberDTO addMemberToBoard(Long boardId, Long orgMemberId, BoardMemberRequestDTO request) {

        Board board = boardRepository.findById(boardId)
                .orElseThrow(() -> new BoardNotFoundException(boardId));

        Long orgId = board.getOrgId();

        OrgMemberDTO orgMemberDTO = findOrgMember(orgId, orgMemberId);

        UUID memberId = orgMemberDTO.getMemberId();

        if (isAlreadyOnBoard(boardId, memberId)) {
            throw new BoardMemberExistsException(memberId, boardId);
        }

        BoardMemberDTO boardMemberDTO = modelMapper.map(request, BoardMemberDTO.class);
        boardMemberDTO.setBoardId(boardId);
        boardMemberDTO.setMemberId(memberId);
        boardMemberDTO.setRole(BoardRole.MEMBER);

        BoardMember boardMember = modelMapper.map(boardMemberDTO, BoardMember.class);

        BoardMember savedBoardMember = boardMemberRepository.save(boardMember);

        return modelMapper.map(savedBoardMember, BoardMemberDTO.class);
    }

    @Override
    public BoardMemberDTO getBoardMemberById(Long boardId, Long boardMemberId) {
        boardRepository.findById(boardId)
                .orElseThrow(() -> new BoardNotFoundException(boardId));

        BoardMember boardMember = boardMemberRepository.findById(boardMemberId)
                .filter(member -> member.getBoardId().equals(boardId))
                .orElseThrow(() -> new BoardMemberNotFoundException(boardMemberId));

        return modelMapper.map(boardMember, BoardMemberDTO.class);
    }

    @Override
    public List<BoardMemberDTO> getBoardMembersByBoardId(Long boardId) {
        boardRepository.findById(boardId)
                .orElseThrow(() -> new BoardNotFoundException(boardId));

        List<BoardMember> boardMembers = boardMemberRepository.findByBoardId(boardId);

        return boardMembers.stream()
                .map(boardMember -> modelMapper.map(boardMember, BoardMemberDTO.class))
                .toList();
    }

    @Override
    @Transactional
    public BoardMemberDTO patchBoardMemberById(Long boardId, Long boardMemberId, BoardMemberUpdateDTO boardMemberUpdateDTO) {
        boardRepository.findById(boardId)
                .orElseThrow(() -> new BoardNotFoundException(boardId));

        BoardMember boardMember = boardMemberRepository.findById(boardMemberId)
                .filter(member -> member.getBoardId().equals(boardId))
                .orElseThrow(() -> new BoardMemberNotFoundException(boardMemberId));

        modelMapper.map(boardMemberUpdateDTO, boardMember);

        BoardMember updatedBoardMember = boardMemberRepository.save(boardMember);
        return modelMapper.map(updatedBoardMember, BoardMemberDTO.class);
    }

    @Override
    @Transactional
    public void deleteBoardMember(Long boardId, Long boardMemberId) {
        boardRepository.findById(boardId)
                .orElseThrow(() -> new BoardNotFoundException(boardId));

        BoardMember boardMember = boardMemberRepository.findById(boardMemberId)
                .filter(member -> member.getBoardId().equals(boardId))
                .orElseThrow(() -> new BoardMemberNotFoundException(boardMemberId));

        if (isLastBoardAdmin(boardMember)) {
            throw new LastBoardAdminException(boardId);
        }

        boardMemberRepository.delete(boardMember);
    }

    private OrgMemberDTO findOrgMember(Long orgId, Long orgMemberId) {
        try {
            return orgMemberClient.findOrgMemberById(orgId, orgMemberId)
                    .orElseThrow(() -> new OrgMemberNotFoundException(orgMemberId, orgId));
        } catch (RestClientException exception) {
            throw new OrgServiceUnavailableException(orgId);
        }
    }

    private boolean isAlreadyOnBoard(Long boardId, UUID memberId) {
        return boardMemberRepository.existsByBoardIdAndMemberId(boardId, memberId);
    }

    private boolean isLastBoardAdmin(BoardMember boardMember) {
        return boardMember.getRole() == BoardRole.BOARD_ADMIN
                && boardMemberRepository.countByBoardIdAndRole(boardMember.getBoardId(), BoardRole.BOARD_ADMIN) <= 1;
    }
}
