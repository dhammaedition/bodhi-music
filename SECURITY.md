# Security Policy

**BODHI MUSIC** (Dhamma Edition · Maintainer: Arisu) takes security and listener privacy seriously.

## Supported Versions

Only the latest release on the `main` branch receives security updates.

## Reporting a Vulnerability

Please do **not** open public issues containing active exploits, credentials, or sensitive account details.

Instead:
- Use **GitHub Private Vulnerability Reporting** on `dhammaedition/bodhi-music` if enabled, or
- Open a general issue requesting a private contact channel without disclosing sensitive details.

## Security Practices

- Signing keys (`*.jks`, `keystore.properties`, `extension-signing.key`) and API credentials are never committed to the repository.
- Extensions (`.kxt`) are verified with ECDSA signatures before loading.
- Exported diagnostic reports intentionally exclude tokens, passwords, account identifiers, and listening history.
