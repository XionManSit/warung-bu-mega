#!/usr/bin/env bash
set -euo pipefail
umask 077

repository='XionManSit/warung-bu-mega'
environment='warung-official-signing'
key_dir="$HOME/.warung-bu-mega-signing"
keystore="$key_dir/warung-bu-mega-release.p12"
certificate="$key_dir/warung-bu-mega-release.cer"

test -s "$keystore" && test -s "$certificate" || {
    echo "Kunci Warung Bu Mega tidak ditemukan di HP ini."
    exit 1
}
gh auth status --hostname github.com
# The owner sets this GitHub environment to allow only the smart-food-f03 branch.
gh api "repos/$repository/environments/$environment" \
    --jq '.deployment_branch_policy.custom_branch_policies' | grep -qx true
rules="$(gh api "repos/$repository/environments/$environment/deployment-branch-policies" \
    --jq '[.branch_policies[] | [.type,.name]] | sort | @json')"
[[ "$rules" == '[["branch","smart-food-f03"]]' ]] || {
    echo "Di GitHub, batasi environment warung-official-signing ke branch smart-food-f03."
    exit 1
}

read -r -s -p "Ketik kata sandi keystore sekali: " password
printf '\n'
test -n "$password"
temp_cert="$(mktemp)"
trap 'rm -f -- "$temp_cert"; unset password' EXIT
WARUNG_CHECK_PASSWORD="$password" keytool -exportcert -storetype PKCS12 -keystore "$keystore" \
    -alias warung-bu-mega -storepass:env WARUNG_CHECK_PASSWORD -file "$temp_cert"
cmp -s "$certificate" "$temp_cert" || {
    echo "Sertifikat lokal berbeda dari kunci yang dipilih."
    exit 1
}
sha256sum "$certificate" | cut -d ' ' -f 1 | gh variable set WARUNG_CERT_SHA256 -R "$repository" -e "$environment"
base64 < "$keystore" | tr -d '\n' | gh secret set WARUNG_KEYSTORE_B64 -R "$repository" -e "$environment"
printf '%s' "$password" | gh secret set WARUNG_KEYSTORE_PASSWORD -R "$repository" -e "$environment"
unset password
echo "Kunci sudah tersimpan sebagai environment secrets. Jalankan workflow hanya setelah draf privat disetujui."
