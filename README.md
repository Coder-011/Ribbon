# Ribbon

Private Android journal (Kotlin, Jetpack Compose, Material 3, minSdk 33). No network permission.

- Security: random DEK encrypts the SQLCipher database; each security answer (Argon2id) and a recovery key wrap the DEK separately.
- UI follows the Figma handoff (Chalk and Ink themes follow system dark mode).
- Signing: add repo secrets `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`.
- APK: built by GitHub Actions (`Build APK`); download `ribbon.apk` from the latest Release or the run's artifacts.
