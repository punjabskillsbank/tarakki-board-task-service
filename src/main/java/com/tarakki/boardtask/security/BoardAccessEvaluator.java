package com.tarakki.boardtask.security;

import com.tarakki.boardtask.client.OrgMemberClient;
import com.tarakki.boardtask.entity.Board;
import com.tarakki.boardtask.entity.BoardMember;
import com.tarakki.boardtask.exception.OrgServiceUnavailableException;
import com.tarakki.boardtask.repository.BoardMemberRepository;
import com.tarakki.boardtask.repository.BoardRepository;
import com.tarakki.boardtask.repository.OrganizationRepository;
import com.tarakki.boardtask.repository.RoleRepository;
import com.tarakki.common.dto.UserOrganizationDTO;
import com.tarakki.common.entity.Role;
import com.tarakki.common.security.CurrentMember;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientException;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Evaluates organization-scoped and board-scoped RBAC permissions for the
 * current authenticated
 * member, combining platform-level JWT authorities with per-board membership
 * and per-organization
 * ownership/membership checks (via organization-service's
 * {@code GET /api/organizations/me}).
 */
@Component("access")
@RequiredArgsConstructor
public class BoardAccessEvaluator {

    private static final String ORG_OWNER_ROLE = "ORG_OWNER";
    private static final String ACCEPTED_STATUS = "ACCEPTED";

    private final BoardRepository boardRepository;
    private final BoardMemberRepository boardMemberRepository;
    private final OrganizationRepository organizationRepository;
    private final RoleRepository roleRepository;
    private final OrgMemberClient orgMemberClient;

    public boolean hasOrgPermission(Long orgId, String permissionName) {
        if (hasPlatformAuthority(permissionName)) {
            return true;
        }
        if (orgId == null) {
            return false;
        }

        UUID memberId = CurrentMember.require();
        return resolveOrgRoleName(orgId, memberId)
                .filter(roleName -> roleHasPermission(roleName, permissionName))
                .isPresent();
    }

    public boolean hasBoardPermission(Long boardId, String permissionName) {
        if (hasPlatformAuthority(permissionName)) {
            return true;
        }
        if (boardId == null) {
            return false;
        }

        UUID memberId = CurrentMember.require();

        Optional<String> boardRoleName = boardMemberRepository.findByBoardIdAndMemberId(boardId, memberId)
                .map(BoardMember::getRole)
                .map(Role::getRoleName);

        if (boardRoleName.filter(roleName -> roleHasPermission(roleName, permissionName)).isPresent()) {
            return true;
        }

        Optional<Board> board = boardRepository.findById(boardId);
        if (board.isEmpty()) {
            return false;
        }

        return resolveOrgRoleName(board.get().getOrgId(), memberId)
                .filter(roleName -> roleHasPermission(roleName, permissionName))
                .isPresent();
    }

    private boolean hasPlatformAuthority(String permissionName) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            return false;
        }
        return authentication.getAuthorities().stream()
                .anyMatch(authority -> permissionName.equals(authority.getAuthority()));
    }

    private Optional<String> resolveOrgRoleName(Long orgId, UUID memberId) {
        if (organizationRepository.existsByOrgIdAndOwnerId(orgId, memberId)) {
            return Optional.of(ORG_OWNER_ROLE);
        }

        List<UserOrganizationDTO> myOrganizations;
        try {
            myOrganizations = orgMemberClient.getMyOrganizations();
        } catch (RestClientException exception) {
            throw new OrgServiceUnavailableException(orgId);
        }

        return myOrganizations.stream()
                .filter(org -> Objects.equals(orgId, org.getOrgId()))
                .filter(org -> ACCEPTED_STATUS.equalsIgnoreCase(org.getMemberAccountStatus()))
                .map(UserOrganizationDTO::getOrgMemberRole)
                .filter(roleName -> roleName != null && !roleName.isBlank())
                .findFirst();
    }

    private boolean roleHasPermission(String roleName, String permissionName) {
        return roleRepository.findWithPermissionsByRoleName(roleName)
                .map(Role::getPermissions)
                .map(permissions -> permissions.stream()
                        .anyMatch(permission -> permissionName.equals(permission.getPermissionName())))
                .orElse(false);
    }
}
