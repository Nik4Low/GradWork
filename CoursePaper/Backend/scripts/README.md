# PowerShell helper scripts (LAB-DEV)

| Script | Purpose |
|--------|---------|
| `run-test.ps1` | `mvn test` |
| `run-dev.ps1` | Backend with `dev` profile → PG on LAB-DC |
| **`pre-deploy.ps1`** | **Backup + pre-deploy checks (run before deploy)** |
| `backup-pre-deploy.ps1` | pg_dump (LAB-DC) + project zip → `V1/backups/` |
| `pre-deploy-check.ps1` | env-vars, tests, Flyway, WinRM, SMB |
| `setup-lab-dc.ps1` | One-time LAB-DC: dirs, nssm, SMB share, firewall |
| `install-nssm-lab-dc.ps1` | Download/copy nssm to LAB-DC if missing |
| `deploy.ps1` | Build jar, copy to `\\LAB-DC\backend-deploy`, nssm restart |
| `cleanup-legacy-topology.ps1` | Remove legacy `main` tree + duplicate `ws01.lab.local` via admin API |
| `check-system.ps1` | Smoke check (health, tree, stations) |
| `query-metrics.ps1` | Quick SQL-style metrics peek |

```powershell
# Before first deploy
powershell -File scripts/pre-deploy.ps1
powershell -File scripts/setup-lab-dc.ps1
powershell -File scripts/deploy.ps1

powershell -File scripts/deploy.ps1 -WhatIf
powershell -File scripts/cleanup-legacy-topology.ps1 -ApiBase http://lab-dc.lab.local:8083
```

Legacy file-ingest scripts: `testGradWork/scripts/legacy/`.
