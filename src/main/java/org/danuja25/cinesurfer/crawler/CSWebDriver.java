package org.danuja25.cinesurfer.crawler;

import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;

import java.io.File;

public class CSWebDriver {
    ChromeDriver driver;

    private CSWebDriver() {
        initialize();
    }

    /**
     * Lazy initialization of WebDriver instance. This is thread-safe and lazy loaded.
     */
    private static class LazyHolder {
        private static final CSWebDriver INSTANCE = new CSWebDriver();
    }

    public static CSWebDriver getInstance() {
        return LazyHolder.INSTANCE;
    }

    public ChromeDriver getDriver() {
        return driver;
    }

    private void initialize() {
        System.setProperty("webdriver.chrome.driver","C:\\Users\\DJ\\Documents\\CineSurfer\\chromedriver-win64\\chromedriver.exe");
        ChromeOptions options = new ChromeOptions();
//        options.addExtensions(new File("C:\\Users\\danuj\\Documents\\CineSurfer\\Extensions\\2.0.9_0.crx"));
        options.addExtensions(new File("C:\\Users\\DJ\\Documents\\CineSurfer\\Extensions\\3.17.1_0.crx"));
        options.addArguments("--remote-allow-origins=*");
        driver = new ChromeDriver(options);
    }
}
