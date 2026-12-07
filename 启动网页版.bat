@echo off
chcp 65001 >nul
cd /d "%~dp0"
echo 正在启动「物记」网页版（局域网模式）...
set PY=C:\Users\23121\.dsh\dsh-runtimes\dsh-primary-runtime\dependencies\python\python.exe
if not exist "%PY%" set PY=python
"%PY%" serve.py
pause
