#!/bin/sh
# Builds real foo2xqx and the app's native encoder, compares output byte-for-byte.
# Needs foo2zjs sources in $FOO2ZJS (git clone https://github.com/koenkooi/foo2zjs).
set -e; cd "$(dirname "$0")"; C=../app/src/main/cpp
gcc -O2 -w -o foo2xqx $FOO2ZJS/foo2xqx.c $C/jbig.c $C/jbig_ar.c -I$FOO2ZJS
gcc -O2 -w -o golden golden_test.c $C/xqxcore.c $C/jbig.c $C/jbig_ar.c
for f in t.pbm big.pbm; do
  ./foo2xqx -p9 -r600x600 < $f > ref.xqx
  DT=$(strings -n 14 ref.xqx | grep -o 'JobAttr4=[0-9]*' | head -1 | cut -d= -f2)
  ./golden $f $DT mine.xqx 9; cmp ref.xqx mine.xqx && echo "$f OK"
done
