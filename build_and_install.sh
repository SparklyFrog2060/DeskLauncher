#!/bin/sh
set -eu

script_dir=$(CDPATH= cd -- "$(dirname -- "$0")" && pwd)
apk="$script_dir/app/build/outputs/apk/debug/app-debug.apk"

# Wybierz kompatybilny JDK (AGP 8.7 nie działa z JDK 25)
if [ -x /usr/libexec/java_home ]; then
	jdk=$(
		/usr/libexec/java_home -v 21 2>/dev/null ||
		/usr/libexec/java_home -v 17 2>/dev/null ||
		true
	)
	if [ -n "$jdk" ]; then
		JAVA_HOME="$jdk"
		export JAVA_HOME
	fi
fi

# Ustaw ścieżkę Android SDK, jeśli nie jest ustawiona
if [ -z "${ANDROID_HOME:-}" ] && [ -d "$HOME/Library/Android/sdk" ]; then
	ANDROID_HOME="$HOME/Library/Android/sdk"
	export ANDROID_HOME
fi
if [ -z "${ANDROID_SDK_ROOT:-}" ] && [ -n "${ANDROID_HOME:-}" ]; then
	ANDROID_SDK_ROOT="$ANDROID_HOME"
	export ANDROID_SDK_ROOT
fi

# Znajdź adb (PATH lub standardowa lokalizacja Android SDK)
if command -v adb >/dev/null 2>&1; then
	adb_bin=$(command -v adb)
elif [ -x "$HOME/Library/Android/sdk/platform-tools/adb" ]; then
	adb_bin="$HOME/Library/Android/sdk/platform-tools/adb"
elif [ -n "${ANDROID_HOME:-}" ] && [ -x "$ANDROID_HOME/platform-tools/adb" ]; then
	adb_bin="$ANDROID_HOME/platform-tools/adb"
else
	printf 'Nie znaleziono adb. Zainstaluj platform-tools lub dodaj adb do PATH.\n' >&2
	exit 1
fi

# Wybierz podłączone urządzenie
if [ -n "${ANDROID_SERIAL:-}" ]; then
	serial="$ANDROID_SERIAL"
else
	devices=$("$adb_bin" devices | awk 'NR > 1 && $2 == "device" { print $1 }')
	count=$(printf '%s\n' "$devices" | grep -c . || true)

	if [ "$count" -eq 0 ]; then
		printf 'Brak podłączonego tabletu (sprawdź kabel / debugowanie USB).\n' >&2
		"$adb_bin" devices >&2
		exit 1
	elif [ "$count" -gt 1 ]; then
		printf 'Wykryto wiele urządzeń. Ustaw ANDROID_SERIAL, np.:\n' >&2
		printf '  ANDROID_SERIAL=<serial> %s\n' "$0" >&2
		printf '%s\n' "$devices" >&2
		exit 1
	fi
	serial="$devices"
fi

printf 'Budowanie aplikacji...\n'
(cd "$script_dir" && ./gradlew assembleDebug)

if [ ! -f "$apk" ]; then
	printf 'Nie znaleziono pliku APK: %s\n' "$apk" >&2
	exit 1
fi

printf 'Instalowanie na urządzeniu %s...\n' "$serial"
"$adb_bin" -s "$serial" install -r "$apk"

printf 'Zainstalowano: %s\n' "$apk"
