package portfolio.ui;

import com.sun.net.httpserver.HttpServer;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.testng.annotations.AfterClass;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;
import portfolio.stub.FakeBankApi;

import java.io.IOException;

public class SignInTest {
    private HttpServer fake;
    private WebDriver driver;

    @BeforeClass
    public void setUp() throws IOException {
        fake = FakeBankApi.start(0);
        driver = new ChromeDriver(new ChromeOptions().addArguments("--headless=new"));
    }

    @Test
    public void userSeesAccountsAfterSignIn() {
        new SignInPage(driver)
                .open("http://localhost:" + fake.getAddress().getPort())
                .signIn("qa_user_001", "not-a-real-password")
                .waitForHeading("Accounts");
    }

    @AfterClass(alwaysRun = true)
    public void tearDown() {
        if (driver != null) {
            driver.quit();
        }
        if (fake != null) {
            fake.stop(0);
        }
    }
}
