package pages;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

import java.time.Duration;

/**
 * Page object for the Amazon home page (partial).
 */
public class HomePage extends BasePage {

    private final String url = "https://www.amazon.in/";
    private final By accountList = By.id("nav-link-accountList");

    public HomePage(WebDriver driver, Duration explicitWait) {
        super(driver, explicitWait);
    }

    public HomePage goTo() {
        driver.get(url);
        return this;
    }

    /**
     * Clicks the "Account & Lists" and returns the SignInPage object.
     */
    public SignInPage clickAccountList() {
        clickWhenClickable(accountList);
        return new SignInPage(driver, getExplicitWait());
    }
}
