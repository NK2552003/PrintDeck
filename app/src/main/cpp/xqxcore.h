// XQX stream encoder for HP LaserJet M1005 MFP / P1005-family (format per foo2xqx, GPL-2.0)
#ifndef XQXCORE_H
#define XQXCORE_H
#include <stddef.h>
#include <stdint.h>
typedef struct { uint8_t *p; size_t len, cap; } XqxBuf;
void xqx_buf_free(XqxBuf *b);
// datetime: 14 chars "YYYYMMDDHHMMSS". density 1..5 (3 default), econo 0/1.
void xqx_job_start(XqxBuf *b, const char *datetime, int density, int econo);
// bitmap: 1bpp, MSB first, 1=black. Row stride = ((ceil(w/8)+15)&~15) bytes. paper: 1=Letter 9=A4 5=Legal.
// Returns 0 on success.
int  xqx_page(XqxBuf *b, uint8_t *bitmap, int w, int h, int paper, int resx, int resy, int econo);
void xqx_job_end(XqxBuf *b);
#endif
