@echo off
node "%~dp0catalog.mjs" edit
if errorlevel 1 pause
