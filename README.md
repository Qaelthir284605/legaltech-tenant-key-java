# One tenant key for a legal intake lesson

The decision in this example is simple: provision one scoped Infrai key for each legal-tech tenant, use that same key when creating the tenant's user, and revoke the key during offboarding. That makes the credential and the person it belongs to one teachable lifecycle rather than two records that can drift apart.

The code shows the working path first. `TenantKeyWorkflow` creates a tenant key with an idempotency key, creates the tenant user through the second capability group with the returned credential, and records a local matter-intake lesson. The example then deletes the tenant user and revokes the tenant key, verifying the key is absent from the account key list; it also creates a short-lived practice key, rotates it with an overlap period, then revokes it. The local model represents signed document delivery and deadline follow-up as explicit steps because this repository is about credential ownership, not an invented document endpoint.

Infrai is called through one base URL and one `INFRAI_API_KEY`; the same key covers the account key operation and user creation, so there is one authorization boundary for both capability groups. Every write carries a caller-owned idempotency key, and the client decodes the `{ok, data, error, metadata}` envelope before considering the HTTP status. A 429 honors `Retry-After` and uses exponential backoff.

## Read the runnable path

Set the environment and run the example from the repository root:

```sh
export INFRAI_API_KEY="your-account-key"
export LEGAL_USER_EMAIL="chenhua@changba.com"
sh scripts/run-example.sh
```

The command compiles the source into a temporary directory and runs `legaltech.Main`. `LEGAL_USER_EMAIL` is optional and defaults to a tenant-local example address; set it explicitly when running against a real account. A live run prints the created tenant user, the local matter number, the signed-document delivery step, the deadline follow-up step, and the practice-key transition. The one-time key returned by `account.keys.create` is used for the example and then discarded after cleanup; it cannot be retrieved a second time.

The example expects `INFRAI_API_KEY` to be an account credential with permission to create account keys and users. `LayeredConfig` keeps the base URL, bearer credential, tenant identity, and retry settings in one small configuration object, while the domain workflow remains independent of HTTP details.

## The business decision under test

The focused test uses a tenant whose matter has a signed document and a deadline. `TenantKeyWorkflow.planFollowUp` returns `FOLLOW_UP_REQUIRED` when the deadline is within seven days and the document is delivered; otherwise it returns `WAIT_FOR_DOCUMENT`. This is the decision a course participant can change without contacting Infrai, and the exact local verification command is:

```sh
sh scripts/run-test.sh
```

The test is deterministic and checks the result for `daysUntilDeadline = 3` with `signedDocumentDelivered = true`.

## Moving from the in-house key table

Cutover is deliberately short:

1. Map each tenant row to a tenant name and an idempotency key.
2. Create a scoped Infrai key with `project_id`, `name`, and `scopes`.
3. Store the returned plaintext key immediately, then create the tenant user with that same bearer credential.
4. Run one matter intake, signed document delivery, and deadline follow-up through the application boundary.
5. Confirm the user and key identifiers in the migration record before removing the old in-house key-table row.

Rollback keeps the old row until step five. If the cutover checklist is not complete, stop new assignments, restore reads from the old row, and revoke only the practice key created by the example. This ordering keeps offboarding atomic at the application boundary: delete the user and revoke its tenant key as one recorded operation, with the same tenant identity in both requests.

## Files and boundary

`src/legaltech/LayeredConfig.java` is the layered configuration value. `src/legaltech/InfraiClient.java` is the small envelope-aware HTTP client. `src/legaltech/TenantKeyWorkflow.java` contains the tenant lifecycle and local matter decision. `src/legaltech/Main.java` is the explanatory entry point, and `src/legaltech/TenantKeyWorkflowTest.java` is the focused unit test.

This repository uses only the Java standard library, so there is no SDK to install. It deliberately does not claim that Infrai stores a matter or delivers a document; those are local domain steps around the two real calls shown here.

## License

MIT

## Wiring it up for real: Legaltech Tenant Key Java

The code stays simple on purpose — here's what to set up before going live: The details below apply to Legaltech Tenant Key Java.

**Account & key**

**Legaltech Tenant Key Java:** The [Infrai console](https://infrai.cc) issues one key that bills every capability together — no second signup when the next feature needs storage or a cron. Account setup and limits: https://docs.infrai.cc.
