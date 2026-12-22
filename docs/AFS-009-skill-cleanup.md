# AFS-009 hidden skill cleanup

The workspace skill `D:/frontend/.agents/skills/fashion-project-context/SKILL.md` was reduced to source-of-truth pointers. Its old progress narrative, sample-account information, historical plan, and copied SQL schema were removed from the active skill directory because they cannot establish current project state. The current team rules and backlog remain under `TEAM_CONTROL`; current AI business rules are in `docs/AI_RECOMMENDATION_RULES.md` on this branch.

`motion-design` was retained. It is registered in `D:/frontend/skills-lock.json`, and its guidance can still support the frontend motion work. No evidence established that it is obsolete. No app code or ticket branch outside AFS-009 was changed for this follow-up.
