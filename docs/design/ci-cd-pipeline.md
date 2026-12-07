# CI/CD pipeline

From the build guide: Phase 15. CI/CD with GitHub Actions and Argo CD → Step 15.2 CI workflow.

```mermaid
flowchart LR
  dev([Developer]) -->|pull request| gh[GitHub]
  gh --> ci[CI for changed services only: build, unit, ArchUnit, contract and integration tests, scans]
  ci -->|merge to main| img[Images pushed to ghcr.io, tagged with the commit SHA, Trivy scan]
  img --> bump[bump-test updates image tags in deploy/envs/test]
  bump --> argo[Argo CD syncs test]
  argo --> e2e[Playwright and k6 smoke test]
  e2e -->|pass| prpr[Pull request to deploy/envs/prod]
  e2e -->|fail| revert[Revert the bump commit]
  prpr -->|approved and merged| prod[Argo CD syncs prod]
```
