#!/bin/sh
set -eu

script_dir=$(CDPATH= cd -- "$(dirname -- "$0")" && pwd)
packages_file="$script_dir/disabled_packages.txt"

if [ ! -f "$packages_file" ]; then
	printf 'Missing package list: %s\n' "$packages_file" >&2
	exit 1
fi

while IFS= read -r package || [ -n "$package" ]; do
	case "$package" in
		''|'#'*) continue ;;
	esac
	adb shell cmd package install-existing "$package"
done < "$packages_file"