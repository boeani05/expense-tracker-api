package com.boeani.expenseTrackerApi;

import com.boeani.expenseTrackerApi.dtos.PatchExpenseRequest;
import com.boeani.expenseTrackerApi.dtos.TimeFilter;
import com.boeani.expenseTrackerApi.entities.Category;
import com.jayway.jsonpath.JsonPath;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Date;

import static com.boeani.expenseTrackerApi.TestData.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@Import(TestcontainersConfiguration.class)
public class ExpenseEndpointTests {

    @TestConfiguration
    static class FixedClockConfig {

        @Bean
        @Primary
        Clock fixedClock() {
            return Clock.fixed(Instant.parse("2026-10-01T23:30:00Z"), ZoneOffset.UTC);
        }
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private Clock clock;

    @Value("${jwt.secret}")
    private String secret;

    @Test
    void callingAnyExpensesEndpointWithNoJwtShouldBeRejected() throws Exception {
        mockMvc.perform(post("/expenses")).andExpect(status().isUnauthorized());
    }

    @Test
    void callingExpensesEndpointWithValidJwtShouldBeSuccessful() throws Exception {
        String jwt = AuthTestHelper.registerAndLogin(mockMvc);

        mockMvc.perform(ExpenseTestRequests.listExpenses(jwt)).andExpect(status().isOk());
    }

    @Test
    void corruptJwtShouldBeRejected() throws Exception {
        String jwt = AuthTestHelper.registerAndLogin(mockMvc);

        String corruptedJwt = jwt.substring(0, jwt.length() - 1);

        mockMvc.perform(ExpenseTestRequests.listExpenses(corruptedJwt)).andExpect(status().isUnauthorized());
    }

    @Test
    void expiredTokenShouldBeRejected() throws Exception {
        Date now = new Date();

        Date issuedAt = new Date(now.getTime() - 660_000L);
        Date expiration = new Date(now.getTime() - 60_000L);

        String expiredJwt = Jwts.builder().subject(TEST_EMAIL).signWith(Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8))).issuedAt(issuedAt).expiration(expiration).compact();

        mockMvc.perform(ExpenseTestRequests.listExpenses(expiredJwt)).andExpect(status().isUnauthorized());
    }

    @Test
    void creatingExpenseResponseBodyShouldBeFilledCorrectly() throws Exception {
        String jwt = AuthTestHelper.registerAndLogin(mockMvc);

        mockMvc.perform(ExpenseTestRequests.createExpense(jwt, TEST_AMOUNT, TEST_CATEGORY, TEST_DESCRIPTION, TEST_DATE)).andExpect(status().isCreated()).andExpect(jsonPath("$.id").exists()).andExpect(jsonPath("$.amount").value(TEST_AMOUNT.doubleValue())).andExpect(jsonPath("$.category").value(TEST_CATEGORY.name())).andExpect(jsonPath("$.description").value(TEST_DESCRIPTION)).andExpect(jsonPath("$.expenseDate").value(TEST_DATE.toString()));
    }

    @Test
    void creatingExpenseWithNullAmountShouldBeRejected() throws Exception {
        String jwt = AuthTestHelper.registerAndLogin(mockMvc);

        mockMvc.perform(ExpenseTestRequests.createExpense(jwt, null, TEST_CATEGORY, TEST_DESCRIPTION, TEST_DATE)).andExpect(status().isBadRequest());
    }

    @Test
    void creatingExpenseWithNullCategoryShouldBeRejected() throws Exception {
        String jwt = AuthTestHelper.registerAndLogin(mockMvc);

        mockMvc.perform(ExpenseTestRequests.createExpense(jwt, TEST_AMOUNT, (Category) null, TEST_DESCRIPTION, TEST_DATE)).andExpect(status().isBadRequest());
    }

    @Test
    void creatingExpenseWithNullDescriptionShouldBeRejected() throws Exception {
        String jwt = AuthTestHelper.registerAndLogin(mockMvc);

        mockMvc.perform(ExpenseTestRequests.createExpense(jwt, TEST_AMOUNT, TEST_CATEGORY, null, TEST_DATE)).andExpect(status().isBadRequest());
    }

    @Test
    void creatingExpenseWithEmptyDescriptionShouldBeCreated() throws Exception {
        String jwt = AuthTestHelper.registerAndLogin(mockMvc);

        mockMvc.perform(ExpenseTestRequests.createExpense(jwt, TEST_AMOUNT, TEST_CATEGORY, "", TEST_DATE)).andExpect(status().isCreated());
    }

    @Test
    void creatingExpenseWithNullExpenseDateShouldBeRejected() throws Exception {
        String jwt = AuthTestHelper.registerAndLogin(mockMvc);

        mockMvc.perform(ExpenseTestRequests.createExpense(jwt, TEST_AMOUNT, TEST_CATEGORY, TEST_DESCRIPTION, null)).andExpect(status().isBadRequest());
    }

    @Test
    void creatingExpenseWithZeroAmountShouldBeCreated() throws Exception {
        String jwt = AuthTestHelper.registerAndLogin(mockMvc);

        mockMvc.perform(ExpenseTestRequests.createExpense(jwt, new BigDecimal("0.00"), TEST_CATEGORY, TEST_DESCRIPTION, TEST_DATE)).andExpect(status().isCreated());
    }

    @Test
    void creatingExpenseWithNegativeAmountShouldBeRejected() throws Exception {
        String jwt = AuthTestHelper.registerAndLogin(mockMvc);

        mockMvc.perform(ExpenseTestRequests.createExpense(jwt, SMALLEST_NEGATIVE_AMOUNT, TEST_CATEGORY, TEST_DESCRIPTION, TEST_DATE)).andExpect(status().isBadRequest());
    }

    @Test
    void creatingExpenseTomorrowShouldBeRejected() throws Exception {
        String jwt = AuthTestHelper.registerAndLogin(mockMvc);

        mockMvc.perform(ExpenseTestRequests.createExpense(jwt, TEST_AMOUNT, TEST_CATEGORY, TEST_DESCRIPTION, LocalDate.now(clock).plusDays(1))).andExpect(status().isBadRequest());
    }

    @Test
    void creatingExpenseTodayShouldBeCreated() throws Exception {
        String jwt = AuthTestHelper.registerAndLogin(mockMvc);

        mockMvc.perform(ExpenseTestRequests.createExpense(jwt, TEST_AMOUNT, TEST_CATEGORY, TEST_DESCRIPTION, LocalDate.now(clock))).andExpect(status().isCreated());
    }

    @Test
    void creatingExpenseWithNonexistentCategoryShouldBeRejected() throws Exception {
        String jwt = AuthTestHelper.registerAndLogin(mockMvc);

        mockMvc.perform(ExpenseTestRequests.createExpense(jwt, TEST_AMOUNT, "FOOD", TEST_DESCRIPTION, TEST_DATE)).andExpect(status().isBadRequest());
    }

    @Test
    void listingExpensesShouldReturnCreatedExpense() throws Exception {
        String jwt = AuthTestHelper.registerAndLogin(mockMvc);

        mockMvc.perform(ExpenseTestRequests.createExpense(jwt, TEST_AMOUNT, TEST_CATEGORY, TEST_DESCRIPTION, TEST_DATE));

        mockMvc.perform(ExpenseTestRequests.listExpenses(jwt))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].amount").value(TEST_AMOUNT.doubleValue()))
                .andExpect(jsonPath("$[0].category").value(TEST_CATEGORY.name()))
                .andExpect(jsonPath("$[0].description").value(TEST_DESCRIPTION))
                .andExpect(jsonPath("$[0].expenseDate").value(TEST_DATE.toString()))
                .andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void listingOtherUserEmailExpensesShouldReturnNoExpenses() throws Exception {
        String ownerJwt = AuthTestHelper.registerAndLogin(mockMvc);
        String otherUserJwt = AuthTestHelper.registerAndLogin(mockMvc, OTHER_USER_EMAIL);

        mockMvc.perform(ExpenseTestRequests.createExpense(ownerJwt, TEST_AMOUNT, TEST_CATEGORY, TEST_DESCRIPTION, TEST_DATE));
        mockMvc.perform(ExpenseTestRequests.listExpenses(otherUserJwt)).andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void listingExpensesShouldReturnNewestFirst() throws Exception {
        LocalDate yesterday = TEST_DATE.minusDays(1L);

        String jwt = AuthTestHelper.registerAndLogin(mockMvc);

        mockMvc.perform(ExpenseTestRequests.createExpense(jwt, TEST_AMOUNT, TEST_CATEGORY, TEST_DESCRIPTION, yesterday));
        mockMvc.perform(ExpenseTestRequests.createExpense(jwt, TEST_AMOUNT, TEST_CATEGORY, TEST_DESCRIPTION, TEST_DATE));

        mockMvc.perform(ExpenseTestRequests.listExpenses(jwt))
                .andExpect(jsonPath("$[0].expenseDate").value(TEST_DATE.toString()))
                .andExpect(jsonPath("$[1].expenseDate").value(yesterday.toString()));
    }

    @Test
    void deletingExpenseShouldBeSuccessful() throws Exception {
        String jwt = AuthTestHelper.registerAndLogin(mockMvc);

        Integer expenseId = createExpenseAndReturnId(jwt);

        mockMvc.perform(ExpenseTestRequests.deleteExpense(jwt, expenseId.longValue()))
                .andExpect(status().isNoContent());

        mockMvc.perform(ExpenseTestRequests.listExpenses(jwt))
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void deletingOtherUsersExpenseShouldBeRejected() throws Exception {
        String ownerJwt = AuthTestHelper.registerAndLogin(mockMvc);
        String otherUserJwt = AuthTestHelper.registerAndLogin(mockMvc, OTHER_USER_EMAIL);

        Integer expenseId = createExpenseAndReturnId(ownerJwt);

        mockMvc.perform(ExpenseTestRequests.deleteExpense(otherUserJwt, expenseId.longValue()))
                .andExpect(status().isNotFound());

        mockMvc.perform(ExpenseTestRequests.listExpenses(ownerJwt))
                .andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void deletingExpenseThatDoesntExistShouldBeRejected() throws Exception {
        String jwt = AuthTestHelper.registerAndLogin(mockMvc);

        mockMvc.perform(ExpenseTestRequests.deleteExpense(jwt, NONEXISTENT_EXPENSE_ID))
                .andExpect(status().isNotFound());
    }

    @Test
    void patchingAmountShouldOnlyChangeAmount() throws Exception {
        String jwt = AuthTestHelper.registerAndLogin(mockMvc);

        Integer expenseId = createExpenseAndReturnId(jwt);

        mockMvc.perform(ExpenseTestRequests.editExpense(jwt, expenseId.longValue(), new PatchExpenseRequest(NEW_TEST_AMOUNT, null, null, null)))
                .andExpect(status().isOk());

        expectFirstExpense(jwt, NEW_TEST_AMOUNT, TEST_CATEGORY, TEST_DESCRIPTION, TEST_DATE);
    }

    @Test
    void patchingCategoryShouldOnlyChangeCategory() throws Exception {
        String jwt = AuthTestHelper.registerAndLogin(mockMvc);

        Integer expenseId = createExpenseAndReturnId(jwt);

        mockMvc.perform(ExpenseTestRequests.editExpense(jwt, expenseId.longValue(), new PatchExpenseRequest(null, NEW_TEST_CATEGORY, null, null)))
                .andExpect(status().isOk());

        expectFirstExpense(jwt, TEST_AMOUNT, NEW_TEST_CATEGORY, TEST_DESCRIPTION, TEST_DATE);
    }

    @Test
    void patchingDescriptionShouldOnlyChangeDescription() throws Exception {
        String jwt = AuthTestHelper.registerAndLogin(mockMvc);

        Integer expenseId = createExpenseAndReturnId(jwt);

        mockMvc.perform(ExpenseTestRequests.editExpense(jwt, expenseId.longValue(), new PatchExpenseRequest(null, null, NEW_TEST_DESCRIPTION, null)))
                .andExpect(status().isOk());

        expectFirstExpense(jwt, TEST_AMOUNT, TEST_CATEGORY, NEW_TEST_DESCRIPTION, TEST_DATE);
    }

    @Test
    void patchingExpenseDateShouldOnlyChangeExpenseDate() throws Exception {
        String jwt = AuthTestHelper.registerAndLogin(mockMvc);

        Integer expenseId = createExpenseAndReturnId(jwt);

        mockMvc.perform(ExpenseTestRequests.editExpense(jwt, expenseId.longValue(), new PatchExpenseRequest(null, null, null, NEW_TEST_DATE)))
                .andExpect(status().isOk());

        expectFirstExpense(jwt, TEST_AMOUNT, TEST_CATEGORY, TEST_DESCRIPTION, NEW_TEST_DATE);
    }

    @Test
    void patchingExpenseDateInFutureShouldBeRejected() throws Exception {
        String jwt = AuthTestHelper.registerAndLogin(mockMvc);

        Integer expenseId = createExpenseAndReturnId(jwt);

        mockMvc.perform(ExpenseTestRequests.editExpense(jwt, expenseId.longValue(), new PatchExpenseRequest(null, null, null, TEST_DATE.plusDays(1))))
                .andExpect(status().isBadRequest());

        expectFirstExpense(jwt, TEST_AMOUNT, TEST_CATEGORY, TEST_DESCRIPTION, TEST_DATE);
    }

    @Test
    void patchingOtherUsersExpenseShouldBeRejected() throws Exception {
        String ownerJwt = AuthTestHelper.registerAndLogin(mockMvc);
        String otherUserJwt = AuthTestHelper.registerAndLogin(mockMvc, OTHER_USER_EMAIL);

        Integer expenseId = createExpenseAndReturnId(ownerJwt);

        mockMvc.perform(ExpenseTestRequests.editExpense(otherUserJwt, expenseId.longValue(), new PatchExpenseRequest(NEW_TEST_AMOUNT, NEW_TEST_CATEGORY, NEW_TEST_DESCRIPTION, NEW_TEST_DATE)))
                .andExpect(status().isNotFound());

        expectFirstExpense(ownerJwt, TEST_AMOUNT, TEST_CATEGORY, TEST_DESCRIPTION, TEST_DATE);
    }

    @Test
    void patchingNegativeAmountShouldBeRejected() throws Exception {
        String jwt = AuthTestHelper.registerAndLogin(mockMvc);

        Integer expenseId = createExpenseAndReturnId(jwt);

        mockMvc.perform(ExpenseTestRequests.editExpense(jwt, expenseId.longValue(), new PatchExpenseRequest(SMALLEST_NEGATIVE_AMOUNT, null, null, null)))
                .andExpect(status().isBadRequest());

        expectFirstExpense(jwt, TEST_AMOUNT, TEST_CATEGORY, TEST_DESCRIPTION, TEST_DATE);
    }

    @Test
    void patchingExpenseThatDoesntExistShouldBeRejected() throws Exception {
        String jwt = AuthTestHelper.registerAndLogin(mockMvc);

        mockMvc.perform(ExpenseTestRequests.editExpense(jwt, NONEXISTENT_EXPENSE_ID, new PatchExpenseRequest(NEW_TEST_AMOUNT, null, null, null)))
                .andExpect(status().isNotFound());
    }

    @Test
    void listingExpensesWithTimeFilterLastWeekShouldBeSuccessful() throws Exception {
        expectExpensesWithinPeriod(SEVEN_DAYS, FOURTEEN_DAYS, TimeFilter.LAST_WEEK);
    }

    @Test
    void listingExpensesWithTimeFilterLastMonthShouldBeSuccessful() throws Exception {
        expectExpensesWithinPeriod(THIRTY_DAYS, SIXTY_DAYS, TimeFilter.LAST_MONTH);
    }

    @Test
    void listingExpensesWithTimeFilterLastThreeMonthsShouldBeSuccessful() throws Exception {
        expectExpensesWithinPeriod(NINETY_DAYS, ONE_HUNDRED_TWENTY_DAYS, TimeFilter.LAST_THREE_MONTHS);
    }

    @Test
    void listingExpensesWithTimeFilterCustomShouldBeSuccessful() throws Exception {
        String jwt = AuthTestHelper.registerAndLogin(mockMvc);

        mockMvc.perform(ExpenseTestRequests.createExpense(jwt, TEST_AMOUNT, TEST_CATEGORY, TEST_DESCRIPTION, TEST_DATE.minusDays(ONE_DAY)));
        mockMvc.perform(ExpenseTestRequests.createExpense(jwt, TEST_AMOUNT, TEST_CATEGORY, TEST_DESCRIPTION, TEST_DATE.minusDays(SEVEN_DAYS)));
        mockMvc.perform(ExpenseTestRequests.createExpense(jwt, TEST_AMOUNT, TEST_CATEGORY, TEST_DESCRIPTION, TEST_DATE));

        mockMvc.perform(ExpenseTestRequests.listExpensesWithTimeFilter(jwt, TimeFilter.CUSTOM, TEST_DATE.minusDays(TWO_DAYS), TEST_DATE.minusDays(ONE_DAY)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void listingExpenseWithEmptyTimeFilterShouldBeSuccessful() throws Exception {
        String jwt = AuthTestHelper.registerAndLogin(mockMvc);

        mockMvc.perform(ExpenseTestRequests.createExpense(jwt, TEST_AMOUNT, TEST_CATEGORY, TEST_DESCRIPTION, TEST_DATE));
        mockMvc.perform(ExpenseTestRequests.createExpense(jwt, TEST_AMOUNT, TEST_CATEGORY, TEST_DESCRIPTION, TEST_DATE.minusDays(ONE_HUNDRED_TWENTY_DAYS)));

        mockMvc.perform(ExpenseTestRequests.listExpensesWithTimeFilter(jwt, ""))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));
    }

    @Test
    void listingExpenseWithCustomTimeFilterNoBeginShouldBeSuccessful() throws Exception {
        String jwt = AuthTestHelper.registerAndLogin(mockMvc);

        mockMvc.perform(ExpenseTestRequests.createExpense(jwt, TEST_AMOUNT, TEST_CATEGORY, TEST_DESCRIPTION, TEST_DATE.minusDays(SEVEN_DAYS)));
        mockMvc.perform(ExpenseTestRequests.createExpense(jwt, TEST_AMOUNT, TEST_CATEGORY, TEST_DESCRIPTION, TEST_DATE));

        mockMvc.perform(ExpenseTestRequests.listExpensesWithTimeFilterNoBegin(jwt, TimeFilter.CUSTOM, TEST_DATE.minusDays(SEVEN_DAYS)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void listingExpenseWithCustomTimeFilterNoEndShouldBeSuccessful() throws Exception {
        String jwt = AuthTestHelper.registerAndLogin(mockMvc);

        mockMvc.perform(ExpenseTestRequests.createExpense(jwt, TEST_AMOUNT, TEST_CATEGORY, TEST_DESCRIPTION, TEST_DATE.minusDays(SEVEN_DAYS)));
        mockMvc.perform(ExpenseTestRequests.createExpense(jwt, TEST_AMOUNT, TEST_CATEGORY, TEST_DESCRIPTION, TEST_DATE.minusDays(ONE_HUNDRED_TWENTY_DAYS)));

        mockMvc.perform(ExpenseTestRequests.listExpensesWithTimeFilterNoEnd(jwt, TimeFilter.CUSTOM, TEST_DATE.minusDays(SEVEN_DAYS)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void listingExpenseWithCustomFilterNoBeginNoEndShouldBeSuccessful() throws Exception {
        String jwt = AuthTestHelper.registerAndLogin(mockMvc);

        mockMvc.perform(ExpenseTestRequests.createExpense(jwt, TEST_AMOUNT, TEST_CATEGORY, TEST_DESCRIPTION, TEST_DATE));
        mockMvc.perform(ExpenseTestRequests.createExpense(jwt, TEST_AMOUNT, TEST_CATEGORY, TEST_DESCRIPTION, TEST_DATE.minusDays(ONE_HUNDRED_TWENTY_DAYS)));

        mockMvc.perform(ExpenseTestRequests.listExpensesWithTimeFilter(jwt, TimeFilter.CUSTOM))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));
    }

    @Test
    void listingExpenseWithCustomFilterEndInFutureShouldBeSuccessful() throws Exception {
        String jwt = AuthTestHelper.registerAndLogin(mockMvc);

        mockMvc.perform(ExpenseTestRequests.createExpense(jwt, TEST_AMOUNT, TEST_CATEGORY, TEST_DESCRIPTION, TEST_DATE));
        mockMvc.perform(ExpenseTestRequests.createExpense(jwt, TEST_AMOUNT, TEST_CATEGORY, TEST_DESCRIPTION, TEST_DATE.minusDays(ONE_HUNDRED_TWENTY_DAYS)));

        mockMvc.perform(ExpenseTestRequests.listExpensesWithTimeFilterNoBegin(jwt, TimeFilter.CUSTOM, TEST_DATE.plusDays(ONE_DAY)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));
    }

    @Test
    void listingExpensesWithUnknownTimeFilterShouldBeRejected() throws Exception {
        String jwt = AuthTestHelper.registerAndLogin(mockMvc);

        mockMvc.perform(ExpenseTestRequests.listExpensesWithTimeFilter(jwt, "banana"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void listingExpensesWithCustomFilterInvalidDateShouldBeRejected() throws Exception {
        String jwt = AuthTestHelper.registerAndLogin(mockMvc);

        mockMvc.perform(ExpenseTestRequests.listExpensesWithTimeFilter(jwt, TimeFilter.CUSTOM, INVALID_DATE, TEST_DATE.toString()))
                .andExpect(status().isBadRequest());
    }

    @Test
    void listingExpensesWithCustomFilterEndBeforeBeginShouldBeRejected() throws Exception {
        String jwt = AuthTestHelper.registerAndLogin(mockMvc);

        mockMvc.perform(ExpenseTestRequests.listExpensesWithTimeFilter(jwt, TimeFilter.CUSTOM, TEST_DATE, TEST_DATE.minusDays(SEVEN_DAYS)))
                .andExpect(status().isBadRequest());
    }

    private Integer createExpenseAndReturnId(String jwt) throws Exception {
        String responseBody = mockMvc.perform(ExpenseTestRequests.createExpense(jwt, TEST_AMOUNT, TEST_CATEGORY, TEST_DESCRIPTION, TEST_DATE))
                .andReturn()
                .getResponse()
                .getContentAsString();

        return JsonPath.read(responseBody, "$.id");
    }

    private void expectFirstExpense(String jwt, BigDecimal amount, Category category, String description, LocalDate expenseDate) throws Exception {
        mockMvc.perform(ExpenseTestRequests.listExpenses(jwt))
                .andExpect(jsonPath("$[0].amount").value(amount.doubleValue()))
                .andExpect(jsonPath("$[0].category").value(category.name()))
                .andExpect(jsonPath("$[0].description").value(description))
                .andExpect(jsonPath("$[0].expenseDate").value(expenseDate.toString()));
    }

    private void expectExpensesWithinPeriod(int daysWithinRange, int daysOutOfRange, TimeFilter timeFilter) throws Exception {
        String jwt = AuthTestHelper.registerAndLogin(mockMvc);

        mockMvc.perform(ExpenseTestRequests.createExpense(jwt, TEST_AMOUNT, TEST_CATEGORY, TEST_DESCRIPTION, TEST_DATE.minusDays(daysWithinRange)));
        mockMvc.perform(ExpenseTestRequests.createExpense(jwt, TEST_AMOUNT, TEST_CATEGORY, TEST_DESCRIPTION, TEST_DATE.minusDays(daysOutOfRange)));

        mockMvc.perform(ExpenseTestRequests.listExpensesWithTimeFilter(jwt, timeFilter))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
    }
}