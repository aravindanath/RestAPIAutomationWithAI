package pages;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

import java.time.Duration;

/**
 * Page object representing a signed-in Amazon account page (partial).
 */
public class AccountPage extends BasePage {

    private final By searchBox = By.id("twotabsearchtextbox");
    private final By greeting = By.id("nav-link-accountList-nav-line-1");
    private final By authError = By.id("auth-error-message-box");

    public AccountPage(WebDriver driver, Duration explicitWait) {
        super(driver, explicitWait);
    }

    public boolean isSearchBoxVisible() {
        return isElementVisible(searchBox);
    }

    public String getGreetingText() {
        if (!driver.findElements(greeting).isEmpty()) {
            return driver.findElement(greeting).getText();
        }
        return "";
    }

    public boolean hasAuthError() {
        return isElementVisible(authError);
    }

    public String getAuthErrorText() {
        if (hasAuthError()) {
            return driver.findElement(authError).getText();
        }
        return "";
    }
}

