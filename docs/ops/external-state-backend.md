# External state backend

By default Terrakube stores the state of every workspace in its own storage. Before each run the executor writes a
backend override file into the working directory, which replaces any `backend` block in the workspace's code.

A workspace with **External state backend** turned on (Settings, State backend) keeps the state where its own code says.
Use it for configurations that already have state in a bucket of their own and must not be migrated.

## What changes for the workspace

| Area | Behaviour |
| --- | --- |
| Backend | No override file is written. `init` configures the backend block in the code. |
| `-backend-config` in `TF_CLI_ARGS_init` | Always kept, also when Terrakube's HTTP state backend is switched on. |
| Credentials | The backend uses the workspace's own environment variables or dynamic credentials. Terrakube's storage credentials are not passed to it. |
| States and Resources views | After each plan, apply or destroy the executor runs `show -json` and `state pull` and stores a snapshot in Terrakube's storage. The snapshot after a plan only reads, so a workspace whose identity cannot write the state still shows it. A plan step may record a snapshot for these workspaces only. |
| Variables in the backend block | OpenTofu needs them on every command. `init` and the snapshot commands receive the workspace's Terraform variables as `TF_VAR_` environment variables, next to any `TF_VAR_` variable the workspace sets itself. |
| Rollback | Refused (HTTP 409, button disabled). Terrakube cannot rewrite state it does not store. |
| State locking | Whatever the declared backend does. |

## Upgrading

Upgrade the API and every executor, including the ephemeral executor image and pull runners, before turning the setting on.

Versions can be mixed safely. For these workspaces the API sends a step type that ends in `:externalState`, which an
older executor does not know: it fails the step with `Command type not defined` and runs nothing. It never replaces the
backend and plans against an empty state. Workspaces without the setting are not affected.

Turn the setting off everywhere before downgrading the API. An older API does not know it and would run these
workspaces against Terrakube's own, empty state.

## Limits

- The code must declare a backend that outlives the run, such as `gcs`, `s3` or `azurerm`. A run fails
  before it plans or changes anything when the code declares no backend or a `local`, `cloud` or `remote` one.
- Terrakube holds no current state for the workspace. It answers requests for it with HTTP 409: a CLI with a `cloud` or
  `remote` block, `terraform_remote_state` against Terrakube, and state uploads and downloads. Read the state from the
  external backend instead.
- The views are empty until the first run through Terrakube. A plan records a snapshot only when the state differs
  from the version recorded last (serial, lineage or content), so scheduled plans and drift checks of an unchanged
  workspace add no versions. This comparison is made through the API; an executor that writes to storage itself
  records a snapshot after every plan.
- A plan runs the workspace's code, and for these workspaces it may record a snapshot. Code in a plan could
  therefore record a misleading one. It changes what the views show, never the state itself.
- Plan files and state snapshots are stored in Terrakube's storage. Encrypt that storage to the same standard as
  the external backend.
- Turning the setting on or off does not move state. Migrate it yourself before changing the setting on a
  workspace that already has state.
- Whoever can manage the workspace can change the setting.

## Example: Google Cloud Storage

```hcl
terraform {
  backend "gcs" {
    bucket             = "my-stage-state"
    kms_encryption_key = "projects/p/locations/us/keyRings/r/cryptoKeys/k"
  }
}
```

Give the identity the workspace runs with access to the bucket (and to the key, when the bucket does not encrypt
on its behalf). A backend block may use variables; set them on the workspace as Terraform variables or as
`TF_VAR_` environment variables:

```hcl
terraform {
  backend "gcs" {
    bucket = "state-${var.environment}-${var.org_id}"
  }
}
```
