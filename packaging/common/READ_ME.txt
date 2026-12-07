QUANTBIT desktop pilot

This is an unsigned Windows pilot installation, not a signed production release.

The application includes its Java runtime and is installed for the current user with a Start Menu entry. The setup supports /quiet for unattended installation with the default per-user location. Do not substitute /S or /D.

The native application supports a synthetic public channel and private peer conversations through a local relay. Public channel messages are not encrypted. Private messages use NIP-44 v2 and NIP-17 gift wraps. Relay acceptance is not recipient delivery; signed recipient delivery/read receipts are separate.

The per-user identity is protected with Windows DPAPI. Corrupt identity data fails closed. Outbox, messages and receipts are in-memory and are lost when the application closes. Without a local relay, messaging reports unavailable rather than sending plaintext.

Windows BLE, public-relay interoperability, kind 10050 inbox discovery, NIP-42 AUTH, persistent message storage, independent security audit and production signing are not included. No forward secrecy, post-compromise security or post-quantum security is claimed; metadata is not completely hidden. The debug fixture and its synthetic identities are development-only and are not bundled in this installation.

Source: https://github.com/Quantbitdotsh/quantbit-desktop

See LICENSE.md, NOTICE.md, THIRD_PARTY_NOTICES.md and docs/runtime-licences.md for provenance and licensing. Font and standard dependency licences are included under licenses/.
