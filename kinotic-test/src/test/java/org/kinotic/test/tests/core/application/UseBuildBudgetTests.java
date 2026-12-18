package org.kinotic.test.tests.core.application;

import org.junit.jupiter.api.Test;
import org.kinotic.domain.api.ee.services.use.UseBuildBudget;
import org.kinotic.domain.api.ee.services.use.UseTokenUsage;
import org.kinotic.domain.api.ee.services.use.UseUnavailableException;
import org.kinotic.test.support.kinotic.KinoticTestBase;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.concurrent.ExecutionException;

import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Verifies the weekly build budget of the User Specific Experience: an organization builds within its guarantee
 * whatever the others spent, and is refused once it spent its guarantee and its share of the week's budget.
 */
@SpringBootTest(properties = {"kinotic.domain.use.build.weeklyBudget=4",
                              "kinotic.domain.use.build.organizationWeeklyGuarantee=0.5",
                              "kinotic.domain.use.build.outputTokenPrice=20"})
public class UseBuildBudgetTests extends KinoticTestBase {

    @Autowired
    private UseBuildBudget buildBudget;

    @Test
    public void anOrganizationBuildsWithinItsGuaranteeAndNoFurtherThanItsShare() throws Exception {
        String organizationId = "budget-org-" + suffix();
        await(buildBudget.requireBudget(organizationId));

        // 10,000 generated tokens at 20 dollars a million cost 20 cents, within the guarantee
        await(buildBudget.recordSpend(organizationId, new UseTokenUsage(0, 0, 0, 10_000)));
        await(buildBudget.requireBudget(organizationId));

        // a dollar more passes the guarantee and a quarter of the week's four dollars
        await(buildBudget.recordSpend(organizationId, new UseTokenUsage(0, 0, 0, 50_000)));
        ExecutionException refused = assertThrows(ExecutionException.class, () -> await(buildBudget.requireBudget(organizationId)));
        assertInstanceOf(UseUnavailableException.class, refused.getCause());

        // what one organization spent leaves another its guarantee
        await(buildBudget.requireBudget("budget-org-" + suffix()));
    }
}
