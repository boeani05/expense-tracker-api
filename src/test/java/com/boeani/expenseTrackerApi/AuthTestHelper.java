package com.boeani.expenseTrackerApi;

import com.jayway.jsonpath.JsonPath;
import org.springframework.test.web.servlet.MockMvc;

import static com.boeani.expenseTrackerApi.TestData.TEST_EMAIL;
import static com.boeani.expenseTrackerApi.TestData.TEST_PASSWORD;

public final class AuthTestHelper {

    private AuthTestHelper() {
    }

    public static String registerAndLogin(MockMvc mockMvc) throws Exception {
        return registerAndLogin(mockMvc, TEST_EMAIL);
    }

    public static String registerAndLogin(MockMvc mockMvc, String email) throws Exception {
        mockMvc.perform(AuthTestRequests.register(email, TEST_PASSWORD));

        String responseBody = mockMvc.perform(AuthTestRequests.login(email, TEST_PASSWORD))
                .andReturn()
                .getResponse()
                .getContentAsString();

        return JsonPath.read(responseBody, "$.token");
    }
}
