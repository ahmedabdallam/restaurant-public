@echo off
setlocal
java -Djava.security.egd=file:/dev/./urandom ^
  -jar login-monitor.jar ^
  --spring.config.additional-location=file:%~dp0config\application.yml
