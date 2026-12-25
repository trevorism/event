## 0.12.1

Type-check the classes that call google-cloud-pubsub at compile time, so an upgrade that removes or renames a method there
fails the build instead of failing at runtime. No runtime change.

## 0.12.0

Use micronaut-utility-beans 3.0.3 (micronaut-security-utils 4.1.0): a request whose token arrives while a cold instance
is still loading the published key set waits for it instead of being rejected with 401. Start from a JDK AOT cache
trained at deploy time and compile with C1 only, so a cold instance is ready in about half the time without a burst of
compilation memory.

## 0.11.0

Fetch one app token per instance with micronaut-utility-beans 3.0.2 (secure-http-utils 3.4.0): concurrent callers share
it and it is refreshed a minute before it expires, instead of one token per concurrent request. Each instance accepts up
to 20 concurrent requests, up from App Engine's default of 10, so a normal page load stays on one instance instead of
starting new ones.

## 0.10.0

Upgrade to Micronaut platform 5.2.11 and Gradle 9.9.4, and run controllers on virtual threads
(`thread-selection: AUTO`), so a slow downstream call no longer holds up other requests on the instance. Libraries
aligned with the platform: micronaut-utility-beans 3.0.1. Pinned commons-codec 1.23.0 on both the compile and runtime
classpaths.

## 0.9.0

Trust only auth's published key set for access tokens (micronaut-utility-beans 3.0.0): tokens signed with the former
shared HS512 key are refused, and the key set loads at startup and refreshes in the background, so requests never fetch
keys themselves.

## 0.8.0

Verify access tokens with the shared `TokenVerifier` (micronaut-utility-beans 2.3.0): RS256 tokens signed by a key in
auth's published key set are accepted alongside legacy HS512 tokens, which still need `signingKey`.

## 0.7.0

Change /api/elevation to /elevation

## 0.6.0

Update dependencies and add an endpoint to add an internal token to unauthenticated events.

## 0.5.0

Upgrade to micronaut 5, java 25. Update dependencies.

## 0.4.0

Automatically assign dead-letter subscriber roles for subscriptions.

## 0.3.1

Update dependencies, fix bug with subscription creation.

## 0.3.0

Add tenant Id to authenticated events. Update dependencies.

## 0.2.0

Update dependencies

## 0.1.0

Initial release