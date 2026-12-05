package com.paytrack;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.*;

import static org.assertj.core.api.Assertions.*;

/**
 * Integration test suite verifying multi-tenant data isolation and authentication security.
 * Ensures that users can only access resources belonging to their assigned tenant.
 */
class TenantIsolationTest extends AbstractIntegrationTest{

    @LocalServerPort int port;

    @Autowired TestRestTemplate rest;
    @Autowired ObjectMapper json;

	/**
     * Test 1: Verifies that an authenticated user from Tenant A can log in and only retrieves
     * invoices belonging to their own tenant when querying the invoices list endpoint.
     *
     * Test Data / Parameters:
     * - Username: "alice" (Finance Manager belonging to Tenant A - Meridian Supplies)
     * - Password: "Passw0rd!" (valid seeded password)
     * - Endpoint: GET /api/v1/invoices with Bearer JWT token
     * - Expected Tenant UUID: "11111111-1111-1111-1111-111111111111"
     */
    @Test
    void userOfTenantA_canLogin_and_sees_onlyOwnInvoices() throws Exception {
        String token = login("alice", "Passw0rd!");
        var res = rest.exchange(url("/api/v1/invoices"), HttpMethod.GET,
                new HttpEntity<>(bearer(token)), String.class);
        JsonNode arr = json.readTree(res.getBody());
        assertThat(arr).isNotEmpty();
        for (JsonNode inv : arr) {
            assertThat(inv.get("tenantId").asText())
                    .isEqualTo("11111111-1111-1111-1111-111111111111");
        }
    }

    /**
     * Test 2: Verifies cross-tenant isolation by ensuring a user from Tenant A cannot fetch
     * a specific invoice belonging to Tenant B by its ID. Expects HTTP 404 Not Found
     * (rather than 403 Forbidden) to prevent leaking the existence of other tenants' resources.
     *
     * Test Data / Parameters:
     * - Username: "alice" (Tenant A)
     * - Password: "Passw0rd!"
     * - Target Resource ID: 3 (Invoice "B-Customer-1", owned by Tenant B - Acme Distributors)
     * - Endpoint: GET /api/v1/invoices/3 with Tenant A's Bearer JWT token
     * - Expected HTTP Status: 404 NOT_FOUND
     */
    @Test
    void userOfTenantA_cannotFetchInvoiceOfTenantB_byId() throws Exception {
        // A-Customer-1 = id 1, A-Customer-2 = id 2, B-Customer-1 = id 3
        String tokenA = login("alice", "Passw0rd!");
        var res = rest.exchange(url("/api/v1/invoices/3"), HttpMethod.GET,
                new HttpEntity<>(bearer(tokenA)), String.class);
        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    /**
     * Test 3: Verifies that authentication fails and rejects login attempts when invalid
     * credentials are provided.
     *
     * Test Data / Parameters:
     * - Username: "alice" (valid username)
     * - Password: "wrong" (invalid password)
     * - Endpoint: POST /api/v1/auth/login with JSON payload
     * - Expected HTTP Status: 401 UNAUTHORIZED
     */
    @Test
    void login_withWrongPassword_returnsUnauthorized() {
        var req = new HttpEntity<>(new LoginBody("alice", "wrong"));
        var res = rest.postForEntity(url("/api/v1/auth/login"), req, String.class);
        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    /**
     * Helper method to authenticate a user against the login endpoint and extract the JWT access token.
     *
     * @param user The username to authenticate (e.g., "alice")
     * @param pass The raw password to authenticate (e.g., "Passw0rd!")
     * @return The extracted Bearer accessToken string
     */
    private String login(String user, String pass) throws Exception {
        var req = new HttpEntity<>(new LoginBody(user, pass));
        var res = rest.postForEntity(url("/api/v1/auth/login"), req, String.class);
        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.OK);
        return json.readTree(res.getBody()).get("accessToken").asText();
    }

    /**
     * Helper method to build the full local server URL for a given API path.
     *
     * @param path Relative API endpoint path (e.g., "/api/v1/invoices")
     * @return Full HTTP URL including the dynamically assigned random server port
     */
    private String url(String path) {
        return "http://localhost:" + port + path;
    }

    /**
     * Helper method to construct HTTP headers containing the Authorization Bearer token.
     *
     * @param token Valid JWT access token
     * @return HttpHeaders configured with Bearer authentication
     */
    private HttpHeaders bearer(String token) {
        HttpHeaders h = new HttpHeaders();
        h.setBearerAuth(token);
        return h;
    }

    /**
     * Request DTO representing the JSON body sent to the login endpoint.
     */
    record LoginBody(String username, String password) {}
}