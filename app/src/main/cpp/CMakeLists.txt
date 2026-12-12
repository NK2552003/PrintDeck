cmake_minimum_required(VERSION 3.22)
project(xqx C)
add_library(xqx SHARED jni.c xqxcore.c jbig.c jbig_ar.c)
