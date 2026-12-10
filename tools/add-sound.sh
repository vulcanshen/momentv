#!/bin/sh
# Give a silent loop made by make-loop.sh a longer ambient soundtrack: the picture is
# repeated REPEATS times and a stretch of the recording that long, starting at START
# seconds, is cross-faded end to start so that it loops too.
#
#   tools/add-sound.sh loop.mp4 recording.mp3 output.mp4 [repeats] [start-seconds]
set -eu

video=$1
sound=$2
out=$3
repeats=${4:-3}
start=${5:-0}
fade=2

length=$(ffprobe -v error -show_entries format=duration -of csv=p=0 "$video")
total=$(echo "$length * $repeats" | bc -l)

ffmpeg -v error -y -stream_loop $((repeats - 1)) -i "$video" \
  -ss "$start" -t "$(echo "$total + $fade" | bc -l)" -i "$sound" -filter_complex "
  [1:a]loudnorm=I=-24:TP=-2,asplit[a1][a2];
  [a1]atrim=start=$fade,asetpts=PTS-STARTPTS[body];
  [a2]atrim=end=$fade,asetpts=PTS-STARTPTS[head];
  [body][head]acrossfade=d=$fade[a]
" -map 0:v -map "[a]" -c:v copy -c:a aac -b:a 128k -ac 2 -t "$total" -movflags +faststart "$out"
