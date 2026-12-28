#!/bin/zsh
# Builds the two apps with a new version number, and installs one on the phone and one on the watch.
#
# Use: ./install.sh [phone] [watch]
# Without names, the script finds the real phone and the real watch. "adb devices" shows the names.
#
# This script never uninstalls an app, because an uninstall deletes the rounds.
set -eu
cd "${0:a:h}"

adb="${ANDROID_HOME:-$HOME/Library/Android/sdk}/platform-tools/adb"
stop() { print -u2 -- "$1"; exit 1; }

phone=${1:-}
watch=${2:-}
if [[ -z $phone || -z $watch ]]; then
    phones=() watches=()
    for device in ${(f)"$($adb devices | awk 'NR > 1 && $2 == "device" && $1 !~ /^emulator-/ { print $1 }')"}; do
        if [[ $($adb -s $device shell getprop ro.build.characteristics) == *watch* ]]; then
            watches+=$device
        else
            phones+=$device
        fi
    done
    [[ -n $phone ]] || phone=${phones[1]:-}
    [[ -n $watch ]] || watch=${watches[1]:-}
    (( $#phones <= 1 && $#watches <= 1 )) || stop "There is more than one phone or watch: $phones $watches. Give the names: ./install.sh <phone> <watch>"
fi
[[ -n $phone ]] || stop "The phone is not connected. Connect it with USB, or turn on wireless debugging and use \"adb connect\"."
[[ -n $watch ]] || stop "The watch is not connected. Turn on wireless debugging on the watch and use \"adb connect\"."
for device in $phone $watch; do
    [[ $($adb -s $device get-state 2>/dev/null) == device ]] || stop "$device is not connected."
done
[[ -f ~/.android/debug.keystore ]] || stop "The debug key ~/.android/debug.keystore is absent. Get it back from the copy. A new key cannot update the apps."

old=$(sed -n 's/^medisc.version=//p' gradle.properties)
new=$(( old + 1 ))
print "Building version $new"
./gradlew --console=plain -q -Pmedisc.version=$new :phone:assembleRelease :watch:assembleRelease
# Both apps get the new number, also if one of the installs then fails.
sed -i '' "s/^medisc.version=.*/medisc.version=$new/" gradle.properties

put() { # device, module
    print "Installing the $2 app on $1"
    $adb -s $1 install -r $2/build/outputs/apk/release/$2-release.apk ||
        stop "The install of the $2 app on $1 failed. Do not uninstall the app, because that deletes the rounds. Correct the problem, and run this command again for both apps."
}
put $phone phone
put $watch watch
print "Version $new is on both devices."
