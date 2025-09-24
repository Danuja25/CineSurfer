package org.danuja25.cinesurfer.crawler;

import java.io.File;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicReference;
import org.danuja25.cinesurfer.config.WebDriverConfig;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.springframework.stereotype.Component;

@Component
public class CSWebDriver {

    private final WebDriverConfig config;
    private final AtomicReference<ChromeDriver> driverRef = new AtomicReference<>();

    public CSWebDriver(WebDriverConfig config) {
        this.config = config;
    }

    public ChromeDriver getDriver() {
        ChromeDriver existing = driverRef.get();
        if (existing != null) {
            return existing;
        }
        synchronized (driverRef) {
            ChromeDriver driver = driverRef.get();
            if (driver == null) {
                driver = initialize();
                driverRef.set(driver);
            }
            return Objects.requireNonNull(driverRef.get());
        }
    }

    private ChromeDriver initialize() {
        if (config.getChromeDriverPath() != null && !config.getChromeDriverPath().isBlank()) {
            System.setProperty("webdriver.chrome.driver", config.getChromeDriverPath());
        }
        ChromeOptions options = new ChromeOptions();
        if (config.getChromeOptions() != null) {
            config.getChromeOptions().forEach(options::addArguments);
        }
        if (config.getExtensionPath() != null && !config.getExtensionPath().isBlank()) {
            File extension = new File(config.getExtensionPath());
            if (extension.exists()) {
                options.addExtensions(extension);
            }
        }
        return new ChromeDriver(options);
    }
}
