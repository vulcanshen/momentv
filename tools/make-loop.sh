#!/bin/sh
# Turn a clip into a seamless loop: the last FADE seconds are cross-faded into the
# first FADE seconds, for both picture and sound, so the end runs into the start.
#
#   tools/make-loop.sh input.mp4 output.mp4 [fade-seconds]
set -eu

in=$1
out=$2
fade=${3:-2}

length=$(ffprobe -v error -show_entries format=duration -of csv=p=0 "$in")
offset=$(echo "$length - 2 * $fade" | bc -l)

ffmpeg -v error -y -i "$in" -filter_complex "
  [0:v]split[v1][v2];
  [v1]trim=start=$fade,setpts=PTS-STARTPTS[body];
  [v2]trim=end=$fade,setpts=PTS-STARTPTS[head];
  [body][head]xfade=transition=fade:duration=$fade:offset=$offset,format=yuv420p[v];
  [0:a]asplit[a1][a2];
  [a1]atrim=start=$fade,asetpts=PTS-STARTPTS[abody];
  [a2]atrim=end=$fade,asetpts=PTS-STARTPTS[ahead];
  [abody][ahead]acrossfade=d=$fade[a]
" -map "[v]" -map "[a]" \
  -c:v libx264 -preset slow -crf 20 -profile:v high -movflags +faststart \
  -c:a aac -b:a 128k "$out"
