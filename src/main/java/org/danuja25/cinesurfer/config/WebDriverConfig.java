package org.danuja25.cinesurfer.config;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Component
@ConfigurationProperties(prefix = "cinesurfer.webdriver")
public class WebDriverConfig {

    private String chromeDriverPath = "drivers/chromedriver.exe";
    private String extensionPath = "extensions/adblock.crx";
    private List<String> chromeOptions = new ArrayList<>(List.of("--headless", "--no-sandbox", "--disable-dev-shm-usage"));

    public String getChromeDriverPath() {
        return chromeDriverPath;
    }

    public void setChromeDriverPath(String chromeDriverPath) {
        this.chromeDriverPath = chromeDriverPath;
    }

    public String getExtensionPath() {
        return extensionPath;
    }

    public void setExtensionPath(String extensionPath) {
        this.extensionPath = extensionPath;
    }

    // Fixed: Return an unmodifiable view of the list
    public List<String> getChromeOptions() {
        return Collections.unmodifiableList(chromeOptions);
    }

    public void setChromeOptions(List<String> chromeOptions) {
        // Create a defensive copy to prevent external modification
        this.chromeOptions = new ArrayList<>(chromeOptions);
    }
}
