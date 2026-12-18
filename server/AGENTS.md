# AGENTS.md (server/ rules)

Loaded when you work in server/. The root AGENTS.md still applies.

- Read docs/backend-deploy.md, docs/data-model.md section 3 and docs/security.md section 8 before changing anything here.
- Schema, rules and indexes change only through JS migrations in pb_migrations (PocketBase 0.23+ API). Never describe schema changes as admin UI steps.
- Never weaken a collection rule to make a test pass. Fix the client.
- Never print .env values. Never commit .env or pb_data.
- Keep the container non-root, read-only, cap_drop ALL. Do not add privileged flags or host mounts.
- Pin PB_VERSION in .env.example to a verified stable release. The Dockerfile must keep checksum verification.
- Test locally with `docker compose up -d --build`, then `curl -fsS http://127.0.0.1:8090/api/health`.
- Production deploys are done by the human on the VPS. You prepare and verify; you do not have the VPS credentials.
- Never use the at-sign path syntax inside AGENTS.md files.
