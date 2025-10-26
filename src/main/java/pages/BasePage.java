package pages;

import org.openqa.selenium.By;
import org.openqa.selenium.StaleElementReferenceException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;

/**
 * Minimal base page providing commonly used wait helpers.
 */
public class BasePage {
    protected WebDriver driver;
    protected WebDriverWait wait;
    protected Duration explicitWait;

    public BasePage(WebDriver driver, Duration explicitWait) {
        this.driver = driver;
        this.explicitWait = explicitWait;
        this.wait = new WebDriverWait(driver, explicitWait);
    }

    public Duration getExplicitWait() {
        return explicitWait;
    }

    protected WebElement waitForVisible(By locator) {
        return wait.until(ExpectedConditions.visibilityOfElementLocated(locator));
    }

    protected void clickWhenClickable(By locator) {
        wait.until(ExpectedConditions.elementToBeClickable(locator)).click();
    }

    protected boolean isElementVisible(By locator) {
        try {
            return !driver.findElements(locator).isEmpty() && driver.findElement(locator).isDisplayed();
        } catch (StaleElementReferenceException e) {
            return false;
        }
    }
}
