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