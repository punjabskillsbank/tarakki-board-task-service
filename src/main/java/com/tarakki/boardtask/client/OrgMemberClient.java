package com.tarakki.boardtask.client;

import com.tarakki.common.dto.OrgMemberDTO;
import com.tarakki.common.dto.UserOrganizationDTO;
import com.tarakki.common.exceptionHandling.OrganizationNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class OrgMemberClient {

    private final RestClient orgServiceRestClient;

    @Value("${org.api.endpoint}")
    private String orgApiEndpoint;

    public Optional<OrgMemberDTO> findOrgMemberById(Long orgId, Long orgMemberId) {

        List<OrgMemberDTO> orgMembers;

        try {
            orgMembers = orgServiceRestClient.get()
                    .uri(orgApiEndpoint + "/{orgId}/members", orgId)
                    .retrieve()
                    .body(new ParameterizedTypeReference<List<OrgMemberDTO>>() {
                    });
        } catch (HttpClientErrorException.NotFound exception) {
            throw new OrganizationNotFoundException(orgId);
        }

        if (orgMembers == null) {
            return Optional.empty();
        }

        return orgMembers.stream()
                .filter(orgMember -> Objects.equals(orgMember.getOrgMemberId(), orgMemberId))
                .findFirst();
    }

    public boolean isMemberInOrganization(Long orgId, UUID memberId) {

        Boolean exists = orgServiceRestClient.get()
                .uri(orgApiEndpoint + "/{orgId}/members/{memberId}/exists", orgId, memberId)
                .retrieve()
                .body(Boolean.class);

        return Boolean.TRUE.equals(exists);
    }

    public List<UserOrganizationDTO> getMyOrganizations() {
        List<UserOrganizationDTO> organizations = orgServiceRestClient.get()
                .uri(orgApiEndpoint + "/me")
                .retrieve()
                .body(new ParameterizedTypeReference<List<UserOrganizationDTO>>() {
                });

        return organizations != null ? organizations : List.of();
    }
}
