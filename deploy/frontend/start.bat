@echo off
setlocal
if not defined PORT set PORT=4173
node server.mjs
