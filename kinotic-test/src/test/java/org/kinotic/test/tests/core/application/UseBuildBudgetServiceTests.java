package org.kinotic.test.tests.core.application;

import org.junit.jupiter.api.Test;
import org.kinotic.domain.api.ee.exceptions.UseUnavailableException;
import org.kinotic.domain.api.ee.services.use.UseBuildBudgetService;
import org.kinotic.domain.api.ee.model.use.UseTokenUsage;
import org.kinotic.test.support.kinotic.KinoticTestBase;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.concurrent.ExecutionException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Verifies the weekly build budget of the User Specific Experience: an organization builds within its guarantee
 * whatever the others spent, and is refused once it spent its guarantee and its share of the week's budget.
 */
@SpringBootTest(properties = {"kinotic.domain.use.build.weeklyBudget=4",
                              "kinotic.domain.use.build.organizationWeeklyGuarantee=0.5",
                              "kinotic.domain.use.build.outputTokenPrice=20"})
public class UseBuildBudgetServiceTests extends KinoticTestBase {

    @Autowired
    private UseBuildBudgetService buildBudgetService;

    @Test
    public void anOrganizationBuildsWithinItsGuaranteeAndNoFurtherThanItsShare() throws Exception {
        String organizationId = "budget-org-" + suffix();
        await(buildBudgetService.requireBudget(organizationId));

        // 10,000 generated tokens at 20 dollars a million cost 20 cents, within the guarantee
        assertEquals(200_000, buildBudgetService.costOf(new UseTokenUsage(0, 0, 0, 10_000)));
        await(buildBudgetService.recordSpend(organizationId, new UseTokenUsage(0, 0, 0, 10_000)));
        await(buildBudgetService.requireBudget(organizationId));

        // a dollar more passes the guarantee and a quarter of the week's four dollars
        await(buildBudgetService.recordSpend(organizationId, new UseTokenUsage(0, 0, 0, 50_000)));
        ExecutionException refused = assertThrows(ExecutionException.class, () -> await(buildBudgetService.requireBudget(organizationId)));
        assertInstanceOf(UseUnavailableException.class, refused.getCause());

        // what one organization spent leaves another its guarantee
        await(buildBudgetService.requireBudget("budget-org-" + suffix()));
    }
}
