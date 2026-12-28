#!/bin/bash
# makes createprobe.jar; $1 = file with the class path of the project
cd "$(dirname "$0")"; rm -rf out; mkdir out; printf -- '-cp\n"%s"\n' "$(sed 's#\\#/#g' "$1")" > out.args
javac --release 21 -nowarn -encoding UTF-8 -d out @out.args src/createprobe/*.java && jar cf createprobe.jar -C out . ; rm -rf out out.args
