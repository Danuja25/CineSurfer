CineSurfer Security Vulnerability Remediation Plan
This document outlines the security vulnerabilities identified in the CineSurfer application and provides a checklist for tracking their remediation.

High-Risk Vulnerabilities
- [ ] Outdated Dependencies with Known Vulnerabilities: Update all dependencies in pom.xml to their latest stable versions, especially Spring Boot.

- [ ] Hardcoded Secrets: Externalize all secrets from src/main/resources/application.properties and src/main/resources/cineSurfer.properties. Use a secure secret management solution or environment variables.

- [ ] SQL Injection: Refactor the findByTitleContainingIgnoreCase method in src/main/java/org/danuja25/cinesurfer/dataaccess/model/flix/FlixRepository.java to use parameterized queries or JPA's criteria API.

- [ ] Cross-Site Scripting (XSS): Implement input validation and output encoding in src/main/java/org/danuja25/cinesurfer/controller/Flixcontroller.java. Use a library like OWASP Java Encoder to sanitize user-provided data.

Medium-Risk Vulnerabilities
- [ ] Insecure Direct Object References (IDOR): Implement proper authorization checks in src/main/java/org/danuja25/cinesurfer/controller/UserController.java to ensure users can only access their own data.

- [ ] Security Misconfiguration: Enable CSRF protection in src/main/java/org/danuja25/cinesurfer/security/SecurityConfig.java and use CSRF tokens.

- [ ] Use of a Non-Standard Cryptographic Algorithm: Replace the custom token generation mechanism in src/main/java/org/danuja25/cinesurfer/security/TokenFactory.java with a standard library like jjwt.

Informational Findings
- [ ] Unused and commented-out code: Remove all unused and commented-out code from the codebase.

- [ ] Lack of Logging and Monitoring: Implement a centralized logging solution and configure monitoring for suspicious activity.

- [ ] Missing HTTP Security Headers: Add Content-Security-Policy, X-Content-Type-Options, and X-Frame-Options headers to all HTTP responses in src/main/java/org/danuja25/cinesurfer/security/SecurityConfig.java.


- [ ] Add Hazelcast
- [ ] Add DenyByDefaultForceBrowsingTest