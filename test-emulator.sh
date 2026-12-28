#!/bin/zsh
# Runs the emulator tests of the phone app and the watch app.
# The tests never run on a real device, because a test run uninstalls the app and deletes the rounds.
#
# Use: ./test-emulator.sh [phone emulator] [watch emulator]
# The defaults are emulator-5554 and emulator-5556. Start the emulators first.
# With one emulator, give its name two times: the tests then run one after the other.
set -eu
cd "${0:a:h}"

phone=${1:-emulator-5554}
watch=${2:-emulator-5556}
adb="${ANDROID_HOME:-$HOME/Library/Android/sdk}/platform-tools/adb"

for device in $phone $watch; do
    [[ $device == emulator-<-> ]] || { print -u2 "$device is not an emulator. The tests run only on an emulator."; exit 1; }
    [[ $($adb -s $device get-state 2>/dev/null) == device ]] || { print -u2 "$device does not operate. Start the emulator."; exit 1; }
done

# An emulator with an older Android version needs a lower minimum version in the build.
sdk_phone=$($adb -s $phone shell getprop ro.build.version.sdk)
sdk_watch=$($adb -s $watch shell getprop ro.build.version.sdk)
lowest=$(( sdk_phone < sdk_watch ? sdk_phone : sdk_watch ))
flags=(--console=plain)
(( lowest < 37 )) && flags+=(-Pmedisc.minSdk=$lowest)

./gradlew $flags :phone:assembleDebug :phone:assembleDebugAndroidTest :watch:assembleDebug :watch:assembleDebugAndroidTest

run() { # device, module, test package
    local out
    $adb -s $1 uninstall com.andydyer.medisc >/dev/null 2>&1 || true
    $adb -s $1 install -g $2/build/outputs/apk/debug/$2-debug.apk >/dev/null
    $adb -s $1 install $2/build/outputs/apk/androidTest/debug/$2-debug-androidTest.apk >/dev/null
    # The test gives the positions. The GPS of the emulator must not change them.
    $adb -s $1 shell cmd location set-location-enabled false
    out=$($adb -s $1 shell am instrument -w $3/androidx.test.runner.AndroidJUnitRunner)
    $adb -s $1 shell cmd location set-location-enabled true
    print -- "$2 on $1:\n$out"
    [[ $out == *"OK ("* ]]
}

if [[ $phone == $watch ]]; then
    run $phone phone com.andydyer.medisc.test
    run $watch watch com.andydyer.medisc.test
else
    run $phone phone com.andydyer.medisc.test & first=$!
    run $watch watch com.andydyer.medisc.test & second=$!
    failed=0
    wait $first || failed=1
    wait $second || failed=1
    exit $failed
fi
