package com.tarakki.boardtask.util;

import com.tarakki.boardtask.dto.BoardMemberDTO;
import com.tarakki.boardtask.dto.BoardMemberRequestDTO;
import com.tarakki.boardtask.dto.BoardMemberUpdateDTO;
import com.tarakki.boardtask.entity.BoardMember;
import com.tarakki.common.dto.OrgMemberDTO;
import com.tarakki.common.entity.Role;
import com.tarakki.boardtask.enums.BoardRole;
import com.tarakki.common.enums.MemberStatus;

import java.time.LocalDateTime;
import java.util.UUID;

public class BoardMemberTestDataFactory {
    public static final Long BOARD_MEMBER_ID = 1L;
    public static final Long INVALID_BOARD_MEMBER_ID = 999L;
    public static final Long BOARD_ID = 1L;
    public static final Long INVALID_BOARD_ID = 999L;
    public static final Long ORG_ID = 1L;
    public static final Long ORG_MEMBER_ID = 5L;
    public static final Long INVALID_ORG_MEMBER_ID = 888L;
    public static final UUID MEMBER_ID = UUID.randomUUID();
    public static final String EMAIL = "member@tarakki.com";
    public static final String ORG_API_ENDPOINT = "/api/organizations";
    public static final BoardRole ROLE = BoardRole.BOARD_MEMBER;
    public static final LocalDateTime CREATED_AT = LocalDateTime.now();
    public static final LocalDateTime UPDATED_AT = LocalDateTime.now();

    public static Role createRole(BoardRole role) {
        long id = switch (role) {
            case PLATFORM_ADMIN -> 1L;
            case BOARD_ADMIN -> 5L;
            case BOARD_MEMBER -> 6L;
            case BOARD_VIEWER -> 7L;
        };
        return Role.builder()
                .roleId(id)
                .roleName(role.name())
                .roleDescription(role.name())
                .build();
    }

    public static Role createRole(String roleName, long roleId) {
        return Role.builder()
                .roleId(roleId)
                .roleName(roleName)
                .roleDescription(roleName)
                .build();
    }

    public static BoardMemberDTO createBoardMemberDto() {
        BoardMemberDTO boardMemberDTO = new BoardMemberDTO();
        boardMemberDTO.setBoardMemberId(BOARD_MEMBER_ID);
        boardMemberDTO.setBoardId(BOARD_ID);
        boardMemberDTO.setMemberId(MEMBER_ID);
        boardMemberDTO.setRole(ROLE);
        boardMemberDTO.setCreatedAt(CREATED_AT);
        boardMemberDTO.setUpdatedAt(UPDATED_AT);
        return boardMemberDTO;
    }

    public static BoardMember createBoardMemberEntity() {
        BoardMember boardMember = new BoardMember();
        boardMember.setBoardMemberId(BOARD_MEMBER_ID);
        boardMember.setBoardId(BOARD_ID);
        boardMember.setMemberId(MEMBER_ID);
        boardMember.setRole(createRole(ROLE));
        return boardMember;
    }

    public static BoardMember createBoardAdminEntity() {
        BoardMember boardAdmin = createBoardMemberEntity();
        boardAdmin.setRole(createRole(BoardRole.BOARD_ADMIN));
        return boardAdmin;
    }

    public static OrgMemberDTO createOrgMemberDto() {
        OrgMemberDTO orgMemberDTO = new OrgMemberDTO();
        orgMemberDTO.setOrgMemberId(ORG_MEMBER_ID);
        orgMemberDTO.setOrgId(ORG_ID);
        orgMemberDTO.setMemberId(MEMBER_ID);
        orgMemberDTO.setMemberAccountStatus(MemberStatus.ACCEPTED);
        return orgMemberDTO;
    }

    public static BoardMemberRequestDTO createBoardMemberRequestDto() {
        BoardMemberRequestDTO requestDTO = new BoardMemberRequestDTO();
        requestDTO.setEmail(EMAIL);
        requestDTO.setRole(ROLE);
        return requestDTO;
    }

    public static BoardMemberUpdateDTO createBoardMemberUpdateDto() {
        BoardMemberUpdateDTO dto = new BoardMemberUpdateDTO();
        dto.setRole(BoardRole.BOARD_ADMIN);
        return dto;
    }
}
