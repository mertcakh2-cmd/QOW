#!/data/data/com.termux/files/usr/bin/bash
# Run inside Termux:  bash publish.sh
set -e
pkg update -y && pkg install -y git gh
gh auth status >/dev/null 2>&1 || gh auth login
git config user.name  >/dev/null || git config --global user.name  "$(gh api user -q .login)"
git config user.email >/dev/null || git config --global user.email "$(gh api user -q .login)@users.noreply.github.com"
[ -d .git ] || git init -b main
git add -A && git commit -m "QOW: Android chat app" || true
gh repo create QOW --public --source=. --remote=origin --push
git tag v1.0.0 && git push origin v1.0.0
echo "Done. APK builds on GitHub Actions: https://github.com/$(gh api user -q .login)/QOW/releases"
