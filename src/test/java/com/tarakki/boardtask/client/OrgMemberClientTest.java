package com.tarakki.boardtask.client;

import com.tarakki.common.dto.OrgMemberDTO;
import com.tarakki.common.dto.UserOrganizationDTO;
import com.tarakki.common.exceptionHandling.OrganizationNotFoundException;
import com.tarakki.boardtask.util.BoardMemberTestDataFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class OrgMemberClientTest {

        @Mock
        private RestClient orgServiceRestClient;

        @Mock
        private RestClient.RequestHeadersUriSpec<?> requestHeadersUriSpec;

        @Mock
        private RestClient.RequestHeadersSpec<?> requestHeadersSpec;

        @Mock
        private RestClient.ResponseSpec responseSpec;

        private OrgMemberClient orgMemberClient;

        private Long orgId;
        private Long orgMemberId;
        private OrgMemberDTO orgMemberDto;

        @BeforeEach
        void setUp() {
                orgMemberClient = new OrgMemberClient(orgServiceRestClient);
                ReflectionTestUtils.setField(orgMemberClient, "orgApiEndpoint",
                                BoardMemberTestDataFactory.ORG_API_ENDPOINT);
                orgId = BoardMemberTestDataFactory.ORG_ID;
                orgMemberId = BoardMemberTestDataFactory.ORG_MEMBER_ID;
                orgMemberDto = BoardMemberTestDataFactory.createOrgMemberDto();
        }

        private void stubRestClientChain() {
                doReturn(requestHeadersUriSpec).when(orgServiceRestClient).get();
                doReturn(requestHeadersSpec).when(requestHeadersUriSpec)
                                .uri(eq(BoardMemberTestDataFactory.ORG_API_ENDPOINT + "/{orgId}/members"), eq(orgId));
                doReturn(responseSpec).when(requestHeadersSpec).retrieve();
        }

        private static ParameterizedTypeReference<List<OrgMemberDTO>> anyMemberListType() {
                return any();
        }

        @Test
        void findOrgMemberById_shouldReturnMatchingOrgMember() {

                stubRestClientChain();
                when(responseSpec.body(anyMemberListType()))
                                .thenReturn(List.of(orgMemberDto));

                Optional<OrgMemberDTO> result = orgMemberClient.findOrgMemberById(orgId, orgMemberId);

                assertTrue(result.isPresent());
                assertEquals(orgMemberId, result.get().getOrgMemberId());
                assertEquals(BoardMemberTestDataFactory.MEMBER_ID, result.get().getMemberId());
        }

        @Test
        void findOrgMemberById_shouldReturnEmptyWhenOrgMemberIdIsNotInTheOrganization() {

                stubRestClientChain();
                when(responseSpec.body(anyMemberListType()))
                                .thenReturn(List.of(orgMemberDto));

                Optional<OrgMemberDTO> result = orgMemberClient
                                .findOrgMemberById(orgId, BoardMemberTestDataFactory.INVALID_ORG_MEMBER_ID);

                assertTrue(result.isEmpty());
        }

        @Test
        void findOrgMemberById_shouldReturnEmptyWhenOrganizationHasNoMembers() {

                stubRestClientChain();
                when(responseSpec.body(anyMemberListType()))
                                .thenReturn(List.of());

                Optional<OrgMemberDTO> result = orgMemberClient.findOrgMemberById(orgId, orgMemberId);

                assertTrue(result.isEmpty());
        }

        @Test
        void findOrgMemberById_shouldReturnEmptyWhenResponseBodyIsNull() {

                stubRestClientChain();
                when(responseSpec.body(anyMemberListType()))
                                .thenReturn(null);

                Optional<OrgMemberDTO> result = orgMemberClient.findOrgMemberById(orgId, orgMemberId);

                assertTrue(result.isEmpty());
        }

        @Test
        void findOrgMemberById_shouldThrowOrganizationNotFoundExceptionWhenOrganizationDoesNotExist() {

                stubRestClientChain();
                when(responseSpec.body(anyMemberListType()))
                                .thenThrow(HttpClientErrorException.create(
                                                HttpStatus.NOT_FOUND, "Not Found", HttpHeaders.EMPTY, null, null));

                OrganizationNotFoundException exception = assertThrows(OrganizationNotFoundException.class,
                                () -> orgMemberClient.findOrgMemberById(orgId, orgMemberId));

                assertEquals("Organization with id " + orgId + " not found", exception.getMessage());
        }

        @Test
        void findOrgMemberById_shouldPropagateRestClientExceptionWhenError() {

                stubRestClientChain();
                when(responseSpec.body(anyMemberListType()))
                                .thenThrow(new RestClientException("500 Internal Server Error"));

                assertThrows(RestClientException.class,
                                () -> orgMemberClient.findOrgMemberById(orgId, orgMemberId));
        }

        private void stubExistsChain(UUID memberId) {
                doReturn(requestHeadersUriSpec).when(orgServiceRestClient).get();
                doReturn(requestHeadersSpec).when(requestHeadersUriSpec)
                                .uri(eq(BoardMemberTestDataFactory.ORG_API_ENDPOINT
                                                + "/{orgId}/members/{memberId}/exists"),
                                                eq(orgId), eq(memberId));
                doReturn(responseSpec).when(requestHeadersSpec).retrieve();
        }

        @Test
        void isMemberInOrganization_shouldReturnTrueWhenOrganizationServiceSaysMemberExists() {

                UUID memberId = BoardMemberTestDataFactory.MEMBER_ID;
                stubExistsChain(memberId);
                when(responseSpec.body(Boolean.class)).thenReturn(true);

                assertTrue(orgMemberClient.isMemberInOrganization(orgId, memberId));
        }

        @Test
        void isMemberInOrganization_shouldReturnFalseWhenOrganizationServiceSaysMemberDoesNotExist() {

                UUID memberId = BoardMemberTestDataFactory.MEMBER_ID;
                stubExistsChain(memberId);
                when(responseSpec.body(Boolean.class)).thenReturn(false);

                assertFalse(orgMemberClient.isMemberInOrganization(orgId, memberId));
        }

        @Test
        void isMemberInOrganization_shouldReturnFalseWhenResponseBodyIsNull() {

                UUID memberId = BoardMemberTestDataFactory.MEMBER_ID;
                stubExistsChain(memberId);
                when(responseSpec.body(Boolean.class)).thenReturn(null);

                assertFalse(orgMemberClient.isMemberInOrganization(orgId, memberId));
        }

        @Test
        void isMemberInOrganization_shouldPropagateRestClientExceptionWhenError() {

                UUID memberId = BoardMemberTestDataFactory.MEMBER_ID;
                stubExistsChain(memberId);
                when(responseSpec.body(Boolean.class))
                                .thenThrow(new RestClientException("500 Internal Server Error"));

                assertThrows(RestClientException.class,
                                () -> orgMemberClient.isMemberInOrganization(orgId, memberId));
        }

        private void stubMyOrganizationsChain() {
                doReturn(requestHeadersUriSpec).when(orgServiceRestClient).get();
                doReturn(requestHeadersSpec).when(requestHeadersUriSpec)
                                .uri(eq(BoardMemberTestDataFactory.ORG_API_ENDPOINT + "/me"));
                doReturn(responseSpec).when(requestHeadersSpec).retrieve();
        }

        private static ParameterizedTypeReference<List<UserOrganizationDTO>> anyUserOrgListType() {
                return any();
        }

        @Test
        void getMyOrganizations_shouldReturnOrganizationsFromOrgService() {
                UserOrganizationDTO userOrg = UserOrganizationDTO.builder()
                                .orgId(orgId)
                                .orgName("Tarakki Org")
                                .orgMemberId(orgMemberId)
                                .orgMemberRole("ORG_ADMIN")
                                .memberAccountStatus("ACCEPTED")
                                .build();
                stubMyOrganizationsChain();
                when(responseSpec.body(anyUserOrgListType())).thenReturn(List.of(userOrg));

                List<UserOrganizationDTO> result = orgMemberClient.getMyOrganizations();

                assertEquals(1, result.size());
                assertEquals(orgId, result.get(0).getOrgId());
                assertEquals("ORG_ADMIN", result.get(0).getOrgMemberRole());
        }

        @Test
        void getMyOrganizations_shouldReturnEmptyListWhenResponseBodyIsNull() {
                stubMyOrganizationsChain();
                when(responseSpec.body(anyUserOrgListType())).thenReturn(null);

                List<UserOrganizationDTO> result = orgMemberClient.getMyOrganizations();

                assertTrue(result.isEmpty());
        }

        @Test
        void getMyOrganizations_shouldPropagateRestClientExceptionWhenError() {
                stubMyOrganizationsChain();
                when(responseSpec.body(anyUserOrgListType()))
                                .thenThrow(new RestClientException("500 Internal Server Error"));

                assertThrows(RestClientException.class, () -> orgMemberClient.getMyOrganizations());
        }
}
