#!/bin/bash
# Run locally on the existing signing Mac. Never generate or rotate a key.
set +x
set -euo pipefail
umask 077
export GH_HOST=github.com
repo=seandettmann/isaacdsplus
envname=android-release
api="repos/$repo/environments/$envname"
file="$HOME/.isaacdsplus-signing/isaacdsplus.p12"
die(){ echo "$1" >&2; exit 1; }
[[ -f "$file" ]] || die "Existing signing key missing. Stop and restore it from backup."
[[ $(gh api "repos/$repo" --jq '[.visibility,.default_branch,.permissions.admin]|@tsv') == $'public\tmain\ttrue' ]] || die 'Expected admin access to the public project.'
kt=keytool
for candidate in "/Applications/Android Studio.app/Contents/jbr/Contents/Home/bin/keytool" /opt/homebrew/opt/openjdk@17/bin/keytool /usr/local/opt/openjdk@17/bin/keytool; do
  if [[ -x "$candidate" ]]; then kt="$candidate"; break; fi
done
read -rs -p 'Existing signing password: ' pw; echo
pin=$(DS_PASS="$pw" "$kt" -exportcert -keystore "$file" -alias isaacdsplus -storepass:env DS_PASS | shasum -a 256 | awk '{print $1}')
[[ "$pin" == 4d60669c4cc16ea15c72d4e10a8e1e48a0941577f7d9485eaaf195eb8fecbc25 ]] || die 'Signer mismatch. No credentials uploaded.'
echo "Use a fine-grained token limited to isaacdsplus-art with Contents read access only."
read -rs -p 'Private art read token: ' token; echo
[[ "$token" == github_pat_* ]] || die 'Expected a fine-grained token.'
GH_TOKEN="$token" gh api repos/seandettmann/isaacdsplus-art/contents/ds_setup_ink.png --silent
envs=$(gh api --paginate "repos/$repo/environments" --jq '.environments[].name')
if ! grep -Fxq "$envname" <<<"$envs"; then
  echo '{"deployment_branch_policy":{"protected_branches":false,"custom_branch_policies":true}}' | gh api -X PUT "$api" --input - --silent
fi
[[ $(gh api "$api" --jq '.deployment_branch_policy.custom_branch_policies') == true ]] || die 'Restrict android-release to the main branch in GitHub first.'
rules=$(gh api "$api/deployment-branch-policies" --jq '.total_count')
if [[ "$rules" == 0 ]]; then
  gh api -X POST "$api/deployment-branch-policies" -f name=main -f type=branch --silent
fi
[[ $(gh api "$api/deployment-branch-policies" --jq '.total_count == 1 and .branch_policies[0].name == "main" and .branch_policies[0].type == "branch"') == true ]] || die 'Expected exactly one branch rule for main.'
put_secret(){ gh secret set "$1" -R "$repo" --env "$envname"; }
printf %s "$token" | put_secret DS_ART_TOKEN
unset token
base64 < "$file" | tr -d '\r\n' | put_secret ANDROID_KEYSTORE_BASE64
printf %s "$pw" | put_secret ANDROID_KEYSTORE_PASSWORD
printf %s "$pw" | put_secret ANDROID_KEY_PASSWORD
unset pw
printf %s isaacdsplus | put_secret ANDROID_KEY_ALIAS
echo "Release secrets configured. No build started."
