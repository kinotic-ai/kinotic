#!/usr/bin/env bash
# Prints the version the staging branch publishes the checked-out commit's npm packages as: 0.0.0-stage.N,
# N being the number of commits in the history, so a later commit's is higher. 5.0.0-stage.N would satisfy
# the ^5.0.0-beta.N ranges projects hold on released packages, since "stage" sorts after "beta".
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")"

if [ "$(git rev-parse --is-shallow-repository)" = true ]; then
  echo "The version counts the commits in the history, which a shallow clone lacks" >&2
  exit 1
fi
echo "0.0.0-stage.$(git rev-list --count HEAD)"
