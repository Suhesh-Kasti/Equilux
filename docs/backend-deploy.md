# Backend deployment: PocketBase on an Oracle Always Free VPS

Target: Ubuntu (aarch64) on an Ampere A1 VM with 12 GB RAM. Stack: Docker Compose with PocketBase and Caddy (automatic HTTPS). Files are in server/. All images must be linux/arm64 (the Dockerfile builds on the VPS, so the architecture matches automatically).

## 1. Read this first: Always Free reclamation

Oracle can reclaim Always Free compute instances that stay idle (very low CPU, network and memory use over about a week). A lightly used PocketBase can look idle. Mitigations:
- Upgrade the account to Pay As You Go. You still pay nothing while staying inside Always Free shapes and limits, and reclamation no longer applies to the same degree. Set a budget alert.
- Keep encrypted off-site backups (section 8) so a lost instance never loses data.
- Reserve the public IP so a rebuild keeps the same address.

## 2. Create the VM

- Shape VM.Standard.A1.Flex, for example 2 OCPU and 12 GB, Ubuntu 24.04 or 22.04 (aarch64), boot volume 50 GB.
- Add your SSH public key. Reserve the public IP.
- VCN security list ingress: TCP 22 from your own IP only, TCP 80 and 443 from 0.0.0.0/0, UDP 443 from 0.0.0.0/0 (HTTP/3).

## 3. Host firewall (Oracle Ubuntu images ship restrictive iptables rules)

```bash
sudo apt-get update && sudo apt-get install -y iptables-persistent
sudo iptables  -I INPUT 1 -p tcp --dport 80  -m conntrack --ctstate NEW -j ACCEPT
sudo iptables  -I INPUT 1 -p tcp --dport 443 -m conntrack --ctstate NEW -j ACCEPT
sudo iptables  -I INPUT 1 -p udp --dport 443 -j ACCEPT
sudo netfilter-persistent save
```

## 4. Host hardening

```bash
sudo apt-get update && sudo apt-get -y upgrade
sudo apt-get install -y unattended-upgrades fail2ban
sudo dpkg-reconfigure -plow unattended-upgrades
# /etc/ssh/sshd_config.d/99-hardening.conf
#   PasswordAuthentication no
#   PermitRootLogin no
#   KbdInteractiveAuthentication no
sudo systemctl reload ssh
```

Install Docker from the official apt repository (no curl-pipe-shell):

```bash
sudo apt-get install -y ca-certificates curl gnupg
sudo install -m 0755 -d /etc/apt/keyrings
sudo curl -fsSL https://download.docker.com/linux/ubuntu/gpg -o /etc/apt/keyrings/docker.asc
sudo chmod a+r /etc/apt/keyrings/docker.asc
echo "deb [arch=$(dpkg --print-architecture) signed-by=/etc/apt/keyrings/docker.asc] https://download.docker.com/linux/ubuntu $(. /etc/os-release && echo "$VERSION_CODENAME") stable" | sudo tee /etc/apt/sources.list.d/docker.list > /dev/null
sudo apt-get update
sudo apt-get install -y docker-ce docker-ce-cli containerd.io docker-buildx-plugin docker-compose-plugin
sudo usermod -aG docker "$USER"
```

## 5. Domain

Point an A record to the reserved public IP (your own domain or a free DuckDNS subdomain). Caddy needs ports 80 and 443 reachable to obtain a Let's Encrypt certificate.

## 6. Deploy

```bash
git clone <your repo> equilux && cd equilux/server
cp .env.example .env
# edit .env: DOMAIN, ACME_EMAIL, PB_VERSION, PB_ENCRYPTION_KEY (openssl rand -hex 16)
chmod 600 .env
docker compose up -d --build
docker compose ps
curl -fsS https://$DOMAIN/api/health
```

Pick PB_VERSION from the latest stable release: `curl -s https://api.github.com/repos/pocketbase/pocketbase/releases/latest | grep tag_name` (drop the leading v). Read the release notes before bumping.

Create the first superuser (leading space keeps it out of shell history when HISTCONTROL=ignorespace):

```bash
 docker compose exec pocketbase /pb/pocketbase superuser upsert you@example.com 'a-long-unique-password' --dir=/pb/pb_data
```

Admin UI access is private by design: Caddy only serves `/_/` to `ADMIN_ALLOW_CIDR` (default none). Use an SSH tunnel: `ssh -L 8090:127.0.0.1:8090 user@vps` then open http://localhost:8090/_/ (PocketBase is published on the VPS loopback only).

## 7. One-time PocketBase settings (admin UI)

- Application URL: https://DOMAIN
- User IP proxy headers: `X-Forwarded-For` (so rate limits see real client IPs)
- Rate limiter: on. Keep defaults for auth routes. Sync client must stay below the batch default of 3 requests per second.
- Batch API: enabled, max requests 50, body limit 2 MB.
- Logs: retention 14 days, do not store request bodies.
- Superuser MFA or OTP if SMTP is configured.
- Confirm `users` signup is closed and password minimum is 12 (set by migration).
- Create the app user (email and password) from the admin UI.

## 8. Backups

- PocketBase built-in backups: Settings, Backups, cron `0 3 * * *`, keep 7.
- Off-site: a host cron job (script written in P2: server/scripts/offsite-backup.sh) copies the newest backup zip, encrypts it (age or rclone crypt), and uploads it to Oracle Object Storage (S3-compatible, Always Free allowance) or another machine. Test a restore.
- Restore: stop the stack, replace the pb_data volume contents with the unzipped backup, start, check `/api/health` and log in.
- Never store backup keys on the same VPS unprotected.

## 9. Updates and operations

- OS: unattended security updates. Reboot monthly if required.
- PocketBase: backup, edit PB_VERSION, `docker compose up -d --build`, check health, confirm the app still syncs.
- Caddy: `docker compose pull caddy && docker compose up -d`.
- Logs: `docker compose logs --tail=100 pocketbase caddy`.
- Disk: `df -h`, `docker system df`. Prune old images: `docker image prune -f`.

## 10. Optional: private-only mode with Tailscale

Strongest option. Install Tailscale on the VPS and the phone. Do not open 80 or 443. Serve PocketBase over the tailnet name with HTTPS (`tailscale serve` or `tailscale cert`) and use that URL in the app. Trade-off: the phone needs Tailscale connected to sync.

## 11. Troubleshooting

| Symptom | Likely cause and fix |
|---|---|
| Caddy cannot get a certificate | Port 80 blocked in the VCN list or iptables. DNS not pointing to the IP. Check `docker compose logs caddy` |
| `exec format error` | Image built for the wrong architecture. Build on the arm64 VPS |
| 429 from the API | Rate limit. Slow the client or adjust rules |
| App cannot sign in | Wrong server URL (must be https), user not created, clock skew on the phone |
| Admin UI 404 | Expected from non-allowlisted IPs. Use the SSH tunnel |

## 12. Google sign-in setup and signup modes

Environment (server/.env): `GOOGLE_WEB_CLIENT_ID`, `SIGNUP_MODE` (closed, allowlist, open; default closed), `ALLOWED_EMAILS` (comma separated, used by allowlist). The compose file passes them to PocketBase; the hook server/pb_hooks/google_signin.pb.js reads them.

Google Cloud Console steps for the human:
1. Create a project. APIs and services, OAuth consent screen: External, Testing is fine for personal use (add your Google account and any friends as test users).
2. Credentials, Create OAuth client ID, type Web application. Its Client ID is `GOOGLE_WEB_CLIENT_ID` and the `serverClientId` in the app. No redirect URIs are needed for the native token flow.
3. Credentials, Create OAuth client ID, type Android: package name `com.equilux.app.debug` for debug builds (and `com.equilux.app` for release) plus that build's SHA-1 (`keytool -list -v -keystore ~/.android/debug.keystore -alias androiddebugkey -storepass android -keypass android`). Create one per package and signing key.
4. Put the Web client ID in the app Gradle property `eq.googleWebClientId` and in server/.env.
5. In PocketBase settings add a rate limit rule for `/api/equilux/` routes.
Test: sign in on the phone, create data, uninstall, reinstall, "Restore with Google". Move to Production consent only if you want accounts beyond test users.

## 13. Cloudflare Tunnel (production routing)

Production traffic is routed through a Cloudflare Tunnel (`cloudflared`) instead of exposing the VPS directly on ports 80/443. Keep the server/Caddy stack unchanged behind the tunnel:
- Run `cloudflared` as a systemd service on the VPS with the tunnel credentials stored outside the repo (never commit the tunnel token or credentials JSON).
- Public hostname ingress points at the Caddy origin over HTTPS (`https://127.0.0.1:8443` or the compose Caddy service) with TLS verification disabled only for that local origin if Caddy uses its internal CA; do not route to PocketBase directly, so HSTS/security headers and admin-route blocking stay in Caddy.
- Close public 80/443 in the VCN/iptables once the tunnel works; SSH stays restricted to the admin IP. The origin must not be reachable outside the tunnel/loopback.
- Preserve client IPs for rate limits and admin allowlisting: Cloudflare sends `CF-Connecting-IP`; configure Caddy `trusted_proxies` / real-IP handling and PocketBase's user IP proxy header to use `CF-Connecting-IP`, and set `ADMIN_ALLOW_CIDR` for the admin IPs or keep using the SSH tunnel to 127.0.0.1:8090.
- Cloudflare SSL/TLS mode should be Full (strict) when Caddy holds a valid cert, or use the tunnel's origin TLS settings consistently; keep HSTS and `no-referrer` headers.
- The same hostname serves PocketBase API, sync/auth endpoints and any release APK metadata/download path for the final in-app update prompt.
