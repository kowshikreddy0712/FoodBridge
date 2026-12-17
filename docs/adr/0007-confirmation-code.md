# ADR-0007: Confirmation code design

Accepted. Confirmation codes use a server-held HMAC secret and are returned only to the recipient account. The database stores only the HMAC. Verification uses constant-time comparison and five-attempt lockout.
