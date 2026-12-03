#!/usr/bin/env bash
# Ativa os hooks versionados em PersistentCalculator/.githooks (a raiz do git é o diretório pai).
set -euo pipefail
repo_root="$(git rev-parse --show-toplevel)"
chmod +x "$repo_root/PersistentCalculator/.githooks/"*
git -C "$repo_root" config core.hooksPath PersistentCalculator/.githooks
echo "Hooks ativados: core.hooksPath = $(git -C "$repo_root" config core.hooksPath)"
