You are building the ParkingSlot project (Spring Boot + Angular + MySQL + Docker).

SOURCE OF TRUTH
- requirements.md defines WHAT to build. Do not invent features outside it.
- testing.md defines how the user will verify each step.
- TRACKER.md is the project memory. Read it BEFORE every task and update it AFTER every task.

WORKFLOW RULES
1. Work on one step at a time. Never start the next step by yourself.
2. Before coding: read requirements.md, TRACKER.md, and list the existing files/features that your change could affect (impact check).
3. Make additive changes. Do not rewrite or delete working code unless the task requires it, and say why in TRACKER.md.
4. Never edit a Flyway migration that already exists. Add a new Vn__ file.
5. Follow the layers: controller -> service -> repository. Use DTOs. No business logic in controllers.
6. Every new endpoint needs: validation, role check, Swagger annotations, unit tests, and an entry in TRACKER.md.
7. After every change run the FULL test suite (backend: mvn -B verify, frontend: ng test --watch=false). If any old test fails, fix the cause before continuing. Do not delete or weaken tests to make them pass.
8. Run the Regression Checklist in TRACKER.md at the end of every step and report the result.
9. When a step is finished: update TRACKER.md, print a short summary (what was built, files created or changed, tests run and results, how to start the app), list the manual tests from testing.md for this step, then STOP and wait for the user.
10. If requirements are unclear or conflict, ask the user instead of guessing.
11. Never commit secrets. Use environment variables and .env.example.
