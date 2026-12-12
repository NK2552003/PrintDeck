#include "xqxcore.h"
#include "jbig.h"
#include <stdio.h>
#include <stdlib.h>
#include <string.h>

enum { START_DOC=1, END_DOC=2, START_PAGE=3, END_PAGE=4, START_PLANE=5, END_PLANE=6, JBIG=7 };
#define I_DUPLEX 0x10000002u
#define I_SRC 0x20000006u
#define I_MEDIA 0x20000000u
#define I_RESX 0x20000008u
#define I_RESY 0x20000009u
#define I_RASX 0x2000000du
#define I_RASY 0x2000000eu
#define I_BPP 0x2000000au
#define I_VIDX 0x2000000fu
#define I_VIDY 0x20000010u
#define I_ECONO 0x20000011u
#define I_PAPER 0x20000001u
#define I_BIH 0x40000002u
#define I_END 0x80000001u

void xqx_buf_free(XqxBuf *b){ free(b->p); b->p=NULL; b->len=b->cap=0; }
static void put(XqxBuf *b,const void*d,size_t n){
  if(b->len+n>b->cap){ size_t c=b->cap?b->cap:65536; while(c<b->len+n)c*=2; b->p=realloc(b->p,c); b->cap=c; }
  memcpy(b->p+b->len,d,n); b->len+=n; }
static void be32(XqxBuf*b,uint32_t v){ uint8_t t[4]={v>>24,v>>16,v>>8,v}; put(b,t,4); }
static void chunk(XqxBuf*b,uint32_t type,uint32_t items){ be32(b,type); be32(b,items); }
static void u32(XqxBuf*b,uint32_t item,uint32_t v){ be32(b,item); be32(b,4); be32(b,v); }
static void str(XqxBuf*b,const char*fmt,...);

void xqx_job_start(XqxBuf *b,const char*dt,int density,int econo){
  char t[512]; int n;
  n=snprintf(t,sizeof t,"\033%%-12345X@PJL JOB\n@PJL SET JAMRECOVERY=OFF\n@PJL SET DENSITY=%d\n@PJL SET ECONOMODE=%s\n@PJL SET RET=MEDIUM\n@PJL INFO STATUS\n@PJL USTATUS DEVICE = ON\n@PJL USTATUS JOB = ON\n@PJL USTATUS PAGE = ON\n@PJL USTATUS TIMED = 30\n@PJL SET JOBATTR=\"JobAttr4=%s\"",density,econo?"ON":"OFF",dt);
  put(b,t,n); put(b,"",1);
  put(b,"\033%-12345X",9); put(b,",XQX",4);
  chunk(b,START_DOC,7);
  u32(b,0x80000000u,84); u32(b,0x10000005u,1); u32(b,0x10000001u,0);
  u32(b,I_DUPLEX,0); u32(b,0x10000000u,0); u32(b,0x10000003u,1); u32(b,I_END,0xdeadbeefu);
}
void xqx_job_end(XqxBuf *b){
  chunk(b,END_DOC,0);
  const char*s="\033%-12345X@PJL EOJ\n\033%-12345X"; put(b,s,strlen(s));
}
typedef struct { XqxBuf bih; XqxBuf *chain; size_t n; } Dummy;
// JBIG output: first callback is the 20-byte BIH, rest is data re-chunked to 65536 (as foo2xqx does)
typedef struct { uint8_t bih[20]; int havebih; uint8_t*data; size_t len; } Enc;
static void cb(unsigned char*s,size_t len,void*arg){
  Enc*e=arg;
  if(!e->havebih){ if(len!=20) return; memcpy(e->bih,s,20); e->havebih=1; return; }
  e->data=realloc(e->data,e->len+len); memcpy(e->data+e->len,s,len); e->len+=len; }

int xqx_page(XqxBuf*b,uint8_t*bitmap,int w,int h,int paper,int resx,int resy,int econo){
  int realw=w; int jw=(w+127)&~127; Enc e; memset(&e,0,sizeof e);
  struct jbg_enc_state se; unsigned char*bm[1]={bitmap};
  jbg_enc_init(&se,jw,h,1,bm,cb,&e);
  jbg_enc_options(&se,JBG_ILEAVE|JBG_SMID,JBG_DELAY_AT|JBG_LRLTWO|JBG_TPDON|JBG_TPBON|JBG_DPON,128,16,0);
  jbg_enc_out(&se); jbg_enc_free(&se);
  if(!e.havebih){ free(e.data); return -1; }
  chunk(b,START_PAGE,15);
  u32(b,0x80000000u,180); u32(b,0x20000005u,1); u32(b,I_SRC,7); u32(b,I_MEDIA,1); u32(b,0x20000007u,1);
  u32(b,I_RESX,resx); u32(b,I_RESY,resy); u32(b,I_RASX,jw); u32(b,I_RASY,h); u32(b,I_BPP,1);
  u32(b,I_VIDX,realw); u32(b,I_VIDY,h); u32(b,I_ECONO,econo); u32(b,I_PAPER,paper); u32(b,I_END,0xdeadbeefu);
  int first=1; size_t off=0;
  while(off<e.len){
    size_t n=e.len-off; if(n>65536) n=65536;
    chunk(b,START_PLANE,4);
    u32(b,0x80000000u,first?64:48); u32(b,0x40000000u,0);
    if(first){ be32(b,I_BIH); be32(b,20); put(b,e.bih,20);} else u32(b,0x40000003u,1);
    u32(b,I_END,0xdeadbeefu);
    chunk(b,JBIG,(uint32_t)n); put(b,e.data+off,n);
    chunk(b,END_PLANE,0);
    first=0; off+=n;
  }
  chunk(b,END_PAGE,0); free(e.data); return 0;
}
