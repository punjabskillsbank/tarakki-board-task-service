package com.tarakki.boardtask.security;

import com.tarakki.boardtask.client.OrgMemberClient;
import com.tarakki.boardtask.entity.Board;
import com.tarakki.boardtask.entity.BoardMember;
import com.tarakki.boardtask.enums.BoardPermission;
import com.tarakki.boardtask.enums.BoardRole;
import com.tarakki.boardtask.exception.OrgServiceUnavailableException;
import com.tarakki.boardtask.repository.BoardMemberRepository;
import com.tarakki.boardtask.repository.BoardRepository;
import com.tarakki.boardtask.repository.OrganizationRepository;
import com.tarakki.boardtask.repository.RoleRepository;
import com.tarakki.boardtask.util.BoardMemberTestDataFactory;
import com.tarakki.common.dto.UserOrganizationDTO;
import com.tarakki.common.entity.Permission;
import com.tarakki.common.entity.Role;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.client.RestClientException;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BoardAccessEvaluatorTest {

    @Mock
    private BoardRepository boardRepository;

    @Mock
    private BoardMemberRepository boardMemberRepository;

    @Mock
    private OrganizationRepository organizationRepository;

    @Mock
    private RoleRepository roleRepository;

    @Mock
    private OrgMemberClient orgMemberClient;

    private BoardAccessEvaluator accessEvaluator;
    private UUID memberId;
    private Long orgA;
    private Long orgB;
    private Long boardId;

    @BeforeEach
    void setUp() {
        accessEvaluator = new BoardAccessEvaluator(
                boardRepository,
                boardMemberRepository,
                organizationRepository,
                roleRepository,
                orgMemberClient
        );
        memberId = UUID.randomUUID();
        orgA = 100L;
        orgB = 200L;
        boardId = 10L;
        setAuthenticatedMember(memberId);
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void hasOrgPermission_shouldAllowPlatformAuthorityWithoutRepositoryOrHttpCalls() {
        setAuthenticatedMember(memberId, BoardPermission.Names.CAN_LIST_BOARD);

        assertTrue(accessEvaluator.hasOrgPermission(orgA, BoardPermission.Names.CAN_LIST_BOARD));
        verifyNoInteractions(boardRepository, boardMemberRepository, organizationRepository, roleRepository, orgMemberClient);
    }

    @Test
    void hasOrgPermission_shouldAllowOrgOwnerAndDenyUnownedOrg() {
        Role ownerRole = roleWithPermissions("ORG_OWNER", 2L, BoardPermission.Names.CAN_CREATE_BOARD);

        when(organizationRepository.existsByOrgIdAndOwnerId(orgA, memberId)).thenReturn(true);
        when(roleRepository.findWithPermissionsByRoleName("ORG_OWNER")).thenReturn(Optional.of(ownerRole));

        when(organizationRepository.existsByOrgIdAndOwnerId(orgB, memberId)).thenReturn(false);
        when(orgMemberClient.getMyOrganizations()).thenReturn(List.of());

        assertTrue(accessEvaluator.hasOrgPermission(orgA, BoardPermission.Names.CAN_CREATE_BOARD));
        assertFalse(accessEvaluator.hasOrgPermission(orgB, BoardPermission.Names.CAN_CREATE_BOARD));
    }

    @Test
    void hasOrgPermission_shouldResolveAcceptedOrgMembershipFromOrgServiceAndIgnorePending() {
        Role orgAdminRole = roleWithPermissions("ORG_ADMIN", 3L, BoardPermission.Names.CAN_CREATE_BOARD);
        UserOrganizationDTO acceptedAdmin = UserOrganizationDTO.builder()
                .orgId(orgA)
                .orgMemberRole("ORG_ADMIN")
                .memberAccountStatus("ACCEPTED")
                .build();
        UserOrganizationDTO pendingAdmin = UserOrganizationDTO.builder()
                .orgId(orgB)
                .orgMemberRole("ORG_ADMIN")
                .memberAccountStatus("PENDING")
                .build();

        when(organizationRepository.existsByOrgIdAndOwnerId(orgA, memberId)).thenReturn(false);
        when(organizationRepository.existsByOrgIdAndOwnerId(orgB, memberId)).thenReturn(false);
        when(orgMemberClient.getMyOrganizations()).thenReturn(List.of(acceptedAdmin, pendingAdmin));
        when(roleRepository.findWithPermissionsByRoleName("ORG_ADMIN")).thenReturn(Optional.of(orgAdminRole));

        assertTrue(accessEvaluator.hasOrgPermission(orgA, BoardPermission.Names.CAN_CREATE_BOARD));
        assertFalse(accessEvaluator.hasOrgPermission(orgB, BoardPermission.Names.CAN_CREATE_BOARD));
    }

    @Test
    void hasOrgPermission_shouldThrowOrgServiceUnavailableWhenOrgServiceFails() {
        when(organizationRepository.existsByOrgIdAndOwnerId(orgA, memberId)).thenReturn(false);
        when(orgMemberClient.getMyOrganizations()).thenThrow(new RestClientException("connection refused"));

        assertThrows(OrgServiceUnavailableException.class,
                () -> accessEvaluator.hasOrgPermission(orgA, BoardPermission.Names.CAN_LIST_BOARD));
    }

    @Test
    void hasBoardPermission_shouldAllowPlatformAuthorityWithoutBoardLookup() {
        setAuthenticatedMember(memberId, BoardPermission.Names.CAN_DELETE_BOARD);

        assertTrue(accessEvaluator.hasBoardPermission(boardId, BoardPermission.Names.CAN_DELETE_BOARD));
        verifyNoInteractions(boardRepository, boardMemberRepository, organizationRepository, roleRepository, orgMemberClient);
    }

    @Test
    void hasBoardPermission_shouldAllowBoardMemberWithMatchingPermissionWithoutCallingOrgService() {
        Role boardMemberRole = roleWithPermissions(
                BoardRole.BOARD_MEMBER.name(), 6L,
                BoardPermission.Names.CAN_CREATE_TASK,
                BoardPermission.Names.CAN_READ_BOARD
        );
        BoardMember membership = BoardMember.builder()
                .boardId(boardId)
                .memberId(memberId)
                .role(boardMemberRole)
                .build();

        when(boardMemberRepository.findByBoardIdAndMemberId(boardId, memberId))
                .thenReturn(Optional.of(membership));
        when(roleRepository.findWithPermissionsByRoleName(BoardRole.BOARD_MEMBER.name()))
                .thenReturn(Optional.of(boardMemberRole));

        assertTrue(accessEvaluator.hasBoardPermission(boardId, BoardPermission.Names.CAN_CREATE_TASK));
        verifyNoInteractions(boardRepository, organizationRepository, orgMemberClient);
    }

    @Test
    void hasBoardPermission_shouldFallBackToOrgRoleWhenBoardRoleDoesNotGrantPermission() {
        Role boardAdminRole = roleWithPermissions(
                BoardRole.BOARD_ADMIN.name(), 5L,
                BoardPermission.Names.CAN_UPDATE_BOARD
        );
        Role orgOwnerRole = roleWithPermissions(
                "ORG_OWNER", 2L,
                BoardPermission.Names.CAN_DELETE_BOARD
        );
        BoardMember membership = BoardMember.builder()
                .boardId(boardId)
                .memberId(memberId)
                .role(boardAdminRole)
                .build();
        Board board = Board.builder().boardId(boardId).orgId(orgA).build();

        when(boardMemberRepository.findByBoardIdAndMemberId(boardId, memberId))
                .thenReturn(Optional.of(membership));
        when(roleRepository.findWithPermissionsByRoleName(BoardRole.BOARD_ADMIN.name()))
                .thenReturn(Optional.of(boardAdminRole));
        when(boardRepository.findById(boardId)).thenReturn(Optional.of(board));
        when(organizationRepository.existsByOrgIdAndOwnerId(orgA, memberId)).thenReturn(true);
        when(roleRepository.findWithPermissionsByRoleName("ORG_OWNER")).thenReturn(Optional.of(orgOwnerRole));

        assertTrue(accessEvaluator.hasBoardPermission(boardId, BoardPermission.Names.CAN_DELETE_BOARD));
    }

    @Test
    void hasBoardPermission_shouldDenyWhenNeitherBoardNorOrgRoleGrantsPermission() {
        Role viewerRole = roleWithPermissions(
                BoardRole.BOARD_VIEWER.name(), 7L,
                BoardPermission.Names.CAN_READ_BOARD
        );
        Role orgMemberRole = roleWithPermissions(
                "ORG_MEMBER", 4L,
                BoardPermission.Names.CAN_READ_BOARD
        );
        BoardMember membership = BoardMember.builder()
                .boardId(boardId)
                .memberId(memberId)
                .role(viewerRole)
                .build();
        Board board = Board.builder().boardId(boardId).orgId(orgA).build();
        UserOrganizationDTO orgMembership = UserOrganizationDTO.builder()
                .orgId(orgA)
                .orgMemberRole("ORG_MEMBER")
                .memberAccountStatus("ACCEPTED")
                .build();

        when(boardMemberRepository.findByBoardIdAndMemberId(boardId, memberId))
                .thenReturn(Optional.of(membership));
        when(roleRepository.findWithPermissionsByRoleName(BoardRole.BOARD_VIEWER.name()))
                .thenReturn(Optional.of(viewerRole));
        when(boardRepository.findById(boardId)).thenReturn(Optional.of(board));
        when(organizationRepository.existsByOrgIdAndOwnerId(orgA, memberId)).thenReturn(false);
        when(orgMemberClient.getMyOrganizations()).thenReturn(List.of(orgMembership));
        when(roleRepository.findWithPermissionsByRoleName("ORG_MEMBER")).thenReturn(Optional.of(orgMemberRole));

        assertFalse(accessEvaluator.hasBoardPermission(boardId, BoardPermission.Names.CAN_CREATE_TASK));
    }

    private void setAuthenticatedMember(UUID id, String... authorities) {
        List<SimpleGrantedAuthority> granted = Arrays.stream(authorities)
                .map(SimpleGrantedAuthority::new)
                .toList();
        TestingAuthenticationToken auth = new TestingAuthenticationToken(id.toString(), null, granted);
        auth.setAuthenticated(true);
        SecurityContextHolder.getContext().setAuthentication(auth);
    }

    private Role roleWithPermissions(String roleName, long roleId, String... permissionNames) {
        Role role = BoardMemberTestDataFactory.createRole(roleName, roleId);
        Set<Permission> permissions = Arrays.stream(permissionNames)
                .map(name -> Permission.builder().permissionName(name).build())
                .collect(Collectors.toSet());
        role.setPermissions(permissions);
        return role;
    }
}
