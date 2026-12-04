# SmartFleet repository skills

These are project-scoped agent instructions installed for SmartFleet. Exact
source commits and installed-file hashes are recorded in
[`skills-lock.json`](../../skills-lock.json).

## Installed sources

| Source | Revision | License | Installed skills |
|---|---|---|---|
| [rcosteira79/android-skills](https://github.com/rcosteira79/android-skills) | `fa39ae26f224fac45b32280f66ac839ae57b4c64` | MIT | `android-data-layer`, `android-debugging`, `android-dev`, `android-gradle-logic`, `android-retrofit`, `android-source-search`, `android-testing`, `android-ux`, `coil-compose`, `compose`, `datastore`, `gradle-build-performance`, `kmp-boundaries`, `kmp-ktor`, `koin`, `kotlin-coroutines`, `kotlin-flows`, `modularization`, `paging`, `pdf-annotations`, `rxjava-migration` |
| [Drjacky/claude-android-ninja](https://github.com/Drjacky/claude-android-ninja) | `5d40f862493a5e43daffa2cfaf5619a013b8f114` | Apache-2.0 | `claude-android-ninja` |
| [dpconde/claude-android-skill](https://github.com/dpconde/claude-android-skill) | `edfca5e36ceb7532708c28fd2fd5215a9f01d105` | MIT | `android-development` (upstream marks it WIP) |
| [ceorkm/mobile-app-ui-design](https://github.com/ceorkm/mobile-app-ui-design) | `0ad61f025fc647417d4b8fb0ca786cb493c5156a` | MIT | `mobile-app-ui-design` |
| [SimoneAvogadro/android-reverse-engineering-skill](https://github.com/SimoneAvogadro/android-reverse-engineering-skill) | `0c7cf89830993df7dfc178498f69952262808bea` | Apache-2.0 | `android-reverse-engineering` |
| [wshobson/agents](https://github.com/wshobson/agents) | `e66c24f24d475dff3d34cc3042038b4003ced44e` | MIT | `nodejs-backend-patterns` |
| [sickn33/agentic-awesome-skills](https://github.com/sickn33/agentic-awesome-skills) | `9e05ce648f142a2231fa2f616bb0928f535e0fd7` | MIT | `nodejs-best-practices` |

Item 8 from the user's list was skipped at their direction because its
`wshobson-dev-skills-bundle` identifier did not resolve to a source.
The `nodejs-best-practices` skill labels itself `risk: critical`; treat it as
advisory and review any proposed changes against this repository's security
requirements before acting.

## Use and maintenance rules

- Read [`smartfleet-enterprise/SKILL.md`](./smartfleet-enterprise/SKILL.md)
  first for SmartFleet-specific rules; then activate only the skill(s) relevant
  to the current task. Do not load every skill for every change.
- Treat skills as guidance, not authority. Existing repository contracts,
  approved architecture decisions, security/privacy gates, and current
  official documentation win over generic or version-specific examples.
- Imported scripts are not run as part of installation. Inspect them before
  use; obtain approval before installing optional tools or changing external
  systems. Reverse-engineering guidance is only for owned or explicitly
  authorized artifacts.
- Update skills deliberately with the skills CLI, review the upstream diff,
  and commit the updated lock and skill contents together. Do not update
  upstream revisions automatically during unrelated feature work.

