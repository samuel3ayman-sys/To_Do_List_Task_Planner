#!/usr/bin/env python3
"""
make_keystore.py - run this ONCE to create the permanent signing key for
To Do List Task Planner.

It creates three files in the current folder:
  task-planner-release.p12            the signing key (BACK THIS UP!)
  github_secret_KEYSTORE_BASE64.txt   paste into the GitHub secret KEYSTORE_BASE64
  github_secret_KEYSTORE_PASSWORD.txt paste into the GitHub secret KEYSTORE_PASSWORD

Never upload these files to GitHub as normal files and never share them.
If you lose the key, you can no longer update the installed app.

Use:  pip install cryptography
      python make_keystore.py
"""
import base64
import datetime
import secrets
import sys

try:
    from cryptography import x509
    from cryptography.hazmat.primitives import hashes, serialization
    from cryptography.hazmat.primitives.asymmetric import rsa
    from cryptography.hazmat.primitives.serialization import pkcs12
    from cryptography.x509.oid import NameOID
except ImportError:
    sys.exit("The cryptography library is missing. Run:  pip install cryptography")

ALIAS = b"planner"
FILE = "task-planner-release.p12"

password = secrets.token_urlsafe(18)
key = rsa.generate_private_key(public_exponent=65537, key_size=2048)
name = x509.Name([
    x509.NameAttribute(NameOID.COMMON_NAME, "To Do List Task Planner"),
    x509.NameAttribute(NameOID.ORGANIZATION_NAME, "Samuel Ayman"),
])
now = datetime.datetime.now(datetime.timezone.utc)
cert = (
    x509.CertificateBuilder()
    .subject_name(name)
    .issuer_name(name)
    .public_key(key.public_key())
    .serial_number(x509.random_serial_number())
    .not_valid_before(now - datetime.timedelta(days=1))
    .not_valid_after(now + datetime.timedelta(days=36500))
    .sign(key, hashes.SHA256())
)

data = pkcs12.serialize_key_and_certificates(
    ALIAS, key, cert, None, serialization.BestAvailableEncryption(password.encode())
)

with open(FILE, "wb") as f:
    f.write(data)
with open("github_secret_KEYSTORE_BASE64.txt", "w") as f:
    f.write(base64.b64encode(data).decode())
with open("github_secret_KEYSTORE_PASSWORD.txt", "w") as f:
    f.write(password)

print("Done. Created:")
print("  " + FILE)
print("  github_secret_KEYSTORE_BASE64.txt")
print("  github_secret_KEYSTORE_PASSWORD.txt")
print()
print("Next: copy each .txt file's content into a GitHub repository secret with the")
print("same name as the file (without github_secret_ and .txt). Then store the three")
print("files somewhere safe, for example a USB drive or your cloud drive.")
