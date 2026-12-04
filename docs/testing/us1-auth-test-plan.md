# US-1 authentication test plan

The account-access suite follows the clean-architecture dependency direction: the inner use cases
are tested with fakes, adapter behavior is tested at its port, and the complete application slice
is assembled only in an in-process integration test. Tests must not need a real Supabase project,
credentials, or Swing display server.

## Automated coverage

| Level | Scope | Test classes |
| --- | --- | --- |
| Unit | Validation, request password copying/clearing, interactors, controller, presenter, session | `AuthenticationInputValidatorTest`, `AuthenticationRequestTest`, `AuthenticationResultTest`, `RegisterInteractorTest`, `LoginInteractorTest`, `LogoutInteractorTest`, `AuthControllerTest`, `AuthPresenterTest`, `InMemoryUserSessionTest` |
| Adapter contract | Supabase request routing, credentials/header use, profile parsing, provider-failure mapping, local logout | `SupabaseAuthGatewayTest`, `SupabaseAuthGatewayContractTest` |
| Integration | Controller → use case → gateway port/session → presenter → view model/navigation | `AuthFlowIntegrationTest` |

Run only the account-access suite (recommended for a fast deterministic check):

```sh
mvn -Dtest='Authentication*,Login*,Register*,Logout*,Auth*,*UserSession*,SupabaseAuthGateway*' test
```

Run all project tests with `mvn test`. Some map/image tests require the local graphical runtime;
that environmental requirement is unrelated to the US-1 suite.

## Live-provider end-to-end smoke test

Run this only against a disposable Supabase project after applying
`docs/supabase/geochallenge_auth_spike.sql`; never commit its URL, publishable key, email, or
password. Set **Confirm email** off for this MVP flow.

1. Launch the application with `SUPABASE_URL` and `SUPABASE_PUBLISHABLE_KEY` configured.
2. Register a new account with a unique username and valid email/password. Confirm navigation to
   Home and that the displayed identity is the public profile, not the email.
3. Log out. Confirm Login appears and the application no longer treats the player as signed in.
4. Log in with the same credentials. Confirm Home appears again.
5. Attempt a login with an incorrect password and a registration with the same username/email.
   Confirm each error is useful and contains no provider response, access token, password, or
   technical stack trace.
6. Record pass/fail and delete the disposable accounts if they are not needed for a demo.

The full cross-session persistence flow (register → play → logout/login → saved result) belongs to
the combined US-1/US-2/US-4 acceptance test because result persistence is outside the auth use
case.
