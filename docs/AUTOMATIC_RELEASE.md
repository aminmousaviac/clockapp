# Automatic official signing

Do not commit the JKS, its base64 representation, passwords, or credentials. The repository is public. Store the existing owner key and passwords in GitHub Actions Secrets. Only the public certificate fingerprint is tracked.

One-time owner setup on Termux:
```bash
pkg install gh -y
gh auth login --hostname github.com --web --git-protocol https
base64 -w0 "$HOME/.sepideh-signing/sepideh-release.jks" | gh secret set SEPIDEH_KEYSTORE_BASE64 --repo aminmousaviac/clockapp
gh secret set SEPIDEH_STORE_PASSWORD --repo aminmousaviac/clockapp
gh secret set SEPIDEH_KEY_PASSWORD --repo aminmousaviac/clockapp
gh secret list --repo aminmousaviac/clockapp
```
Enter passwords only into the GitHub CLI prompt, not chat or commands. If key password equals store password enter the same value for both. Keep backup and passwords secure. Restrict write access and protect release branches/workflows; authorized workflows can misuse secrets.

For every authorized release, bump versionName and versionCode (baseline 1.2.1 code 20), run tests, push reviewed release/sepideh-X.Y.Z branch containing official-release.yml. No automatic release on ordinary development branches. Separate build, signing and publication jobs. Only signing step receives secrets; temporary key is removed. Fixed owner cert, package, version, nondebuggable and offline checks. Releases vX.Y.Z are new, never overwrite. Verify direct APK URL from release metadata. Myket submission separate. Pending secret registration and successful signed workflow.