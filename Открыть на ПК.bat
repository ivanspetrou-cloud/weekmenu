@echo off
chcp 65001 >nul
rem Запускает «Меню на неделю» в рамке телефона в браузере.
rem Окно с сервером можно закрыть, когда закончите смотреть.
start "Меню на неделю — сервер" /min python -m http.server 8765 --bind 127.0.0.1 --directory "%~dp0weekmenu"
timeout /t 2 /nobreak >nul
start "" "http://127.0.0.1:8765/phone.html"
