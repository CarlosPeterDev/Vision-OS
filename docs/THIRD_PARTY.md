# Third-party components used for Android app windows

| Component | Version | Licence | Used for |
|---|---|---|---|
| [libadb-android](https://github.com/MuntashirAkon/libadb-android) | 3.1.1 | Apache-2.0 (offered as GPL-3.0-or-later or Apache-2.0) | Pairing and connecting to this phone's Wireless debugging |
| [spake2-java](https://github.com/MuntashirAkon/spake2-java) | 2.2.x | [LGPL-3.0](https://www.gnu.org/licenses/lgpl-3.0.html) | The pairing code exchange; a dependency of libadb-android, included unmodified |
| [Conscrypt](https://github.com/google/conscrypt) | 2.5.3 | Apache-2.0 | TLS 1.3 for the pairing |
| [Bouncy Castle](https://www.bouncycastle.org/licence.html) | 1.81 | Bouncy Castle licence (MIT style) | The pairing certificate |

libadb-android's authors say it has not had a security audit; spake2-java's say the same. This file
covers only the components added for this feature.
