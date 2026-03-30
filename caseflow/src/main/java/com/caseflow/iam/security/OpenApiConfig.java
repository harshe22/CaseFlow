package com.caseflow.iam.security;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Contact;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import org.springframework.context.annotation.Configuration;

@Configuration
@OpenAPIDefinition(info = @Info(
        title = "CaseFlow — Legal Case Management System",
        version = "1.0",
        description = "Complete API for CaseFlow — a Legal Case Documentation & Lifecycle Management System.\n\n" +
                "## Modules\n" +
                "1. **Authentication (4.1)** — Register, login, change password\n" +
                "2. **User Management (4.1)** — Admin creates Judge/Clerk/Lawyer accounts, audit logs\n" +
                "3. **Case Filing & Documentation (4.2)** — File cases, upload and verify documents\n" +
                "4. **Hearing & Scheduling (4.3)** — Manage judge calendar, schedule and complete hearings\n" +
                "5. **Case Lifecycle & Workflow (4.4)** — Workflow stages, SLA tracking, lifecycle templates\n" +
                "6. **Appeal & Review (4.5)** — File appeals, assign judge, record decision\n" +
                "7. **Compliance & Audit (4.6)** — Run compliance checks, manage audit records\n" +
                "8. **Notifications (4.7)** — View and manage automatic notifications\n" +
                "9. **Reporting & Analytics (4.8)** — Generate and retrieve system-wide reports\n\n" +
                "## How to Authenticate\n" +
                "1. Use **POST /api/auth/login** with email/password\n" +
                "2. Copy the `token` from the response\n" +
                "3. Click **Authorize** (lock icon, top right)\n" +
                "4. Enter: `Bearer <your-token>`\n" +
                "5. All secured endpoints will now work\n\n" +
                "## Seeded Admin\n" +
                "On first startup, the system seeds: **admin@caseflow.com / admin123**",
        contact = @Contact(name = "CaseFlow Dev Team", email = "dev@caseflow.com")))
@SecurityScheme(
        name = "bearerAuth",
        type = SecuritySchemeType.HTTP,
        scheme = "bearer",
        bearerFormat = "JWT",
        description = "Enter your JWT token. Get it from POST /api/auth/login. " +
                      "Format: Bearer <token>")
public class OpenApiConfig {
}
