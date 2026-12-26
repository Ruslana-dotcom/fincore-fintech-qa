package portfolio.ui;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;

public class SignInPage {
    private final WebDriver driver;
    private final WebDriverWait wait;

    private final By username = By.cssSelector("[data-testid='username']");
    private final By password = By.cssSelector("[data-testid='password']");
    private final By submit = By.cssSelector("[data-testid='sign-in']");
    private final By heading = By.cssSelector("[data-testid='page-heading']");

    public SignInPage(WebDriver driver) {
        this.driver = driver;
        this.wait = new WebDriverWait(driver, Duration.ofSeconds(10));
    }

    public SignInPage open(String baseUrl) {
        driver.get(baseUrl + "/login");
        wait.until(ExpectedConditions.visibilityOfElementLocated(username));
        return this;
    }

    public SignInPage signIn(String user, String secret) {
        driver.findElement(username).sendKeys(user);
        driver.findElement(password).sendKeys(secret);
        driver.findElement(submit).click();
        return this;
    }

    public void waitForHeading(String text) {
        wait.until(ExpectedConditions.textToBe(heading, text));
    }
}
