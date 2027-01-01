#!/usr/bin/env bash
set -euo pipefail
umask 077

apk_dir="${1:-$HOME/storage/downloads}"
input="$apk_dir/Warung-Bu-Mega-1.0.0-unsigned.apk"
output="$apk_dir/Warung-Bu-Mega-1.0.0.apk"
key_dir="$HOME/.warung-bu-mega-signing"
keystore="$key_dir/warung-bu-mega-release.p12"
certificate="$key_dir/warung-bu-mega-release.cer"
alias_name="warung-bu-mega"

[[ -s "$input" ]] || { echo "Simpan APK unsigned dari Codex ke folder Download terlebih dahulu."; exit 1; }
[[ ! -e "$output" ]] || { echo "APK hasil signing sudah ada. Pindahkan file itu sebelum mengulang."; exit 1; }
for tool in java keytool curl unzip sha256sum; do
    command -v "$tool" >/dev/null || { echo "Termux belum punya $tool. Pasang OpenJDK, curl, dan unzip."; exit 1; }
done

mkdir -p "$key_dir"
chmod 700 "$key_dir"
tmp_dir="$(mktemp -d)"
trap 'rm -rf -- "$tmp_dir"' EXIT

echo "Mengambil apksigner resmi Android…"
curl --fail --show-error --silent --location --retry 2 \
    https://dl.google.com/android/repository/build-tools_r34-linux.zip -o "$tmp_dir/build-tools.zip"
printf '%s  %s\n' 'e858c4b60069d0431051b225d384413b1643e1289b00a4825aed347f25bd510f'     "$tmp_dir/build-tools.zip" | sha256sum --check --status
unzip -p "$tmp_dir/build-tools.zip" '*/lib/apksigner.jar' > "$tmp_dir/apksigner.jar"
test -s "$tmp_dir/apksigner.jar"

if [[ ! -e "$keystore" ]]; then
    echo "Buat kata sandi keystore dan simpan sendiri. Kata sandi tidak muncul saat diketik."
    keytool -genkeypair -storetype PKCS12 -keystore "$keystore" -alias "$alias_name" \
        -keyalg RSA -keysize 3072 -sigalg SHA256withRSA -validity 10000 -dname 'CN=Warung Bu Mega'
fi
if [[ ! -s "$certificate" ]]; then
    keytool -exportcert -storetype PKCS12 -keystore "$keystore" -alias "$alias_name" \
        -file "$certificate"
fi

echo "Masukkan kata sandi keystore untuk menandatangani APK."
java -jar "$tmp_dir/apksigner.jar" sign --ks "$keystore" --ks-type PKCS12 \
    --ks-key-alias "$alias_name" --v4-signing-enabled false --out "$tmp_dir/signed.apk" "$input"
java -jar "$tmp_dir/apksigner.jar" verify --verbose --print-certs "$tmp_dir/signed.apk" > "$tmp_dir/verify.txt"
certificate_digest="$(sha256sum "$certificate" | cut -d ' ' -f 1)"
grep -Fqx "Signer #1 certificate SHA-256 digest: $certificate_digest" "$tmp_dir/verify.txt"
cat "$tmp_dir/verify.txt"
cp "$tmp_dir/signed.apk" "$output"
(
    cd "$apk_dir"
    sha256sum Warung-Bu-Mega-1.0.0.apk > SHA256SUMS-warung-apk.txt
)
echo "APK siap dipasang di folder Download."
echo "Cadangkan keystore di $keystore dan simpan kata sandinya terpisah. Pakai keystore yang sama untuk semua pembaruan."
