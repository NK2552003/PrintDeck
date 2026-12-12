#include "../app/src/main/cpp/xqxcore.h"
#include <stdio.h>
#include <stdlib.h>
// usage: golden_test in.pbm datetime out.xqx   (P4 raw PBM, Letter, 600dpi)
int main(int c,char**v){
  FILE*f=fopen(v[1],"rb"); int w,h; if(fscanf(f,"P4 %d %d",&w,&h)!=2) return 2; fgetc(f);
  int bpl=(w+7)/8, s=(bpl+15)&~15; uint8_t*buf=calloc(s,h);
  for(int y=0;y<h;y++) if(fread(buf+y*s,1,bpl,f)!=(size_t)bpl) return 3;
  XqxBuf b={0}; xqx_job_start(&b,v[2],3,0); xqx_page(&b,buf,w,h,atoi(v[4]),600,600,0); xqx_job_end(&b);
  FILE*o=fopen(v[3],"wb"); fwrite(b.p,1,b.len,o); fclose(o); return 0; }
