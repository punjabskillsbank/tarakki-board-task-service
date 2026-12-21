package com.tarakki.boardtask.serviceImpl;

import com.tarakki.boardtask.client.OrgMemberClient;
import com.tarakki.boardtask.dto.GroupDTO;
import com.tarakki.boardtask.dto.GroupUpdateDTO;
import com.tarakki.boardtask.entity.Board;
import com.tarakki.boardtask.entity.Group;
import com.tarakki.boardtask.exception.BoardNotFoundException;
import com.tarakki.boardtask.exception.GroupNotFoundException;
import com.tarakki.boardtask.exception.OrgMemberNotFoundException;
import com.tarakki.boardtask.exception.OrgServiceUnavailableException;
import com.tarakki.boardtask.exception.PositionAlreadyExistsException;
import com.tarakki.boardtask.repository.BoardRepository;
import com.tarakki.boardtask.repository.GroupRepository;
import com.tarakki.boardtask.service.GroupService;
import com.tarakki.common.config.MapperConfig;
import com.tarakki.common.security.CurrentMember;
import jakarta.transaction.Transactional;
import lombok.AllArgsConstructor;
import org.modelmapper.ModelMapper;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;

import java.util.List;
import java.util.UUID;

@Service
@AllArgsConstructor
public class GroupServiceImpl implements GroupService {
    private final GroupRepository groupRepository;
    private final BoardRepository boardRepository;
    private final OrgMemberClient orgMemberClient;
    private final ModelMapper modelMapper;

    @Override
    @Transactional
    public GroupDTO createGroupByBoardId(GroupDTO groupDTO, Long boardId) {
        Board board = boardRepository.findById(boardId)
                .orElseThrow(() -> new BoardNotFoundException(boardId));

        groupDTO.setCreatedBy(CurrentMember.require());

        if (!isMemberInOrganization(board.getOrgId(), groupDTO.getCreatedBy())) {
            throw new OrgMemberNotFoundException(groupDTO.getCreatedBy(), board.getOrgId());
        }

        if (isPositionOccupied(boardId, groupDTO.getPosition())) {
            throw new PositionAlreadyExistsException(groupDTO.getPosition(), boardId);
        }

        groupDTO.setBoardId(boardId);

        Group group = modelMapper.map(groupDTO, Group.class);
        groupRepository.save(group);

        return modelMapper.map(group, GroupDTO.class);
    }

    @Override
    public List<GroupDTO> getGroupsByBoardId(Long boardId) {
        boardRepository.findById(boardId)
                .orElseThrow(() -> new BoardNotFoundException(boardId));

        List<Group> groups = groupRepository.findByBoardId(boardId);

        return groups.stream()
                .map(group -> modelMapper.map(group, GroupDTO.class))
                .toList();
    }

    private boolean isMemberInOrganization(Long orgId, UUID memberId) {
        try {
            return orgMemberClient.isMemberInOrganization(orgId, memberId);
        } catch (RestClientException exception) {
            throw new OrgServiceUnavailableException(orgId);
        }
    }

    @Override
    @Transactional
    public void deleteGroup(Long groupId, Long boardId) {
        boardRepository.findById(boardId)
                .orElseThrow(() -> new BoardNotFoundException(boardId));

        Group group = groupRepository.findById(groupId)
                .filter((g) -> g.getBoardId().equals(boardId))
                .orElseThrow(() -> new GroupNotFoundException(groupId));

        groupRepository.delete(group);
    }

    @Override
    @Transactional
    public GroupDTO patchGroupById(Long boardId, Long groupId, GroupUpdateDTO groupUpdateDTO) {
        boardRepository.findById(boardId)
                .orElseThrow(() -> new BoardNotFoundException(boardId));

        Group group = groupRepository.findById(groupId)
                .filter(g -> g.getBoardId().equals(boardId))
                .orElseThrow(() -> new GroupNotFoundException(groupId));

        if (groupUpdateDTO.getPosition() != null && !groupUpdateDTO.getPosition().equals(group.getPosition())) {
            if (isPositionOccupied(boardId, groupUpdateDTO.getPosition())) {
                throw new PositionAlreadyExistsException(groupUpdateDTO.getPosition(), boardId);
            }
        }

        modelMapper.map(groupUpdateDTO, group);

        Group updatedGroup = groupRepository.save(group);
        return modelMapper.map(updatedGroup, GroupDTO.class);
    }

    private boolean isPositionOccupied(Long boardId, Integer position) {
        return groupRepository.existsByBoardIdAndPosition(boardId, position);
    }
}
