package pages;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

import java.time.Duration;

/**
 * Page object representing the Amazon sign-in page.
 */
public class SignInPage extends BasePage {

    private final By emailField = By.id("ap_email");
    private final By continueBtn = By.id("continue");
    private final By passwordField = By.id("ap_password");
    private final By signInBtn = By.id("signInSubmit");
    private final By authError = By.id("auth-error-message-box");

    public SignInPage(WebDriver driver, Duration explicitWait) {
        super(driver, explicitWait);
    }

    public SignInPage enterEmailAndContinue(String email) {
        waitForVisible(emailField).clear();
        driver.findElement(emailField).sendKeys(email);
        clickWhenClickable(continueBtn);
        return this;
    }

    public SignInPage enterPasswordAndSignIn(String password) {
        waitForVisible(passwordField).clear();
        driver.findElement(passwordField).sendKeys(password);
        clickWhenClickable(signInBtn);
        return this;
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

