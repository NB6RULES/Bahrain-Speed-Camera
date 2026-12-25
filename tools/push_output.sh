#!/bin/bash
# Puts screenshots and logs on the throwaway ci-output branch.
set -e
cd "$1"
git init -q -b ci-output
git config user.name github-actions; git config user.email github-actions@github.com
git add -A; git commit -qm "Output of run $GITHUB_RUN_ID"
git push -qf "https://x-access-token:${GH_TOKEN:-$GITHUB_TOKEN}@github.com/$GITHUB_REPOSITORY" ci-output
