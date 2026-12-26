package portfolio.api;

import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;

import static io.restassured.module.jsv.JsonSchemaValidator.matchesJsonSchemaInClasspath;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.*;

public class TransferApiTest extends ApiTestBase {

    // Tests run in parallel, so every test that moves money has its own source account.

    @Test
    public void successfulTransferDebitsSender() {
        BigDecimal before = balanceOf("acc-1001");

        api().body(transfer("acc-1001", "25.50", UUID.randomUUID().toString()))
            .when().post("/api/transfers")
            .then()
            .statusCode(201)
            .body("transferId", not(blankOrNullString()))
            .body("status", equalTo("COMPLETED"))
            .body("amount", comparesEqualTo(new BigDecimal("25.50")));

        assertThat(balanceOf("acc-1001"), comparesEqualTo(before.subtract(new BigDecimal("25.50"))));
    }

    @Test
    public void repeatedRequestWithSameKeyDoesNotChargeTwice() {
        Map<String, Object> request = transfer("acc-1003", "40.00", UUID.randomUUID().toString());
        BigDecimal before = balanceOf("acc-1003");

        String firstId = api().body(request)
            .when().post("/api/transfers")
            .then().statusCode(201)
            .extract().path("transferId");

        api().body(request)
            .when().post("/api/transfers")
            .then().statusCode(200)
            .body("transferId", equalTo(firstId));

        assertThat(balanceOf("acc-1003"), comparesEqualTo(before.subtract(new BigDecimal("40.00"))));
    }

    @Test
    public void transferAboveBalanceIsRejected() {
        BigDecimal before = balanceOf("acc-low-balance");

        api().body(transfer("acc-low-balance", "99999.00", UUID.randomUUID().toString()))
            .when().post("/api/transfers")
            .then()
            .statusCode(409)
            .body(matchesJsonSchemaInClasspath("schemas/business-error.schema.json"))
            .body("code", equalTo("INSUFFICIENT_FUNDS"));

        assertThat(balanceOf("acc-low-balance"), comparesEqualTo(before));
    }

    @DataProvider
    public Object[][] invalidAmounts() {
        return new Object[][] {{"0"}, {"-10.00"}};
    }

    @Test(dataProvider = "invalidAmounts")
    public void nonPositiveAmountIsRejected(String amount) {
        api().body(transfer("acc-1001", amount, UUID.randomUUID().toString()))
            .when().post("/api/transfers")
            .then()
            .statusCode(400)
            .body("code", equalTo("INVALID_REQUEST"));
    }

    private Map<String, Object> transfer(String from, String amount, String key) {
        return Map.of(
                "fromAccount", from,
                "toAccount", "acc-2002",
                "amount", new BigDecimal(amount),
                "currency", "EUR",
                "idempotencyKey", key);
    }

    private BigDecimal balanceOf(String account) {
        return api().when().get("/api/accounts/{id}/balance", account)
            .then().statusCode(200)
            .extract().path("available");
    }
}
