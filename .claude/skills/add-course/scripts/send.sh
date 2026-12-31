#!/bin/zsh
# Sends a course file to the phone app. The app adds the courses of the file, or changes nothing.
#
# Use: send.sh <course file> [phone]
# Without a name, the script finds the real phone. "adb devices" shows the names.
set -eu

adb="${ANDROID_HOME:-$HOME/Library/Android/sdk}/platform-tools/adb"
stop() { print -u2 -- "$1"; exit 1; }

file=${1:?Give the course file}
phone=${2:-}
[[ -f $file ]] || stop "$file does not exist."

if [[ -z $phone ]]; then
    list=$($adb devices)
    phones=()
    for device in $(print -r -- $list | awk 'NR > 1 && $2 == "device" && $1 !~ /^emulator-/ { print $1 }'); do
        [[ $($adb -s $device shell getprop ro.build.characteristics </dev/null) == *watch* ]] || phones+=$device
    done
    (( $#phones <= 1 )) || stop "There is more than one phone: $phones. Give the name: send.sh <course file> <phone>"
    (( $#phones == 1 )) || stop "adb cannot use the phone. Unlock the phone, disconnect the USB cable and connect it again, and accept USB debugging if the phone asks.
$list"
    phone=${phones[1]}
fi

answer=$($adb -s $phone shell am broadcast -n com.andydyer.medisc/.platform.AddCoursesReceiver \
    -a com.andydyer.medisc.ADD_COURSES --es courses "$(base64 < $file | tr -d '\n')" </dev/null)
result=$(print -r -- $answer | grep -a 'result=') || stop "The app did not answer: $answer"
print -r -- ${result[1,500]}
[[ $result == *result=-1* ]] || exit 1
